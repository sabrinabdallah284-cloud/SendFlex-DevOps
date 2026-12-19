package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.repository.RapportPlanifieRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RapportPlanifieServiceTest {

    @Mock
    private RapportPlanifieRepository repository;

    @InjectMocks
    private RapportPlanifieService service;

    private RapportPlanifie creerRapport() {
        RapportPlanifie rapport = new RapportPlanifie();
        rapport.setNom("Rapport test");
        rapport.setType("ai");
        rapport.setFormat("pdf");
        rapport.setFrequence("daily");
        rapport.setProchaineExecution(LocalDateTime.now().plusDays(2));
        return rapport;
    }

    @Test
    void creerPlanificationAvecSucces() {
        RapportPlanifie rapport = creerRapport();

        when(repository.save(any(RapportPlanifie.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RapportPlanifie resultat = service.creerPlanification(rapport);

        assertEquals("AI", resultat.getType());
        assertEquals("PDF", resultat.getFormat());
        assertEquals("DAILY", resultat.getFrequence());
        assertTrue(resultat.isActif());

        verify(repository).save(rapport);
    }

    @Test
    void refuserUnNomVide() {
        RapportPlanifie rapport = creerRapport();
        rapport.setNom(" ");

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void refuserUnTypeInvalide() {
        RapportPlanifie rapport = creerRapport();
        rapport.setType("UNKNOWN");

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void refuserUnFormatInvalide() {
        RapportPlanifie rapport = creerRapport();
        rapport.setFormat("DOCX");

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void refuserUneFrequenceInvalide() {
        RapportPlanifie rapport = creerRapport();
        rapport.setFrequence("YEARLY");

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void refuserUneDateExecutionDansLePasse() {
        RapportPlanifie rapport = creerRapport();
        rapport.setProchaineExecution(LocalDateTime.now().minusDays(1));

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void refuserUnePeriodeInvalide() {
        RapportPlanifie rapport = creerRapport();
        rapport.setDateDebut(LocalDateTime.of(2026, 12, 20, 10, 0));
        rapport.setDateFin(LocalDateTime.of(2026, 12, 10, 10, 0));

        assertThrows(
                ResponseStatusException.class,
                () -> service.creerPlanification(rapport)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void recupererToutesLesPlanifications() {
        RapportPlanifie rapport = creerRapport();

        when(repository.findAllByOrderByDateCreationDesc())
                .thenReturn(List.of(rapport));

        List<RapportPlanifie> resultat =
                service.recupererPlanifications();

        assertEquals(1, resultat.size());
        assertEquals("Rapport test", resultat.get(0).getNom());

        verify(repository).findAllByOrderByDateCreationDesc();
    }

    @Test
    void modifierUnePlanification() {
        RapportPlanifie existant = creerRapport();
        RapportPlanifie modification = creerRapport();
        modification.setNom("Nouveau rapport");
        modification.setType("security");
        modification.setFormat("csv");
        modification.setFrequence("weekly");

        when(repository.findById(1L))
                .thenReturn(Optional.of(existant));

        when(repository.save(any(RapportPlanifie.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RapportPlanifie resultat =
                service.modifierPlanification(1L, modification);

        assertEquals("Nouveau rapport", resultat.getNom());
        assertEquals("SECURITY", resultat.getType());
        assertEquals("CSV", resultat.getFormat());
        assertEquals("WEEKLY", resultat.getFrequence());

        verify(repository).save(existant);
    }

    @Test
    void changerEtatEtSupprimerUnePlanification() {
        RapportPlanifie rapport = creerRapport();

        when(repository.findById(1L))
                .thenReturn(Optional.of(rapport));

        when(repository.save(any(RapportPlanifie.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RapportPlanifie resultat = service.changerEtat(1L, false);

        assertFalse(resultat.isActif());

        service.supprimerPlanification(1L);

        verify(repository).save(rapport);
        verify(repository).delete(rapport);
    }
}