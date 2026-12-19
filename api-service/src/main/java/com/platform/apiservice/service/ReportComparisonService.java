
package com.platform.apiservice.service;

import com.platform.apiservice.dto.ReportComparisonResponse;
import com.platform.apiservice.model.ActivityHistory;
import com.platform.apiservice.model.ServiceRequest;
import com.platform.apiservice.model.StatutDemande;
import com.platform.apiservice.repository.ActivityHistoryRepository;
import com.platform.apiservice.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportComparisonService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final ActivityHistoryRepository activityHistoryRepository;

    public ReportComparisonResponse comparer(
            LocalDate dateDebut1,
            LocalDate dateFin1,
            LocalDate dateDebut2,
            LocalDate dateFin2) {

        validerDates(dateDebut1, dateFin1);
        validerDates(dateDebut2, dateFin2);

        return new ReportComparisonResponse(
                calculerPeriode(dateDebut1, dateFin1),
                calculerPeriode(dateDebut2, dateFin2)
        );
    }

    private ReportComparisonResponse.PeriodStatistics calculerPeriode(
            LocalDate dateDebut,
            LocalDate dateFin) {

        LocalDateTime debut = dateDebut.atStartOfDay();
        LocalDateTime finExclusive = dateFin.plusDays(1).atStartOfDay();

        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                                debut, finExclusive);

        List<ActivityHistory> activities =
                activityHistoryRepository
                        .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                                debut, finExclusive);

        return new ReportComparisonResponse.PeriodStatistics(
                dateDebut,
                dateFin,
                requests.size(),
                compter(requests, StatutDemande.SOUMISE),
                compter(requests, StatutDemande.EN_VALIDATION),
                compter(requests, StatutDemande.APPROUVEE),
                compter(requests, StatutDemande.REJETEE),
                compter(requests, StatutDemande.EXECUTEE),
                requests.stream().filter(ServiceRequest::isSignalee).count(),
                requests.stream()
                        .mapToLong(ServiceRequest::getMontantMillimes)
                        .sum(),
                activities.size()
        );
    }

    private long compter(List<ServiceRequest> requests, StatutDemande statut) {
        return requests.stream()
                .filter(request -> request.getStatut() == statut)
                .count();
    }

    private void validerDates(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || debut.isAfter(fin)) {
            throw new IllegalArgumentException(
                    "Les dates de début et de fin sont obligatoires et valides.");
        }
    }
}
