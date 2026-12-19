package com.platform.backgroundservice.service;

import com.platform.backgroundservice.dto.EvaluationStatistiquesResponse;
import com.platform.backgroundservice.entity.EvaluationDemande;
import com.platform.backgroundservice.repository.EvaluationDemandeRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EvaluationStatistiquesService {

    private final EvaluationDemandeRepository repository;

    public EvaluationStatistiquesService(EvaluationDemandeRepository repository) {
        this.repository = repository;
    }

    public EvaluationStatistiquesResponse calculerStatistiques() {

        List<EvaluationDemande> evaluations = repository.findAll();

        long total = evaluations.size();

        long signalees = evaluations.stream()
                .filter(EvaluationDemande::isSignalee)
                .count();

        long nonSignalees = total - signalees;

        long avecAvisIa = evaluations.stream()
                .filter(e -> e.getAvisIa() != null && !e.getAvisIa().isBlank())
                .count();

        long montantTotal = evaluations.stream()
                .mapToLong(EvaluationDemande::getMontantMillimes)
                .sum();

        Map<Integer, Long> repartitionNiveaux = evaluations.stream()
                .collect(Collectors.groupingBy(
                        EvaluationDemande::getNiveauxRequis,
                        TreeMap::new,
                        Collectors.counting()
                ));

        Map<Long, Long> evaluationsParEntreprise = evaluations.stream()
                .map(EvaluationDemande::getEntrepriseId)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        TreeMap::new,
                        Collectors.counting()
                ));

        return new EvaluationStatistiquesResponse(
                total,
                signalees,
                nonSignalees,
                avecAvisIa,
                montantTotal,
                repartitionNiveaux,
                evaluationsParEntreprise
        );
    }
}