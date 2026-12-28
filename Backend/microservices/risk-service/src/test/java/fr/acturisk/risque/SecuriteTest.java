package fr.acturisk.risque;

import fr.acturisk.risque.evenement.ProfilRisqueModifieEvent;
import fr.acturisk.risque.securite.KeycloakRolesConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Jetons simulés avec la même structure que ceux de Keycloak (sub, realm_access.roles). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FauxRabbit.class)
class SecuriteTest {
    private static final String PROFILS = "/api/risk-profiles";
    private static final String DONNEES = """
            "dateNaissance":"1990-01-01","tailleCm":170,"poidsKg":68.0,"fumeur":false,"niveauActivite":"MOYEN"}
            """;

    @Autowired MockMvc mvc;

    private static RequestPostProcessor jeton(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRolesConverter());
    }

    @Test
    void seulsLaSanteEtSwaggerSontPublics() throws Exception {
        mvc.perform(get(PROFILS)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/risk-parameters")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void unAssureNaccedeQuaSonProfil() throws Exception {
        mvc.perform(post(PROFILS).with(jeton("sec-a", "ASSURE")).contentType(APPLICATION_JSON)
                        .content("{\"idAssure\":\"un-autre\"," + DONNEES))
                .andExpect(status().isForbidden());
        mvc.perform(post(PROFILS).with(jeton("g", "GESTIONNAIRE")).contentType(APPLICATION_JSON)
                .content("{" + DONNEES)).andExpect(status().isBadRequest()); // idAssure obligatoire
        mvc.perform(post(PROFILS).with(jeton("sec-a", "ASSURE")).contentType(APPLICATION_JSON)
                        .content("{" + DONNEES))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAssure").value("sec-a")); // lu dans le jeton
        publicationsAttendues(1);
        mvc.perform(put(PROFILS + "/sec-a").with(jeton("sec-a", "ASSURE")).contentType(APPLICATION_JSON)
                .content("{" + DONNEES)).andExpect(status().isOk());
        publicationsAttendues(2);
        mvc.perform(get(PROFILS + "/sec-a").with(jeton("svc", "SERVICE"))).andExpect(status().isOk());
        mvc.perform(delete(PROFILS + "/sec-a").with(jeton("svc", "SERVICE"))).andExpect(status().isForbidden());
        mvc.perform(get(PROFILS + "/sec-a").with(jeton("sec-a", "ASSURE"))).andExpect(status().isOk());
        mvc.perform(get(PROFILS + "/sec-a").with(jeton("sec-b", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(put(PROFILS + "/sec-a").with(jeton("sec-b", "ASSURE")).contentType(APPLICATION_JSON)
                .content("{" + DONNEES)).andExpect(status().isForbidden());
        mvc.perform(delete(PROFILS + "/sec-a").with(jeton("sec-b", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(get(PROFILS).with(jeton("svc", "SERVICE"))).andExpect(status().isForbidden());
        mvc.perform(get(PROFILS).with(jeton("sec-a", "ASSURE"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get(PROFILS).with(jeton("act", "ACTUAIRE"))).andExpect(status().isOk());
        mvc.perform(get(PROFILS + "/sec-a").with(jeton("act", "ACTUAIRE"))).andExpect(status().isOk());
        mvc.perform(delete(PROFILS + "/sec-a").with(jeton("act", "ACTUAIRE"))).andExpect(status().isForbidden());
        mvc.perform(get(PROFILS + "/sec-a").with(jeton("g", "GESTIONNAIRE"))).andExpect(status().isOk());
        mvc.perform(delete(PROFILS + "/sec-a").with(jeton("sec-a", "ASSURE"))).andExpect(status().isForbidden());
        mvc.perform(delete(PROFILS + "/sec-a").with(jeton("g", "GESTIONNAIRE"))).andExpect(status().isNoContent());
    }

    private void publicationsAttendues(int nombre) {
        assertThat(FauxRabbit.MESSAGES).filteredOn(m -> m.exchange().equals("acturisk.events")
                && m.cle().equals("profil-risque.modifie")
                && m.contenu() instanceof ProfilRisqueModifieEvent e && e.idAssure().equals("sec-a")).hasSize(nombre);
    }

    @Test
    void parametresReservesALActuaire() throws Exception {
        String corps = "{\"facteur\":\"SEC_TEST\",\"poids\":0.5,\"seuil\":1.0,\"actif\":true}";
        mvc.perform(post("/api/risk-parameters").with(jeton("a", "ASSURE")).contentType(APPLICATION_JSON)
                .content(corps)).andExpect(status().isForbidden());
        mvc.perform(get("/api/risk-parameters").with(jeton("a", "ASSURE"))).andExpect(status().isOk());
        mvc.perform(post("/api/risk-parameters").with(jeton("act", "ACTUAIRE")).contentType(APPLICATION_JSON)
                .content(corps)).andExpect(status().isCreated());
    }
}
