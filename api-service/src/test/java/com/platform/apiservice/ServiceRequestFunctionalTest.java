package com.platform.apiservice;

import com.platform.apiservice.service.BackgroundServiceClient;
import com.platform.apiservice.dto.EvaluationRequest;
import com.platform.apiservice.dto.EvaluationResponse;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ApplicationRepository;
import com.platform.apiservice.service.ApiKeyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServiceRequestFunctionalTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiKeyService apiKeyService;

    @MockitoBean
    private BackgroundServiceClient backgroundServiceClient;

    @Test
    void soumettreDemandeAvecCleValideEtObtenirEvaluation() throws Exception {
        Application application = new Application();
        application.setNom("Application Test Fonctionnel");
        application.setStatut("ACTIVE");
        application.setEntrepriseId(1L);
        application = applicationRepository.saveAndFlush(application);

        var createdKey = apiKeyService.creer(application.getId());

        when(backgroundServiceClient.evaluer(any(EvaluationRequest.class)))
                .thenReturn(new EvaluationResponse(
                        1L,
                        2,
                        true,
                        "Montant inhabituel",
                        "Evaluation fonctionnelle de test"
                ));

        mockMvc.perform(post("/v1/requests")
                        .header("X-API-Key", createdKey.cle())
                        .header("Idempotency-Key", "functional-test-valid-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "titre": "Achat matÃ©riel informatique",
                                    "montantMillimes": 5000000,
                                    "fournisseurId": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titre").value("Achat matÃ©riel informatique"))
                .andExpect(jsonPath("$.montantMillimes").value(5000000))
                .andExpect(jsonPath("$.niveauxRequis").value(2))
                .andExpect(jsonPath("$.signalee").value(true))
                .andExpect(jsonPath("$.raisons").value("Montant inhabituel"))
                .andExpect(jsonPath("$.avisIa").value("Evaluation fonctionnelle de test"));

        verify(backgroundServiceClient, times(1))
                .evaluer(any(EvaluationRequest.class));
    }

    @Test
    void refuserDemandeSansCleApi() throws Exception {
        mockMvc.perform(post("/v1/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "titre": "Demande sans authentification",
                                    "montantMillimes": 5000000,
                                    "fournisseurId": 10
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(backgroundServiceClient);
    }
}
