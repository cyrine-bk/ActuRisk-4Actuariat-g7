package fr.acturisk.risque;

import feign.FeignException;
import feign.Request;
import fr.acturisk.risque.client.PredictiveScoringClient;
import fr.acturisk.risque.consommateur.SinistreApprouveConsumer;
import fr.acturisk.risque.dto.ScoringClientDto;
import fr.acturisk.risque.evenement.SinistreApprouveEvent;
import fr.acturisk.risque.modele.NiveauActivite;
import fr.acturisk.risque.modele.ProfilRisque;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import fr.acturisk.risque.repository.SinistreTraiteRepository;
import fr.acturisk.risque.service.RessourceIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FauxRabbit.class)
class RisqueIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ProfilRisqueRepository profils;
    @Autowired SinistreTraiteRepository sinistresTraites;
    @Autowired SinistreApprouveConsumer consumer;

    @MockitoBean PredictiveScoringClient scoringClient;

    @BeforeEach
    void nettoyer() {
        sinistresTraites.deleteAll();
        profils.deleteAll();
    }

    private RequestPostProcessor jeton(String sub, String role) {
        return jwt()
                .jwt(j -> j.subject(sub).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void identitesIssuesUniquementDuJetonEtFiltreesParRole() throws Exception {
        String base = "/api/risk-profiles/identities";
        String liste = base + "/insured";
        mvc.perform(get(liste)).andExpect(status().isUnauthorized());
        mvc.perform(get(liste).with(jeton("u1", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get(liste).with(jeton("admin", "ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(put(base + "/me").with(jeton("g", "GESTIONNAIRE"))).andExpect(status().isForbidden());

        var assure = jwt().jwt(j -> j.subject("u1").claim("given_name", "Ali")
                        .claim("family_name", "Test").claim("preferred_username", "ali")
                        .claim("email", "privé@example.invalid"))
                .authorities(new SimpleGrantedAuthority("ROLE_ASSURE"));
        mvc.perform(put(base + "/me").with(assure).contentType(APPLICATION_JSON)
                        .content("{\"idAssure\":\"u2\",\"nom\":\"Autre\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(liste).with(jeton("g", "GESTIONNAIRE")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAssure").value("u1"))
                .andExpect(jsonPath("$[0].prenom").value("Ali"))
                .andExpect(jsonPath("$[0].nom").value("Test"))
                .andExpect(jsonPath("$[0].username").value("ali"))
                .andExpect(jsonPath("$[0].email").doesNotExist());
        mvc.perform(get(liste).with(jeton("a", "ACTUAIRE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

        var profil = new ProfilRisque("u1");
        profil.actualiser(LocalDate.of(1990, 1, 1), 175, 70, false, NiveauActivite.MOYEN);
        profils.saveAndFlush(profil);
        mvc.perform(put(base + "/me").with(jwt().jwt(j -> j.subject("u1")
                        .claim("preferred_username", "nouveau"))
                .authorities(new SimpleGrantedAuthority("ROLE_ASSURE"))))
                .andExpect(status().isNoContent());
        mvc.perform(get(liste).with(jeton("a", "ACTUAIRE")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nom").isEmpty())
                .andExpect(jsonPath("$[0].username").value("nouveau"));
    }

    @Test
    void exigeUnJetonEtAppliqueLesRoles() throws Exception {
        // Sans jeton -> 401
        mvc.perform(get("/api/risk-profiles")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/risk-parameters")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());

        // Actuator public vs ADMIN
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
        mvc.perform(get("/actuator/metrics").with(jeton("u1", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").with(jeton("admin1", "ADMIN"))).andExpect(status().isOk());

        // ASSURE ne gère pas les paramètres de risque
        String param = """
                {"facteur":"FACTEUR_TEST_SEC","poids":0.6,"seuil":10.0,"actif":true}
                """;
        mvc.perform(post("/api/risk-parameters").with(jeton("u1", "ASSURE"))
                        .contentType(APPLICATION_JSON).content(param))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/risk-parameters").with(jeton("g1", "GESTIONNAIRE"))
                        .contentType(APPLICATION_JSON).content(param))
                .andExpect(status().isForbidden());

        // ACTUAIRE gère les paramètres de risque
        mvc.perform(post("/api/risk-parameters").with(jeton("act1", "ACTUAIRE"))
                        .contentType(APPLICATION_JSON).content(param))
                .andExpect(status().isCreated());

        // ASSURE ne crée et ne consulte que son propre profil (idAssure == sub)
        String profilU1 = """
                {"idAssure":"sub-assure-1","dateNaissance":"1990-01-01","tailleCm":175,"poidsKg":75.0,"fumeur":false,"niveauActivite":"MOYEN"}
                """;
        mvc.perform(post("/api/risk-profiles").with(jeton("sub-assure-2", "ASSURE"))
                        .contentType(APPLICATION_JSON).content(profilU1))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/risk-profiles").with(jeton("sub-assure-1", "ASSURE"))
                        .contentType(APPLICATION_JSON).content(profilU1))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/risk-profiles/sub-assure-1").with(jeton("sub-assure-2", "ASSURE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/risk-profiles/sub-assure-1").with(jeton("sub-assure-1", "ASSURE")))
                .andExpect(status().isOk());

        // GET /api/risk-profiles ne renvoie à ASSURE que son propre profil
        String profilU2 = """
                {"idAssure":"sub-assure-2","dateNaissance":"1985-06-15","tailleCm":180,"poidsKg":80.0,"fumeur":true,"niveauActivite":"FAIBLE"}
                """;
        mvc.perform(post("/api/risk-profiles").with(jeton("g1", "GESTIONNAIRE"))
                        .contentType(APPLICATION_JSON).content(profilU2))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/risk-profiles").with(jeton("sub-assure-1", "ASSURE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAssure").value("sub-assure-1"));

        // ACTUAIRE lit tous les profils mais ne les modifie/supprime pas
        mvc.perform(get("/api/risk-profiles").with(jeton("act1", "ACTUAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/api/risk-profiles/sub-assure-1").with(jeton("act1", "ACTUAIRE")))
                .andExpect(status().isForbidden());

        // GESTIONNAIRE supprime un profil
        mvc.perform(delete("/api/risk-profiles/sub-assure-2").with(jeton("g1", "GESTIONNAIRE")))
                .andExpect(status().isNoContent());
    }

    @Test
    void consommeSinistreApprouveDeManiereIdempotenteEtCalculeClaimsLastYear() throws Exception {
        var profil = new ProfilRisque("sub-assure-evt");
        profil.actualiser(LocalDate.now().minusYears(40), 175, 75.0, true, NiveauActivite.MOYEN);
        profil = profils.saveAndFlush(profil);

        LocalDate recent = LocalDate.now().minusDays(10);
        LocalDate plusAncienDansAnnee = LocalDate.now().minusMonths(4);
        LocalDate horsAnnee = LocalDate.now().minusYears(2);

        // 1. Premier événement récent
        consumer.recevoir(new SinistreApprouveEvent(
                101L, "SIN-101", 1L, "sub-assure-evt", "DENTAIRE", new BigDecimal("200.00"), recent));

        // 2. Doublon exact -> ignoré
        consumer.recevoir(new SinistreApprouveEvent(
                101L, "SIN-101", 1L, "sub-assure-evt", "DENTAIRE", new BigDecimal("200.00"), recent));

        // 3. Événement plus ancien dans l'année (arrivé hors ordre) -> incrémente, dernierSinistreDate reste "recent"
        consumer.recevoir(new SinistreApprouveEvent(
                102L, "SIN-102", 1L, "sub-assure-evt", "OPTIQUE", new BigDecimal("120.00"), plusAncienDansAnnee));

        // 4. Événement vieux de 2 ans -> incrémente nombreSinistres, exclu de claimsLastYear
        consumer.recevoir(new SinistreApprouveEvent(
                103L, "SIN-103", 1L, "sub-assure-evt", "HOSPITALISATION", new BigDecimal("900.00"), horsAnnee));

        var misAJour = profils.findByIdAssure("sub-assure-evt").orElseThrow();
        assertThat(misAJour.getNombreSinistres()).isEqualTo(3);
        assertThat(misAJour.getDernierSinistreDate()).isEqualTo(recent);

        // Vérifie l'appel OpenFeign vers predictive-scoring : insuredId = profil.id, claimsLastYear = 2
        when(scoringClient.calculerScoring(any())).thenReturn(new ScoringClientDto.Reponse(
                "mongo-1", profil.getId(), 40, 24.49, true, 0, 2, 500.0,
                45, "MEDIUM", 725.0, Instant.now(), Instant.now()));

        mvc.perform(post("/api/risk-profiles/sub-assure-evt/score").with(jeton("act1", "ACTUAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAssure").value("sub-assure-evt"))
                .andExpect(jsonPath("$.insuredId").value(profil.getId()))
                .andExpect(jsonPath("$.claimsLastYear").value(2))
                .andExpect(jsonPath("$.basePremium").value(500.0))
                .andExpect(jsonPath("$.riskScore").value(45))
                .andExpect(jsonPath("$.adjustedPremium").value(725.0));

        var captor = ArgumentCaptor.forClass(ScoringClientDto.Requete.class);
        verify(scoringClient).calculerScoring(captor.capture());
        assertThat(captor.getValue().insuredId()).isEqualTo(profil.getId());
        assertThat(captor.getValue().claimsLastYear()).isEqualTo(2);
    }

    @Test
    void retourne503SansFabriquerDeScoreQuandPredictiveScoringEchoue() throws Exception {
        var profil = new ProfilRisque("sub-assure-ko");
        profil.actualiser(LocalDate.of(1990, 1, 1), 175, 72.0, false, NiveauActivite.ELEVE);
        profils.saveAndFlush(profil);

        Request req = Request.create(Request.HttpMethod.POST, "http://predictive-scoring/api/scoring",
                Map.of(), null, StandardCharsets.UTF_8, null);
        when(scoringClient.calculerScoring(any()))
                .thenThrow(new FeignException.ServiceUnavailable("indisponible", req, null, null));

        mvc.perform(post("/api/risk-profiles/sub-assure-ko/score").with(jeton("sub-assure-ko", "ASSURE")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void propageErreurSiProfilAbsentLorsDeLaConsommationRabbitMQ() {
        var evt = new SinistreApprouveEvent(
                999L, "SIN-999", 1L, "INCONNU", "DENTAIRE", new BigDecimal("100.00"), LocalDate.now());

        assertThatThrownBy(() -> consumer.recevoir(evt))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
