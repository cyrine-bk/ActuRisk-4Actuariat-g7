package com.awd.billing;

import com.awd.billing.security.KeycloakRolesConverter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Jetons simules avec la meme structure que ceux de Keycloak (sub, realm_access.roles). */
@SpringBootTest
@AutoConfigureMockMvc
class SecuriteTest {

    private static final AtomicLong CONTRAT = new AtomicLong(100);

    @Autowired
    private MockMvc mvc;

    private static RequestPostProcessor jeton(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRolesConverter());
    }

    private ResultActions creer(String assure, RequestPostProcessor jeton) throws Exception {
        return mvc.perform(post("/api/cotisations").with(jeton).contentType(MediaType.APPLICATION_JSON).content("""
                {"idContrat":%d,"idAssure":"%s","periode":"2026-12","montant":45,"dateEcheance":"2026-12-31"}"""
                .formatted(CONTRAT.incrementAndGet(), assure)));
    }

    private Integer id(ResultActions r) throws Exception {
        return JsonPath.read(r.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions payer(Integer id, RequestPostProcessor jeton) throws Exception {
        return mvc.perform(post("/api/cotisations/{id}/paiement", id).with(jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"moyen\":\"CARTE\"}"));
    }

    @Test
    void seulsLaSanteEtSwaggerSontPublics() throws Exception {
        mvc.perform(get("/api/cotisations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/paiements")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void creationReserveeAuGestionnaire() throws Exception {
        mvc.perform(post("/api/cotisations/detecter-impayes").with(jeton("a1", "ASSURE"))).andExpect(status().isForbidden());
        creer("a1", jeton("a1", "ASSURE")).andExpect(status().isForbidden());
        creer("a1", jeton("g", "GESTIONNAIRE")).andExpect(status().isCreated());
        mvc.perform(get("/api/cotisations").with(jeton("x", "ACTUAIRE"))).andExpect(status().isForbidden());
    }

    @Test
    void unAssureNePaieEtNeVoitQueSesCotisations() throws Exception {
        Integer id = id(creer("b1", jeton("g", "GESTIONNAIRE")));
        mvc.perform(get("/api/cotisations/{id}", id).with(jeton("b2", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/cotisations").param("idAssure", "b1").with(jeton("b2", "ASSURE")))
                .andExpect(jsonPath("$.length()").value(0));
        payer(id, jeton("b2", "ASSURE")).andExpect(status().isForbidden());
        payer(id, jeton("g", "GESTIONNAIRE")).andExpect(status().isForbidden());

        Integer paiement = id(payer(id, jeton("b1", "ASSURE")));
        mvc.perform(get("/api/paiements/{id}", paiement).with(jeton("b1", "ASSURE"))).andExpect(status().isOk());
        mvc.perform(get("/api/paiements/{id}", paiement).with(jeton("b2", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/paiements").with(jeton("b2", "ASSURE"))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/paiements").param("idAssure", "b1").with(jeton("g", "GESTIONNAIRE")))
                .andExpect(jsonPath("$.length()").value(1));
    }
}
