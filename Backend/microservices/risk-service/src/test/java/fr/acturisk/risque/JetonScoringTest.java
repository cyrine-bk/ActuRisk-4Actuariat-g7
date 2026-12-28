package fr.acturisk.risque;

import com.sun.net.httpserver.HttpServer;
import fr.acturisk.risque.modele.NiveauActivite;
import fr.acturisk.risque.modele.ProfilRisque;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrai appel OpenFeign vers un faux predictive-scoring : le jeton doit traverser le Circuit Breaker. */
@SpringBootTest(properties = "resilience4j.timelimiter.instances.scoringCB.timeout-duration=5s")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(FauxRabbit.class)
class JetonScoringTest {
    private static final AtomicReference<String> JETON_RECU = new AtomicReference<>();
    private static final HttpServer SCORING = demarrer();

    @Autowired MockMvc mvc;
    @Autowired ProfilRisqueRepository profils;

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry registre) {
        registre.add("spring.cloud.openfeign.client.config.predictive-scoring.url",
                () -> "http://localhost:" + SCORING.getAddress().getPort());
    }

    @Test
    void transmetLeJetonEtAttendPlusDUneSeconde() throws Exception {
        var profil = new ProfilRisque("jeton-a");
        profil.actualiser(LocalDate.of(1990, 1, 1), 175, 72.0, false, NiveauActivite.MOYEN);
        profils.saveAndFlush(profil);

        mvc.perform(post("/api/risk-profiles/jeton-a/score").with(jwt()
                        .jwt(j -> j.subject("jeton-a").tokenValue("jeton-de-test"))
                        .authorities(new SimpleGrantedAuthority("ROLE_ASSURE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskScore").value(15));
        assertThat(JETON_RECU.get()).isEqualTo("Bearer jeton-de-test");
    }

    @AfterAll
    static void arreter() {
        SCORING.stop(0);
    }

    private static HttpServer demarrer() {
        try {
            var serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            serveur.createContext("/api/scoring", echange -> {
                JETON_RECU.set(echange.getRequestHeaders().getFirst("Authorization"));
                try {
                    Thread.sleep(1300); // plus long que le délai par défaut (1 s) du Circuit Breaker
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                byte[] corps = """
                        {"id":"s1","insuredId":1,"age":36,"bmi":23.51,"smoker":false,"chronicDiseases":0,
                         "claimsLastYear":0,"basePremium":500.0,"riskScore":15,"riskLevel":"LOW","adjustedPremium":575.0,
                         "createdAt":"2026-12-28T10:00:00Z","updatedAt":"2026-12-28T10:00:00Z"}
                        """.getBytes(StandardCharsets.UTF_8);
                echange.getResponseHeaders().add("Content-Type", "application/json");
                echange.sendResponseHeaders(201, corps.length);
                echange.getResponseBody().write(corps);
                echange.close();
            });
            serveur.start();
            return serveur;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
