package com.platform.backgroundservice.controller;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.service.RapportPlanifieService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RapportPlanifieControllerTest {

    @Mock
    private RapportPlanifieService service;

    @InjectMocks
    private RapportPlanifieController controller;

    private RapportPlanifie creerRapport() {
        RapportPlanifie rapport = new RapportPlanifie();
        rapport.setId(1L);
        rapport.setNom("Rapport mensuel");
        rapport.setType("AI");
        rapport.setFormat("PDF");
        rapport.setFrequence("MONTHLY");
        rapport.setProchaineExecution(LocalDateTime.now().plusDays(2));
        rapport.setActif(true);
        return rapport;
    }

    @Test
    void creerUnePlanification() {
        RapportPlanifie rapport = creerRapport();

        when(service.creerPlanification(rapport)).thenReturn(rapport);

        ResponseEntity<RapportPlanifie> response =
                controller.creer(rapport);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Rapport mensuel", response.getBody().getNom());

        verify(service).creerPlanification(rapport);
    }

    @Test
    void recupererToutesLesPlanifications() {
        RapportPlanifie rapport = creerRapport();

        when(service.recupererPlanifications())
                .thenReturn(List.of(rapport));

        ResponseEntity<List<RapportPlanifie>> response =
                controller.recupererTous();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());

        verify(service).recupererPlanifications();
    }

    @Test
    void recupererUnePlanificationParId() {
        RapportPlanifie rapport = creerRapport();

        when(service.recupererPlanification(1L))
                .thenReturn(rapport);

        ResponseEntity<RapportPlanifie> response =
                controller.recupererParId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1L, response.getBody().getId());

        verify(service).recupererPlanification(1L);
    }

    @Test
    void modifierUnePlanification() {
        RapportPlanifie rapport = creerRapport();
        rapport.setNom("Rapport modifié");

        when(service.modifierPlanification(1L, rapport))
                .thenReturn(rapport);

        ResponseEntity<RapportPlanifie> response =
                controller.modifier(1L, rapport);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Rapport modifié", response.getBody().getNom());

        verify(service).modifierPlanification(1L, rapport);
    }

    @Test
    void changerEtatUnePlanification() {
        RapportPlanifie rapport = creerRapport();
        rapport.setActif(false);

        when(service.changerEtat(1L, false))
                .thenReturn(rapport);

        ResponseEntity<RapportPlanifie> response =
                controller.changerEtat(1L, false);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().isActif());

        verify(service).changerEtat(1L, false);
    }

    @Test
    void supprimerUnePlanification() {
        ResponseEntity<Void> response =
                controller.supprimer(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());

        verify(service).supprimerPlanification(1L);
    }
}