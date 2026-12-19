
package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApplicationRequest;
import com.platform.apiservice.dto.ApplicationUpdateRequest;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository repository;
    private final ActivityHistoryService historyService;

    public Application creer(ApplicationRequest request) {
        Application app = new Application();
        app.setNom(request.nom());
        app.setWebhookUrl(request.webhookUrl());
        app.setEntrepriseId(request.entrepriseId());

        Application application = repository.save(app);

        historyService.enregistrer(
                application,
                "APPLICATION_CREATED",
                "Création de l'application : " + application.getNom(),
                "SUCCESS"
        );

        return application;
    }

    public List<Application> lister() {
        return repository.findAll();
    }

    public Application voir(Long id) {
        return trouver(id);
    }

    public Application modifier(Long id, ApplicationUpdateRequest request) {
        Application app = trouver(id);
        app.setNom(request.nom());
        app.setWebhookUrl(request.webhookUrl());

        Application application = repository.save(app);

        historyService.enregistrer(
                application,
                "APPLICATION_UPDATED",
                "Modification de l'application : " + application.getNom(),
                "SUCCESS"
        );

        return application;
    }

    @Transactional
    public void desactiver(Long id) {
        Application app = trouver(id);
        app.setStatut("INACTIVE");
        repository.save(app);

        historyService.enregistrer(
                app,
                "APPLICATION_DEACTIVATED",
                "Désactivation de l'application : " + app.getNom(),
                "WARNING"
        );
    }

    @Transactional
    public void reactiver(Long id) {
        Application app = trouver(id);
        app.setStatut("ACTIVE");
        repository.save(app);

        historyService.enregistrer(
                app,
                "APPLICATION_REACTIVATED",
                "Réactivation de l'application : " + app.getNom(),
                "SUCCESS"
        );
    }

    private Application trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Application introuvable"));
    }
}
