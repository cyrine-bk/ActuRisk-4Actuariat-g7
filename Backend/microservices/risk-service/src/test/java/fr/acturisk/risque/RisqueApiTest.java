package fr.acturisk.risque;

import fr.acturisk.risque.modele.NiveauActivite;
import fr.acturisk.risque.modele.ProfilRisque;
import fr.acturisk.risque.repository.ParametreRisqueRepository;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Timestamp;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
// Tous les rôles métier : ces tests portent sur le métier, la sécurité est testée dans SecuriteTest
@WithMockUser(username = "DEMO-API", roles = {"ASSURE", "GESTIONNAIRE", "ACTUAIRE"})
@ActiveProfiles("test")
@Import(FauxRabbit.class)
class RisqueApiTest {
    private static final String PROFILS = "/api/risk-profiles";
    private static final String PARAMETRES = "/api/risk-parameters";
    private static final String PROFIL = """
            {"idAssure":"DEMO-API","dateNaissance":"1990-01-01","tailleCm":170,
             "poidsKg":68.0,"fumeur":false,"niveauActivite":"MOYEN"}
            """;
    private static final String MODIFICATION_PROFIL = """
            {"dateNaissance":"1990-01-01","tailleCm":170,
             "poidsKg":70.0,"fumeur":true,"niveauActivite":"ELEVE"}
            """;
    private static final String CREATION_PARAMETRE = """
            {"facteur":"AGE_ELEVE","poids":0.75,"seuil":60.0,"actif":true}
            """;
    private static final String MODIFICATION_PARAMETRE = """
            {"poids":1.5,"seuil":32.0,"actif":false}
            """;

    @Autowired MockMvc mvc;
    @Autowired ParametreRisqueRepository parametres;
    @Autowired ProfilRisqueRepository profils;
    @Autowired JdbcTemplate jdbc;

