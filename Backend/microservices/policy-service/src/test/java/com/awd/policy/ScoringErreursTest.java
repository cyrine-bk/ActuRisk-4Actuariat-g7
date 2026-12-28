package com.awd.policy;

import com.awd.policy.client.ScoringClient;
import com.awd.policy.dto.FormuleRequest;
import com.awd.policy.dto.GarantieRequest;
import com.awd.policy.entity.TypeSoin;
import com.awd.policy.repository.ContratRepository;
import com.awd.policy.service.FormuleService;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ScoringErreursTest {

    @MockitoBean
    private ScoringClient scoringClient;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private FormuleService formules;
    @Autowired
    private ContratRepository contrats;

    /** Aucun contrat n'est cree avec une prime inventee. */
    @ParameterizedTest
    @CsvSource({"422, 422", "500, 503", "503, 503"})
    @WithMockUser(username = "a1", roles = "ASSURE")
    void erreurDuScoringTraduite(int recu, int attendu) throws Exception {
        Request requete = Request.create(Request.HttpMethod.POST, "/devis", Map.of(), null, null, null);
        when(scoringClient.calculerDevis(any())).thenThrow(FeignException.errorStatus("devis",
                Response.builder().status(recu).request(requete).headers(Map.of()).build()));
        Long formule = formules.create(new FormuleRequest("F-" + UUID.randomUUID(), new BigDecimal("45"), null,
                List.of(new GarantieRequest(TypeSoin.DENTAIRE, 80.0, new BigDecimal("500"))))).id();
        long avant = contrats.count();
        mvc.perform(post("/api/contrats").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formuleId\":%d,\"dateDebut\":\"2026-12-01\"}".formatted(formule)))
                .andExpect(status().is(attendu));
        assertEquals(avant, contrats.count());
    }
}
