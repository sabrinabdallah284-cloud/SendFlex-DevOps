
package com.platform.apiservice.service;

import com.platform.apiservice.dto.EvaluationRequest;
import com.platform.apiservice.dto.EvaluationResponse;
import com.platform.apiservice.dto.ServiceRequestCreate;
import com.platform.apiservice.dto.ServiceRequestResponse;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.model.RequestEvent;
import com.platform.apiservice.model.ServiceRequest;
import com.platform.apiservice.model.StatutDemande;
import com.platform.apiservice.repository.ApplicationRepository;
import com.platform.apiservice.repository.RequestEventRepository;
import com.platform.apiservice.repository.ServiceRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServiceRequestServiceTest {

    private final ServiceRequestRepository repository =
            mock(ServiceRequestRepository.class);

    private final ApplicationRepository applicationRepository =
            mock(ApplicationRepository.class);

    private final RequestEventRepository eventRepository =
            mock(RequestEventRepository.class);

    private final BackgroundServiceClient backgroundServiceClient =
            mock(BackgroundServiceClient.class);

    private final ActivityHistoryService activityHistoryService =
            mock(ActivityHistoryService.class);

    private final TransactionTemplate transactionTemplate =
            new TransactionTemplate(mock(PlatformTransactionManager.class));

    private final ServiceRequestService service =
            new ServiceRequestService(
                    repository,
                    applicationRepository,
                    eventRepository,
                    transactionTemplate,
                    backgroundServiceClient,
                    activityHistoryService
            );

    private final ServiceRequestCreate imprimante =
            new ServiceRequestCreate("Imprimante", 900000L, 1L);

    private final EvaluationResponse evaluationReponse =
            new EvaluationResponse(
                    1L,
                    1,
                    false,
                    "Aucune anomalie détectée",
                    "Demande normale"
            );

    private Application application() {
        Application application = new Application();
        application.setId(7L);
        application.setNom("Intranet achats");
        return application;
    }

    private ServiceRequest demandeExistante() {
        ServiceRequest demande = new ServiceRequest();
        demande.setId(3L);
        demande.setTitre("Imprimante");
        demande.setMontantMillimes(900000L);
        demande.setFournisseurId(1L);
        demande.setIdempotencyKey("cmd-001");
        return demande;
    }

    @Test
    void une_nouvelle_demande_est_soumise_avec_son_premier_evenement() {

        when(applicationRepository.findById(7L))
                .thenReturn(Optional.of(application()));

        when(repository.findByApplicationIdAndIdempotencyKey(7L, "cmd-001"))
                .thenReturn(Optional.empty());

        when(backgroundServiceClient.evaluer(any(EvaluationRequest.class)))
                .thenReturn(evaluationReponse);

        ServiceRequestResponse reponse =
                service.soumettre(7L, imprimante, "cmd-001");

        assertEquals(StatutDemande.SOUMISE, reponse.statut());
        assertEquals(900000L, reponse.montantMillimes());

        verify(repository, times(2)).save(any(ServiceRequest.class));
        verify(eventRepository).save(any(RequestEvent.class));
    }

    @Test
    void un_renvoi_identique_renvoie_la_demande_existante_sans_rien_creer() {

        when(repository.findByApplicationIdAndIdempotencyKey(7L, "cmd-001"))
                .thenReturn(Optional.of(demandeExistante()));

        ServiceRequestResponse reponse =
                service.soumettre(7L, imprimante, "cmd-001");

        assertEquals(3L, reponse.id());

        verify(repository, never()).save(any(ServiceRequest.class));
        verify(eventRepository, never()).save(any(RequestEvent.class));
    }

    @Test
    void la_meme_cle_avec_un_contenu_different_donne_un_conflit() {

        when(repository.findByApplicationIdAndIdempotencyKey(7L, "cmd-001"))
                .thenReturn(Optional.of(demandeExistante()));

        ServiceRequestCreate autreMontant =
                new ServiceRequestCreate("Imprimante", 5000000L, 1L);

        ResponseStatusException erreur =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.soumettre(7L, autreMontant, "cmd-001")
                );

        assertEquals(HttpStatus.CONFLICT, erreur.getStatusCode());

        verify(repository, never()).save(any(ServiceRequest.class));
    }

    @Test
    void sans_cle_d_idempotence_chaque_envoi_cree_une_demande() {

        when(applicationRepository.findById(7L))
                .thenReturn(Optional.of(application()));

        when(backgroundServiceClient.evaluer(any(EvaluationRequest.class)))
                .thenReturn(evaluationReponse);

        service.soumettre(7L, imprimante, null);
        service.soumettre(7L, imprimante, null);

        verify(repository, times(4)).save(any(ServiceRequest.class));

        verify(repository, never())
                .findByApplicationIdAndIdempotencyKey(any(), any());
    }

    @Test
    void une_application_inconnue_donne_404() {

        when(applicationRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException erreur =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.soumettre(99L, imprimante, "cmd-001")
                );

        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatusCode());
    }

    @Test
    void une_application_ne_peut_pas_voir_la_demande_d_une_autre() {

        when(repository.findByIdAndApplicationId(3L, 8L))
                .thenReturn(Optional.empty());

        ResponseStatusException erreur =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.voir(8L, 3L)
                );

        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatusCode());
    }
}
