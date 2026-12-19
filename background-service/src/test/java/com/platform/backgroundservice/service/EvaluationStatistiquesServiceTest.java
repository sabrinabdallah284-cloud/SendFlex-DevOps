package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.EvaluationStatistiquesResponse;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EvaluationStatistiquesServiceTest {

    @Mock
    private EvaluationDemandeRepository repository;

    @InjectMocks
    private EvaluationStatistiquesService service;

    @Test
    void calculerStatistiquesAvecPlusieursEvaluations() {
        EvaluationDemande e1 = creerEvaluation(
                1L, 1L, 1000L, 1, true, "Avis IA"
        );

        EvaluationDemande e2 = creerEvaluation(
                1L, 1L, 2000L, 2, false, "   "
        );

        EvaluationDemande e3 = creerEvaluation(
                2L, 2L, 3000L, 1, false, null
        );

        when(repository.findAll()).thenReturn(List.of(e1, e2, e3));

        EvaluationStatistiquesResponse response =
                service.calculerStatistiques();

        assertEquals(3, response.totalEvaluations());
        assertEquals(1, response.demandesSignalees());
        assertEquals(2, response.demandesNonSignalees());
        assertEquals(1, response.evaluationsAvecAvisIa());
        assertEquals(6000L, response.montantTotalMillimes());

        assertEquals(
                Map.of(1, 2L, 2, 1L),
                response.repartitionNiveaux()
        );

        assertEquals(
                Map.of(1L, 2L, 2L, 1L),
                response.evaluationsParEntreprise()
        );

        verify(repository).findAll();
    }

    @Test
    void calculerStatistiquesSansEvaluations() {
        when(repository.findAll()).thenReturn(List.of());

        EvaluationStatistiquesResponse response =
                service.calculerStatistiques();

        assertEquals(0, response.totalEvaluations());
        assertEquals(0, response.demandesSignalees());
        assertEquals(0, response.demandesNonSignalees());
        assertEquals(0, response.evaluationsAvecAvisIa());
        assertEquals(0, response.montantTotalMillimes());

        assertTrue(response.repartitionNiveaux().isEmpty());
        assertTrue(response.evaluationsParEntreprise().isEmpty());

        verify(repository).findAll();
    }

    private EvaluationDemande creerEvaluation(
            Long entrepriseId,
            Long fournisseurId,
            Long montant,
            Integer niveaux,
            boolean signalee,
            String avisIa
    ) {
        EvaluationDemande evaluation = new EvaluationDemande();
        evaluation.setEntrepriseId(entrepriseId);
        evaluation.setFournisseurId(fournisseurId);
        evaluation.setMontantMillimes(montant);
        evaluation.setNiveauxRequis(niveaux);
        evaluation.setSignalee(signalee);
        evaluation.setAvisIa(avisIa);
        return evaluation;
    }
}