    @Test
    void creeConsulteEtModifieUnProfil() throws Exception {
        mvc.perform(post(PROFILS).contentType(APPLICATION_JSON).content(PROFIL))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/risk-profiles/DEMO-API"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.dateMiseAJour").isNotEmpty());

        mvc.perform(get(PROFILS + "/DEMO-API"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poidsKg").value(68.0));

        mvc.perform(post(PROFILS).contentType(APPLICATION_JSON).content(PROFIL))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        jdbc.update("update profil_risque set date_mise_a_jour = ? where id_assure = ?",
                Timestamp.valueOf("2000-01-01 00:00:00"), "DEMO-API");
        mvc.perform(put(PROFILS + "/DEMO-API").contentType(APPLICATION_JSON).content(MODIFICATION_PROFIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateMiseAJour").value(not(startsWith("2000-01-01"))))
                .andExpect(jsonPath("$.niveauActivite").value("ELEVE"));

        mvc.perform(get(PROFILS + "/DEMO-API"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poidsKg").value(70.0))
                .andExpect(jsonPath("$.fumeur").value(true));

        mvc.perform(get(PROFILS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idAssure == 'DEMO-API')]").isNotEmpty());

        mvc.perform(delete(PROFILS + "/DEMO-API"))
                .andExpect(status().isNoContent());

        mvc.perform(get(PROFILS + "/DEMO-API"))
                .andExpect(status().isNotFound());
    }

    @Test
    void laBaseInterditDeuxProfilsPourLeMemeAssure() {
        var premier = new ProfilRisque("DEMO-CONTRAINTE");
        premier.actualiser(LocalDate.of(1990, 1, 1), 170, 68, false, NiveauActivite.MOYEN);
        profils.saveAndFlush(premier);

        var second = new ProfilRisque("DEMO-CONTRAINTE");
        second.actualiser(LocalDate.of(1990, 1, 1), 170, 68, false, NiveauActivite.MOYEN);
        assertThatThrownBy(() -> profils.saveAndFlush(second)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void retourne404PourLesRessourcesAbsentes() throws Exception {
        mvc.perform(get(PROFILS + "/ABSENT")).andExpect(status().isNotFound());
        mvc.perform(put(PROFILS + "/ABSENT").contentType(APPLICATION_JSON).content(MODIFICATION_PROFIL))
                .andExpect(status().isNotFound());
        mvc.perform(delete(PROFILS + "/ABSENT")).andExpect(status().isNotFound());
        mvc.perform(get(PARAMETRES + "/99999")).andExpect(status().isNotFound());
        mvc.perform(put(PARAMETRES + "/99999").contentType(APPLICATION_JSON).content(MODIFICATION_PARAMETRE))
                .andExpect(status().isNotFound());
        mvc.perform(delete(PARAMETRES + "/99999")).andExpect(status().isNotFound());
    }

    @Test
    void rejetteLesEntreesInvalides() throws Exception {
        mvc.perform(post(PROFILS).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs").isArray());
        mvc.perform(post(PROFILS).contentType(APPLICATION_JSON).content(PROFIL.replace("68.0", "1e309")))
                .andExpect(status().isBadRequest());
        mvc.perform(put(PROFILS + "/DEMO-API").contentType(APPLICATION_JSON)
                        .content(MODIFICATION_PROFIL.replace("\"ELEVE\"", "1")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(PARAMETRES).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs").isArray());
        mvc.perform(post(PARAMETRES).contentType(APPLICATION_JSON)
                        .content(CREATION_PARAMETRE.replace("0.75", "-0.5")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(PARAMETRES + "/0")).andExpect(status().isBadRequest());
        mvc.perform(get(PARAMETRES + "/abc")).andExpect(status().isBadRequest());
        mvc.perform(put(PARAMETRES + "/0").contentType(APPLICATION_JSON).content(MODIFICATION_PARAMETRE))
                .andExpect(status().isBadRequest());
        mvc.perform(put(PARAMETRES + "/abc").contentType(APPLICATION_JSON).content(MODIFICATION_PARAMETRE))
                .andExpect(status().isBadRequest());
        mvc.perform(put(PARAMETRES + "/1").contentType(APPLICATION_JSON)
                        .content(MODIFICATION_PARAMETRE.replace("1.5", "-1.5")))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(PARAMETRES + "/0")).andExpect(status().isBadRequest());
        mvc.perform(delete(PARAMETRES + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void creeConsulteEtDesactiveLogiquementUnParametre() throws Exception {
        var cree = mvc.perform(post(PARAMETRES).contentType(APPLICATION_JSON).content(CREATION_PARAMETRE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost/api/risk-parameters/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.facteur").value("AGE_ELEVE"))
                .andExpect(jsonPath("$.actif").value(true))
                .andReturn();

        long id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(cree.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post(PARAMETRES).contentType(APPLICATION_JSON).content(CREATION_PARAMETRE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(get(PARAMETRES + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facteur").value("AGE_ELEVE"))
                .andExpect(jsonPath("$.poids").value(0.75));

        mvc.perform(delete(PARAMETRES + "/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(get(PARAMETRES + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facteur").value("AGE_ELEVE"))
                .andExpect(jsonPath("$.actif").value(false));
    }

    @Test
    void listeLesParametresDeDemonstrationEtPersisteUneModification() throws Exception {
        long id = parametres.findAll().stream().filter(p -> p.getFacteur().equals("IMC_ELEVE"))
                .findFirst().orElseThrow().getId();
        mvc.perform(put(PARAMETRES + "/" + id).contentType(APPLICATION_JSON).content(MODIFICATION_PARAMETRE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facteur").value("IMC_ELEVE"))
                .andExpect(jsonPath("$.actif").value(false));

        mvc.perform(get(PARAMETRES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.facteur == 'TABAGISME')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.facteur == 'ACTIVITE_FAIBLE')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.facteur == 'IMC_ELEVE' && @.seuil == 32.0 && @.poids == 1.5 && @.actif == false)]")
                        .isNotEmpty());
    }

    @Test
    void exposeLaSanteEtLaDocumentation() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/info")).andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("risk-service"));
        mvc.perform(get("/actuator/metrics")).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get(PROFILS + "/hello"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Served-By", "risk-service:8084"))
                .andExpect(content().string("hello I'm risk-service (port 8084)"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ActuRisk – Service Risque"))
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.servers.length()").value(1))
                .andExpect(jsonPath("$.tags[?(@.name == 'Profils de risque')]").isNotEmpty())
                .andExpect(jsonPath("$.tags[?(@.name == 'Paramètres de risque')]").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/risk-profiles'].get.responses['200'].description").value("Opération réussie"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles'].post.summary").value("Créer un profil de risque"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles'].post.responses['201'].description").value("Ressource créée"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles'].post.responses['400'].description").value("Données invalides"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles'].post.responses['409'].description").value("Profil de risque déjà existant"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles/{idAssure}'].get.responses['200'].description").value("Opération réussie"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles/{idAssure}'].get.responses['404'].description").value("Ressource introuvable"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles/{idAssure}'].put.responses['200'].description").value("Opération réussie"))
                .andExpect(jsonPath("$.paths['/api/risk-profiles/{idAssure}'].delete.responses['204'].description").value("Ressource supprimée"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters'].get.responses['200'].description").value("Opération réussie"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters'].post.responses['201'].description").value("Ressource créée"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters'].post.responses['409'].description").value("Facteur de risque déjà existant"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters/{id}'].get.responses['200'].description").value("Opération réussie"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters/{id}'].put.responses['404'].description").value("Ressource introuvable"))
                .andExpect(jsonPath("$.paths['/api/risk-parameters/{id}'].delete.responses['204'].description").value("Ressource désactivée"))
                .andExpect(jsonPath("$.components.schemas.Creation.properties.idAssure.example").value("ASSURE-001"))
                .andExpect(jsonPath("$.components.schemas.ParametreRisqueDto.properties.facteur.example").value("TABAGISME"));
        mvc.perform(get("/v3/api-docs")
                        .header("X-Forwarded-Proto", "http")
                        .header("X-Forwarded-Host", "localhost:8090"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.servers.length()").value(1));
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
