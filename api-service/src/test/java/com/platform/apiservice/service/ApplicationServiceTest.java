package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApplicationRequest;
import com.platform.apiservice.dto.ApplicationUpdateRequest;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository repository;

    @Mock
    private ActivityHistoryService historyService;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void creerAvecSucces() {
        ApplicationRequest request = new ApplicationRequest(
                "SendFlex", "https://example.com/webhook", 5L);

        when(repository.save(any(Application.class)))
                .thenAnswer(invocation -> {
                    Application app = invocation.getArgument(0);
                    app.setId(1L);
                    return app;
                });

        Application response = applicationService.creer(request);

        assertEquals(1L, response.getId());
        assertEquals("SendFlex", response.getNom());
        assertEquals("https://example.com/webhook", response.getWebhookUrl());
        assertEquals(5L, response.getEntrepriseId());

        verify(repository).save(any(Application.class));
        verify(historyService).enregistrer(
                eq(response),
                eq("APPLICATION_CREATED"),
                contains("SendFlex"),
                eq("SUCCESS")
        );
    }

    @Test
    void listerToutesLesApplications() {
        Application app1 = new Application();
        app1.setId(1L);
        app1.setNom("SendFlex");

        Application app2 = new Application();
        app2.setId(2L);
        app2.setNom("Application Test");

        when(repository.findAll()).thenReturn(List.of(app1, app2));

        List<Application> response = applicationService.lister();

        assertEquals(2, response.size());
        assertEquals("SendFlex", response.get(0).getNom());
        assertEquals("Application Test", response.get(1).getNom());

        verify(repository).findAll();
    }

    @Test
    void listerSansApplications() {
        when(repository.findAll()).thenReturn(List.of());

        List<Application> response = applicationService.lister();

        assertTrue(response.isEmpty());
    }

    @Test
    void voirApplicationAvecSucces() {
        Application app = new Application();
        app.setId(1L);
        app.setNom("SendFlex");

        when(repository.findById(1L)).thenReturn(Optional.of(app));

        Application response = applicationService.voir(1L);

        assertEquals(1L, response.getId());
        assertEquals("SendFlex", response.getNom());
    }

    @Test
    void voirApplicationInexistante() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.voir(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void modifierApplicationAvecSucces() {
        Application app = new Application();
        app.setId(1L);
        app.setNom("Ancien nom");
        app.setWebhookUrl("https://old.example.com");

        ApplicationUpdateRequest request = new ApplicationUpdateRequest(
                "Nouveau nom", "https://new.example.com");

        when(repository.findById(1L)).thenReturn(Optional.of(app));
        when(repository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Application response = applicationService.modifier(1L, request);

        assertEquals("Nouveau nom", response.getNom());
        assertEquals("https://new.example.com", response.getWebhookUrl());

        verify(historyService).enregistrer(
                eq(app),
                eq("APPLICATION_UPDATED"),
                contains("Nouveau nom"),
                eq("SUCCESS")
        );
    }

    @Test
    void modifierApplicationInexistante() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.modifier(
                        99L,
                        new ApplicationUpdateRequest("Nom", null))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).save(any(Application.class));
        verifyNoInteractions(historyService);
    }

    @Test
    void desactiverApplicationAvecSucces() {
        Application app = new Application();
        app.setId(1L);
        app.setNom("SendFlex");
        app.setStatut("ACTIVE");

        when(repository.findById(1L)).thenReturn(Optional.of(app));
        when(repository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        applicationService.desactiver(1L);

        assertEquals("INACTIVE", app.getStatut());

        verify(repository).save(app);
        verify(historyService).enregistrer(
                eq(app),
                eq("APPLICATION_DEACTIVATED"),
                contains("SendFlex"),
                eq("WARNING")
        );
    }

    @Test
    void reactiverApplicationAvecSucces() {
        Application app = new Application();
        app.setId(1L);
        app.setNom("SendFlex");
        app.setStatut("INACTIVE");

        when(repository.findById(1L)).thenReturn(Optional.of(app));
        when(repository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        applicationService.reactiver(1L);

        assertEquals("ACTIVE", app.getStatut());

        verify(repository).save(app);
        verify(historyService).enregistrer(
                eq(app),
                eq("APPLICATION_REACTIVATED"),
                contains("SendFlex"),
                eq("SUCCESS")
        );
    }

    @Test
    void desactiverApplicationInexistante() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> applicationService.desactiver(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).save(any(Application.class));
        verifyNoInteractions(historyService);
    }
}