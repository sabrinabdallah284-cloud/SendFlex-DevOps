package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.EvaluationRequest;
import com.platform.backgroundservice.dto.EvaluationResponse;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.entity.RegleValidation;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import com.platform.backgroundservice.repository.RegleValidationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EvaluationServiceTest {

    @Mock
    private RegleValidationRepository regleValidationRepository;

    @Mock
    private EvaluationDemandeRepository evaluationDemandeRepository;

    @Mock
    private GroqService groqService;

    @InjectMocks
    private EvaluationService evaluationService;

    @BeforeEach
    void configurerMocks() {
        when(regleValidationRepository
                .findByEntrepriseIdAndActiveTrueOrderByMontantMinimumMillimesAsc(1L))
                .thenReturn(List.of());

        when(evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndMontantMillimesAndTitreIgnoreCaseAndDemandeIdNot(
                        1L, 10L, 3000L, "Achat matériel", 100L))
                .thenReturn(false);

        when(evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndDemandeIdNot(1L, 10L, 100L))
                .thenReturn(true);

        when(groqService.analyserDemande(
                any(), any(), any(), any(), anyBoolean(), any()))
                .thenReturn("Analyse IA de test");

        when(evaluationDemandeRepository.save(any(EvaluationDemande.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private EvaluationRequest creerDemande() {
        return new EvaluationRequest(
                100L, 1L, 3000L, 10L, "Achat matériel"
        );
    }

    @Test
    void evaluerDemandeNormale() {
        EvaluationResponse response =
                evaluationService.evaluerDemande(creerDemande());

        assertNotNull(response);
        assertEquals(100L, response.demandeId());
        assertEquals(0, response.niveauxRequis());
        assertFalse(response.signalee());
        assertEquals("Analyse IA de test", response.avisIa());

        verify(evaluationDemandeRepository).save(any(EvaluationDemande.class));
    }

    @Test
    void evaluerDemandeAvecDoublon() {
        when(evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndMontantMillimesAndTitreIgnoreCaseAndDemandeIdNot(
                        1L, 10L, 3000L, "Achat matériel", 100L))
                .thenReturn(true);

        EvaluationResponse response =
                evaluationService.evaluerDemande(creerDemande());

        assertTrue(response.signalee());
        assertTrue(response.raisons().contains("Doublon"));
    }

    @Test
    void evaluerDemandeAvecFournisseurInhabituel() {
        when(evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndDemandeIdNot(1L, 10L, 100L))
                .thenReturn(false);

        EvaluationResponse response =
                evaluationService.evaluerDemande(creerDemande());

        assertTrue(response.signalee());
        assertTrue(response.raisons().contains("Fournisseur inhabituel"));
    }

    @Test
    void determinerNombreMaximumDeNiveauxRequis() {
        RegleValidation regle1 = creerRegle(0L, 1);
        RegleValidation regle2 = creerRegle(1000L, 2);
        RegleValidation regle3 = creerRegle(5000L, 3);

        when(regleValidationRepository
                .findByEntrepriseIdAndActiveTrueOrderByMontantMinimumMillimesAsc(1L))
                .thenReturn(List.of(regle1, regle2, regle3));

        EvaluationResponse response =
                evaluationService.evaluerDemande(creerDemande());

        assertEquals(2, response.niveauxRequis());
    }

    @Test
    void utiliserAvisDeSecoursSiGroqEchoue() {
        when(groqService.analyserDemande(
                any(), any(), any(), any(), anyBoolean(), any()))
                .thenThrow(new RuntimeException("Erreur Groq"));

        EvaluationResponse response =
                evaluationService.evaluerDemande(creerDemande());

        assertEquals(
                "Avis IA indisponible pour le moment.",
                response.avisIa()
        );
    }

    private RegleValidation creerRegle(Long montantMinimum, Integer niveaux) {
        RegleValidation regle = new RegleValidation();
        regle.setEntrepriseId(1L);
        regle.setMontantMinimumMillimes(montantMinimum);
        regle.setNombreValidations(niveaux);
        regle.setActive(true);
        return regle;
    }
}