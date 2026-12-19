
package com.platform.apiservice.service;

import com.platform.apiservice.dto.ActivityHistoryResponse;
import com.platform.apiservice.model.ActivityHistory;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ActivityHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityHistoryService {

    private final ActivityHistoryRepository repository;

    public void enregistrer(Application application, String action,
                            String description, String statut) {
        ActivityHistory activite = new ActivityHistory();
        activite.setApplication(application);
        activite.setAction(action);
        activite.setDescription(description);
        activite.setStatut(statut);
        repository.save(activite);
    }

    public List<ActivityHistoryResponse> lister(Long applicationId) {
        return repository.findByApplicationIdOrderByCreatedAtDesc(applicationId)
                .stream()
                .map(this::versReponse)
                .toList();
    }

    public List<ActivityHistoryResponse> listerToutes() {
        return repository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::versReponse)
                .toList();
    }

    private ActivityHistoryResponse versReponse(ActivityHistory activite) {
        return new ActivityHistoryResponse(
                activite.getId(),
                activite.getAction(),
                activite.getDescription(),
                activite.getActeur(),
                activite.getStatut(),
                activite.getCreatedAt()
        );
    }
}
