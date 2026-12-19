
package com.platform.backgroundservice.controller;

import com.platform.backgroundservice.entity.RapportPlanifie;
import com.platform.backgroundservice.service.RapportPlanifieService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rapports/planifies")
public class RapportPlanifieController {

    private final RapportPlanifieService service;

    public RapportPlanifieController(RapportPlanifieService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RapportPlanifie> creer(
            @RequestBody RapportPlanifie rapport) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.creerPlanification(rapport));
    }

    @GetMapping
    public ResponseEntity<List<RapportPlanifie>> recupererTous() {
        return ResponseEntity.ok(service.recupererPlanifications());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RapportPlanifie> recupererParId(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.recupererPlanification(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RapportPlanifie> modifier(
            @PathVariable Long id,
            @RequestBody RapportPlanifie rapport) {

        return ResponseEntity.ok(
                service.modifierPlanification(id, rapport));
    }

    @PatchMapping("/{id}/actif")
    public ResponseEntity<RapportPlanifie> changerEtat(
            @PathVariable Long id,
            @RequestParam boolean actif) {

        return ResponseEntity.ok(service.changerEtat(id, actif));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimerPlanification(id);
        return ResponseEntity.noContent().build();
    }
}
