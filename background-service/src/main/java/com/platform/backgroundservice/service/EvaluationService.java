
package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.EvaluationRequest;
import com.platform.backgroundservice.dto.EvaluationResponse;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.entity.RegleValidation;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import com.platform.backgroundservice.repository.RegleValidationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EvaluationService {

    private final RegleValidationRepository regleValidationRepository;
    private final EvaluationDemandeRepository evaluationDemandeRepository;
    private final GroqService groqService;

    public EvaluationService(
            RegleValidationRepository regleValidationRepository,
            EvaluationDemandeRepository evaluationDemandeRepository,
            GroqService groqService) {

        this.regleValidationRepository = regleValidationRepository;
        this.evaluationDemandeRepository = evaluationDemandeRepository;
        this.groqService = groqService;
    }


    private int determinerNiveauxRequis(
            Long entrepriseId,
            Long montantMillimes) {

        List<RegleValidation> regles =
                regleValidationRepository
                        .findByEntrepriseIdAndActiveTrueOrderByMontantMinimumMillimesAsc(
                                entrepriseId
                        );

        return regles.stream()
                .filter(regle ->
                        regle.getMontantMinimumMillimes() <= montantMillimes)
                .mapToInt(RegleValidation::getNombreValidations)
                .max()
                .orElse(0);
    }

    @Transactional
    public EvaluationResponse evaluerDemande(EvaluationRequest request) {


        int niveauxRequis = determinerNiveauxRequis(
                request.entrepriseId(),
                request.montantMillimes()
        );


        boolean doublon = evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndMontantMillimesAndTitreIgnoreCaseAndDemandeIdNot(
                        request.entrepriseId(),
                        request.fournisseurId(),
                        request.montantMillimes(),
                        request.titre(),
                        request.demandeId()
                );


        boolean fournisseurInhabituel = !evaluationDemandeRepository
                .existsByEntrepriseIdAndFournisseurIdAndDemandeIdNot(
                        request.entrepriseId(),
                        request.fournisseurId(),
                        request.demandeId()
                );


        boolean signalee = doublon || fournisseurInhabituel;


        EvaluationDemande evaluation = evaluationDemandeRepository
                .findByDemandeId(request.demandeId())
                .orElseGet(EvaluationDemande::new);

        evaluation.setDemandeId(request.demandeId());
        evaluation.setEntrepriseId(request.entrepriseId());
        evaluation.setFournisseurId(request.fournisseurId());
        evaluation.setMontantMillimes(request.montantMillimes());
        evaluation.setTitre(request.titre());
        evaluation.setNiveauxRequis(niveauxRequis);
        evaluation.setSignalee(signalee);


        String raisons;

        if (doublon && fournisseurInhabituel) {
            raisons = "Doublon détecté et fournisseur inhabituel.";
        } else if (doublon) {
            raisons = "Doublon détecté : une demande similaire existe déjà.";
        } else if (fournisseurInhabituel) {
            raisons = "Fournisseur inhabituel : aucune demande précédente avec ce fournisseur.";
        } else {
            raisons = "Aucune anomalie détectée.";
        }

        evaluation.setRaisons(raisons);


        String avisIa;

        try {
            avisIa = groqService.analyserDemande(
                    request.entrepriseId(),
                    request.montantMillimes(),
                    request.fournisseurId(),
                    request.titre(),
                    signalee,
                    raisons
            );

        } catch (Exception e) {

            avisIa = "Avis IA indisponible pour le moment.";

            System.err.println(
                    "Erreur lors de l'analyse Groq : " + e.getMessage()
            );
        }

        evaluation.setAvisIa(avisIa);


        EvaluationDemande evaluationEnregistree =
                evaluationDemandeRepository.save(evaluation);


        return new EvaluationResponse(
                evaluationEnregistree.getDemandeId(),
                evaluationEnregistree.getNiveauxRequis(),
                evaluationEnregistree.isSignalee(),
                evaluationEnregistree.getRaisons(),
                evaluationEnregistree.getAvisIa()
        );
    }
}
