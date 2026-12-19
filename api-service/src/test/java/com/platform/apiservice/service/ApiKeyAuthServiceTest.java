package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApplicationAuthentifiee;
import com.platform.apiservice.model.ApiKey;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ApiKeyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiKeyAuthServiceTest {

    private static final String PREFIX = "f0e96932";
    private static final String CLE =
            "pk_f0e96932_5e844cc6c4ad67b05e10b3f82a161574492b3b68f9156506";

    private final ApiKeyRepository repository = mock(ApiKeyRepository.class);
    private final ApiKeyGenerator generator = new ApiKeyGenerator();
    private final ApiKeyAuthService service = new ApiKeyAuthService(repository, generator);

    private ApiKey cleEnBase(String statutCle, LocalDateTime expiration,
                             String statutApplication) {
        Application application = new Application();
        application.setId(7L);
        application.setNom("Intranet achats");
        application.setStatut(statutApplication);

        ApiKey apiKey = new ApiKey();
        apiKey.setApplication(application);
        apiKey.setPrefix(PREFIX);
        apiKey.setKeyHash(generator.hasher(CLE));
        apiKey.setStatut(statutCle);
        apiKey.setExpiresAt(expiration);
        return apiKey;
    }

    private void assertRefusee(String cle) {
        ResponseStatusException erreur = assertThrows(
                ResponseStatusException.class, () -> service.verifier(cle));
        assertEquals(HttpStatus.UNAUTHORIZED, erreur.getStatusCode());
        assertEquals("Clé API invalide", erreur.getReason());
    }

    @Test
    void une_cle_valide_est_acceptee() {
        when(repository.findByPrefix(PREFIX))
                .thenReturn(Optional.of(cleEnBase("ACTIVE", null, "ACTIVE")));

        ApplicationAuthentifiee resultat = service.verifier(CLE);

        assertEquals(7L, resultat.id());
        assertEquals("Intranet achats", resultat.nom());
    }

    @Test
    void une_cle_absente_est_refusee() {
        assertRefusee(null);
    }

    @Test
    void une_cle_au_mauvais_format_est_refusee() {
        assertRefusee("abc");
        assertRefusee("pk_seulement");
        assertRefusee("xx_12345678_abcdef");
    }

    @Test
    void un_prefix_inconnu_est_refuse() {
        when(repository.findByPrefix("12345678")).thenReturn(Optional.empty());
        assertRefusee("pk_12345678_abcdef");
    }

    @Test
    void un_secret_incorrect_est_refuse() {
        when(repository.findByPrefix(PREFIX))
                .thenReturn(Optional.of(cleEnBase("ACTIVE", null, "ACTIVE")));
        assertRefusee("pk_" + PREFIX + "_" + "0".repeat(48));
    }

    @Test
    void une_cle_revoquee_est_refusee() {
        when(repository.findByPrefix(PREFIX))
                .thenReturn(Optional.of(cleEnBase("REVOQUEE", null, "ACTIVE")));
        assertRefusee(CLE);
    }

    @Test
    void une_cle_expiree_est_refusee() {
        when(repository.findByPrefix(PREFIX)).thenReturn(Optional.of(
                cleEnBase("ACTIVE", LocalDateTime.now().minusDays(1), "ACTIVE")));
        assertRefusee(CLE);
    }

    @Test
    void une_application_inactive_est_refusee_meme_avec_une_cle_active() {
        when(repository.findByPrefix(PREFIX))
                .thenReturn(Optional.of(cleEnBase("ACTIVE", null, "INACTIVE")));
        assertRefusee(CLE);
    }
}