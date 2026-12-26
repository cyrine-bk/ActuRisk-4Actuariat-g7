package com.awd.claim;

import com.awd.claim.event.SinistreApprouveEvent;
import com.awd.claim.model.ClaimStatus;
import com.awd.claim.repository.ClaimRepository;
import com.awd.claim.service.ClaimService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Teste les vrais appels HTTP d'OpenFeign vers un faux policy-service.
 * "simple discovery" remplace Eureka pendant les tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ClaimPolicyFeignTest {

    record Reponse(int statut, String json) {
    }

    private static final Map<String, Reponse> REPONSES = new ConcurrentHashMap<>();
    private static final HttpServer POLICY = demarrer();
    private static volatile String jetonRecuParPolicy;

    /** Par defaut, les requetes de test portent le jeton d'un gestionnaire. */
    @TestConfiguration
    static class JetonParDefaut {
        @Bean
        MockMvcBuilderCustomizer jeton() {
            return b -> b.defaultRequest(get("/").header("Authorization", "Bearer GESTIONNAIRE.g1"));
        }
    }

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ClaimService service;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ClaimRepository repository;

    private static HttpServer demarrer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                jetonRecuParPolicy = exchange.getRequestHeaders().getFirst("Authorization");
                Reponse r = REPONSES.getOrDefault(exchange.getRequestURI().getPath(), new Reponse(404, "{}"));
                byte[] body = r.json().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(r.statut(), body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void decouverte(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.policy-service[0].uri",
                () -> "http://localhost:" + POLICY.getAddress().getPort());
    }

    @AfterAll
    static void arreter() {
        POLICY.stop(0);
    }

    @BeforeEach
    void preparer() {
        // Jeton de test "ROLE.sub"
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            String[] t = i.getArgument(0, String.class).split("\\.");
            return Jwt.withTokenValue(i.getArgument(0)).header("alg", "none").subject(t[1])
                    .claim("realm_access", Map.of("roles", List.of(t[0]))).build();
        });
        repository.deleteAll();
        REPONSES.clear();
        contrat("ACTIF");
        REPONSES.put("/api/formules/7", new Reponse(200, """
                {"id":7,"nom":"Confort","primeDeBase":45.00,"garanties":[
                  {"id":1,"typeSoin":"DENTAIRE","tauxCouverture":80.0,"plafondAnnuel":500.00}]}"""));
    }

    private void contrat(String statut) {
        REPONSES.put("/api/contrats/1", new Reponse(200, """
                {"id":1,"numeroContrat":"CTR-1","idAssure":"a1","statut":"%s","formuleId":7,
                 "formuleNom":"Confort"}""".formatted(statut)));
    }

    private ResultActions declarer(long policyId, String montant, String typeSoin) throws Exception {
        return mvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content("""
                {"policyId":%d,"incidentDate":"2026-11-20","description":"Soins",
                 "claimedAmount":%s,"typeSoin":"%s"}""".formatted(policyId, montant, typeSoin)));
    }

    private long idDernier() {
        return repository.findAll().stream().mapToLong(c -> c.getId()).max().orElseThrow();
    }

    private ResultActions statut(long id, String statut) throws Exception {
        return mvc.perform(patch("/api/claims/{id}/status", id).param("status", statut));
    }

    @Test
    void contratActifAccepte() throws Exception {
        declarer(1, "450.00", "DENTAIRE").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DECLARED"))
                .andExpect(jsonPath("$.typeSoin").value("DENTAIRE"));
    }

    @Test
    void contratSuspenduRefuse() throws Exception {
        contrat("SUSPENDU");
        declarer(1, "450.00", "DENTAIRE").andExpect(status().isConflict());
        Assertions.assertEquals(0, repository.count());
    }

    @Test
    void contratInexistantRenvoie404() throws Exception {
        declarer(99, "450.00", "DENTAIRE").andExpect(status().isNotFound());
    }

    @Test
    void policyEnErreurRenvoie503() throws Exception {
        REPONSES.put("/api/contrats/1", new Reponse(500, "{}"));
        declarer(1, "450.00", "DENTAIRE").andExpect(status().isServiceUnavailable());
    }

    @Test
    void reponseIllisibleRenvoie502() throws Exception {
        REPONSES.put("/api/contrats/1", new Reponse(200, "pas du json"));
        declarer(1, "450.00", "DENTAIRE").andExpect(status().isBadGateway());
    }

    @Test
    void typeSoinObligatoire() throws Exception {
        mvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content("""
                {"policyId":1,"incidentDate":"2026-11-20","description":"Soins","claimedAmount":10}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.typeSoin").exists());
    }

    @Test
    void remboursementSelonTauxPuisPlafondAnnuel() throws Exception {
        declarer(1, "450.00", "DENTAIRE");
        long premier = idDernier();
        statut(premier, "APPROVED").andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAmount").value(360.0));
        // 80 % de 450 = 360, mais il ne reste que 500 - 360 = 140
        declarer(1, "450.00", "DENTAIRE");
        statut(idDernier(), "APPROVED").andExpect(jsonPath("$.approvedAmount").value(140.0));
    }

    @Test
    void soinNonCouvertRefuseALApprobation() throws Exception {
        declarer(1, "100.00", "OPTIQUE");
        statut(idDernier(), "APPROVED").andExpect(status().isConflict());
    }

    @Test
    void lePaiementConserveLeMontantApprouve() throws Exception {
        declarer(1, "450.00", "DENTAIRE");
        long id = idDernier();
        mvc.perform(patch("/api/claims/{id}/status", id).param("status", "APPROVED")
                .param("approvedAmount", "300")).andExpect(status().isOk());
        statut(id, "PAID").andExpect(jsonPath("$.approvedAmount").value(300.0));
    }

    @Test
    void approbationPublieeUneSeuleFois() throws Exception {
        declarer(1, "450.00", "DENTAIRE");
        long id = idDernier();
        statut(id, "UNDER_REVIEW");
        verifyNoInteractions(rabbitTemplate);
        statut(id, "APPROVED").andExpect(status().isOk());
        statut(id, "APPROVED").andExpect(status().isOk());
        statut(id, "PAID").andExpect(status().isOk());
        verify(rabbitTemplate, times(1)).convertAndSend(eq("acturisk.events"), eq("sinistre.approuve"),
                (Object) argThat(e -> e instanceof SinistreApprouveEvent s && s.idSinistre() == id
                        && s.idAssure().equals("a1") && s.montant().compareTo(new java.math.BigDecimal("360")) == 0));
    }

    @Test
    void approbationRefuseeNePublieRien() throws Exception {
        declarer(1, "100.00", "OPTIQUE");
        statut(idDernier(), "APPROVED").andExpect(status().isConflict());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void leJetonEstTransmisAPolicy() throws Exception {
        declarer(1, "10.00", "DENTAIRE").andExpect(status().isCreated());
        Assertions.assertEquals("Bearer GESTIONNAIRE.g1", jetonRecuParPolicy);
    }

    @Test
    void refusDePolicyRenvoye403() throws Exception {
        REPONSES.put("/api/contrats/1", new Reponse(403, "{}"));
        declarer(1, "10.00", "DENTAIRE").andExpect(status().isForbidden());
    }

    @Test
    void unAssureNeVoitQueSesSinistres() throws Exception {
        declarer(1, "10.00", "DENTAIRE"); // contrat de l'assure a1
        long id = idDernier();
        mvc.perform(get("/api/claims/{id}", id).header("Authorization", "Bearer ASSURE.a1")).andExpect(status().isOk());
        mvc.perform(get("/api/claims/{id}", id).header("Authorization", "Bearer ASSURE.a2")).andExpect(status().isForbidden());
        mvc.perform(get("/api/claims").header("Authorization", "Bearer ASSURE.a1")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/claims").header("Authorization", "Bearer ASSURE.a2")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/claims").param("status", "DECLARED").header("Authorization", "Bearer ASSURE.a2"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void instructionReserveeAuGestionnaire() throws Exception {
        declarer(1, "10.00", "DENTAIRE");
        long id = idDernier();
        for (String jeton : List.of("ASSURE.a1", "ACTUAIRE.x")) {
            mvc.perform(patch("/api/claims/{id}/status", id).param("status", "APPROVED")
                    .header("Authorization", "Bearer " + jeton)).andExpect(status().isForbidden());
            mvc.perform(delete("/api/claims/{id}", id).header("Authorization", "Bearer " + jeton))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void compteLesSinistresEnCours() throws Exception {
        declarer(1, "10.00", "DENTAIRE");
        declarer(1, "10.00", "DENTAIRE");
        service.updateStatus(idDernier(), ClaimStatus.REJECTED, null);
        Assertions.assertEquals(1, service.compterEnCours(1L));
    }
}
