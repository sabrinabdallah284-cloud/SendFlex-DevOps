package com.platform.apiservice.service;

import com.platform.apiservice.dto.ActivityHistoryResponse;
import com.platform.apiservice.model.ActivityHistory;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ActivityHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityHistoryServiceTest {

    @Mock
    private ActivityHistoryRepository repository;

    @InjectMocks
    private ActivityHistoryService service;

    @Test
    void enregistrerDoitSauvegarderUneActivite() {
        Application application = new Application();
        application.setId(1L);

        service.enregistrer(application, "CREATION", "Application créée", "SUCCESS");

        ArgumentCaptor<ActivityHistory> captor =
                ArgumentCaptor.forClass(ActivityHistory.class);

        verify(repository).save(captor.capture());

        ActivityHistory activite = captor.getValue();

        assertEquals(application, activite.getApplication());
        assertEquals("CREATION", activite.getAction());
        assertEquals("Application créée", activite.getDescription());
        assertEquals("SUCCESS", activite.getStatut());
        assertEquals("API", activite.getActeur());
        assertNotNull(activite.getCreatedAt());
    }

    @Test
    void listerDoitRetournerLesActivitesDeApplication() {
        Long applicationId = 1L;
        LocalDateTime date = LocalDateTime.now();

        ActivityHistory activite = new ActivityHistory();
        activite.setId(10L);
        activite.setAction("CREATION");
        activite.setDescription("Application créée");
        activite.setActeur("API");
        activite.setStatut("SUCCESS");
        activite.setCreatedAt(date);

        when(repository.findByApplicationIdOrderByCreatedAtDesc(applicationId))
                .thenReturn(List.of(activite));

        List<ActivityHistoryResponse> resultat = service.lister(applicationId);

        assertEquals(1, resultat.size());
        assertEquals(10L, resultat.get(0).id());
        assertEquals("CREATION", resultat.get(0).action());
        assertEquals("Application créée", resultat.get(0).description());
        assertEquals("API", resultat.get(0).acteur());
        assertEquals("SUCCESS", resultat.get(0).statut());
        assertEquals(date, resultat.get(0).createdAt());

        verify(repository).findByApplicationIdOrderByCreatedAtDesc(applicationId);
    }

    @Test
    void listerDoitRetournerUneListeVideQuandAucuneActiviteExiste() {
        when(repository.findByApplicationIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of());

        List<ActivityHistoryResponse> resultat = service.lister(1L);

        assertTrue(resultat.isEmpty());
        verify(repository).findByApplicationIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void listerToutesDoitRetournerToutesLesActivites() {
        LocalDateTime date = LocalDateTime.now();

        ActivityHistory activite = new ActivityHistory();
        activite.setId(20L);
        activite.setAction("MODIFICATION");
        activite.setDescription("Application modifiée");
        activite.setActeur("ADMIN");
        activite.setStatut("SUCCESS");
        activite.setCreatedAt(date);

        when(repository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(activite));

        List<ActivityHistoryResponse> resultat = service.listerToutes();

        assertEquals(1, resultat.size());
        assertEquals(20L, resultat.get(0).id());
        assertEquals("MODIFICATION", resultat.get(0).action());
        assertEquals("Application modifiée", resultat.get(0).description());
        assertEquals("ADMIN", resultat.get(0).acteur());
        assertEquals("SUCCESS", resultat.get(0).statut());
        assertEquals(date, resultat.get(0).createdAt());

        verify(repository).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void listerToutesDoitRetournerUneListeVideQuandAucuneActiviteExiste() {
        when(repository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of());

        List<ActivityHistoryResponse> resultat = service.listerToutes();

        assertTrue(resultat.isEmpty());
        verify(repository).findAllByOrderByCreatedAtDesc();
    }
}