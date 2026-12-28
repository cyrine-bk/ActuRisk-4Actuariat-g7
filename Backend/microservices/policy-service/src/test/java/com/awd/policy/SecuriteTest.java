package com.awd.policy;

import com.awd.policy.client.ScoringClient;
import com.awd.policy.dto.DevisResponse;
import com.awd.policy.security.KeycloakRolesConverter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Jetons simules avec la meme structure que ceux de Keycloak (sub, realm_access.roles). */
@SpringBootTest
@AutoConfigureMockMvc
class SecuriteTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @MockitoBean
    private ScoringClient scoringClient;
    @Autowired
    private MockMvc mvc;

    private Integer formule;

    private static RequestPostProcessor jeton(String sub, String... roles) {
        return jwt().jwt(j -> j.subject(sub).claim("realm_access", Map.of("roles", List.of(roles))))
                .authorities(new KeycloakRolesConverter());
    }

    @BeforeEach
    void creerFormule() throws Exception {
        when(scoringClient.calculerDevis(any())).thenReturn(new DevisResponse(new BigDecimal("52.5"), 0.17));
        formule = JsonPath.read(mvc.perform(post("/api/formules").with(jeton("act", "ACTUAIRE"))
                        .contentType(MediaType.APPLICATION_JSON).content(formuleJson()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String formuleJson() {
        return """
                {"nom":"F-%s","primeDeBase":45,"garanties":[
                 {"typeSoin":"DENTAIRE","tauxCouverture":80,"plafondAnnuel":500}]}""".formatted(UUID.randomUUID());
    }

    private Integer souscrire(String assure) throws Exception {
        return JsonPath.read(mvc.perform(post("/api/contrats").with(jeton(assure, "ASSURE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idAssure\":\"quelqu-un-d-autre\",\"formuleId\":%d,\"dateDebut\":\"2026-12-01\"}".formatted(formule)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAssure").value(assure)) // le jeton l'emporte sur le corps
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void sansJeton() throws Exception {
        mvc.perform(get("/api/contrats")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/formules")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void unAssureNeVoitQueSesContrats() throws Exception {
        String a = "a-" + UUID.randomUUID(), b = "b-" + UUID.randomUUID();
        Integer id = souscrire(a);
        mvc.perform(get("/api/contrats/{id}", id).with(jeton(a, "ASSURE"))).andExpect(status().isOk());
        mvc.perform(get("/api/contrats/{id}", id).with(jeton(b, "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/contrats").param("idAssure", a).with(jeton(b, "ASSURE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/contrats").param("idAssure", a).with(jeton("g", "GESTIONNAIRE")))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void statutReserveAuGestionnaire() throws Exception {
        Integer id = souscrire("a1");
        String actif = "{\"statut\":\"ACTIF\"}";
        mvc.perform(patch("/api/contrats/{id}/statut", id).with(jeton("a1", "ASSURE"))
                .contentType(MediaType.APPLICATION_JSON).content(actif)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/contrats/{id}/statut", id).with(jeton("g", "GESTIONNAIRE"))
                .contentType(MediaType.APPLICATION_JSON).content(actif)).andExpect(status().isOk());
        mvc.perform(delete("/api/contrats/{id}", id).with(jeton("a1", "ASSURE"))).andExpect(status().isForbidden());
    }

    @Test
    void leGestionnaireDoitPreciserLAssure() throws Exception {
        mvc.perform(post("/api/contrats").with(jeton("g", "GESTIONNAIRE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formuleId\":%d,\"dateDebut\":\"2026-12-01\"}".formatted(formule)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void formulesReserveesALActuaire() throws Exception {
        for (String role : List.of("ASSURE", "GESTIONNAIRE")) {
            mvc.perform(post("/api/formules").with(jeton("x", role)).contentType(MediaType.APPLICATION_JSON)
                    .content(formuleJson())).andExpect(status().isForbidden());
            mvc.perform(get("/api/formules").with(jeton("x", role))).andExpect(status().isOk());
        }
        mvc.perform(get("/api/contrats").with(jeton("act", "ACTUAIRE"))).andExpect(status().isForbidden());
    }

    @Test
    void actuatorTechniqueReserveALAdmin() throws Exception {
        mvc.perform(get("/actuator/metrics").with(jeton("g", "GESTIONNAIRE"))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/env").with(jeton("adm", "ADMIN"))).andExpect(status().isNotFound());
    }
}
