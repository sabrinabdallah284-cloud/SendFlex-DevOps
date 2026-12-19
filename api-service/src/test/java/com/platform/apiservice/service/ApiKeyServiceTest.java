package com.platform.apiservice.service;

import com.platform.apiservice.dto.ApiKeyCreatedResponse;
import com.platform.apiservice.dto.ApiKeyResponse;
import com.platform.apiservice.model.ApiKey;
import com.platform.apiservice.model.Application;
import com.platform.apiservice.repository.ApiKeyRepository;
import com.platform.apiservice.repository.ApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApiKeyGenerator generator;

    @Mock
    private ActivityHistoryService historyService;

    @InjectMocks
    private ApiKeyService apiKeyService;

    @Test
    void creerAvecSucces() {
        Application application = new Application();
        application.setId(1L);
        application.setNom("SendFlex");

        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(application));
        when(generator.genererPrefix()).thenReturn("a1b2c3d4");
        when(generator.genererSecret()).thenReturn("secret123");
        when(generator.hasher("pk_a1b2c3d4_secret123"))
                .thenReturn("hash123");

        when(apiKeyRepository.save(any(ApiKey.class)))
                .thenAnswer(invocation -> {
                    ApiKey key = invocation.getArgument(0);
                    key.setId(10L);
                    return key;
                });

        ApiKeyCreatedResponse response = apiKeyService.creer(1L);

        assertEquals(10L, response.id());
        assertEquals("pk_a1b2c3d4_secret123", response.cle());
        assertEquals("a1b2c3d4", response.prefix());
        assertNotNull(response.createdAt());

        verify(apiKeyRepository).save(any(ApiKey.class));
        verify(historyService).enregistrer(
                eq(application),
                eq("API_KEY_GENERATED"),
                contains("a1b2c3d4"),
                eq("SUCCESS")
        );
    }

    @Test
    void creerAvecApplicationInexistante() {
        when(applicationRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> apiKeyService.creer(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(apiKeyRepository, generator, historyService);
    }

    @Test
    void listerLesClesAvecSucces() {
        Application application = new Application();
        application.setId(1L);

        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime expiresAt = createdAt.plusMonths(3);

        ApiKey key = new ApiKey();
        key.setId(10L);
        key.setApplication(application);
        key.setPrefix("a1b2c3d4");
        key.setStatut("ACTIVE");
        key.setCreatedAt(createdAt);
        key.setExpiresAt(expiresAt);

        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(application));
        when(apiKeyRepository.findByApplicationId(1L))
                .thenReturn(List.of(key));

        List<ApiKeyResponse> response = apiKeyService.lister(1L);

        assertEquals(1, response.size());
        assertEquals(10L, response.get(0).id());
        assertEquals("a1b2c3d4", response.get(0).prefix());
        assertEquals("ACTIVE", response.get(0).statut());
        assertEquals(createdAt, response.get(0).createdAt());
        assertEquals(expiresAt, response.get(0).expiresAt());

        verify(apiKeyRepository).findByApplicationId(1L);
    }

    @Test
    void listerAvecApplicationInexistante() {
        when(applicationRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> apiKeyService.lister(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(apiKeyRepository);
    }

    @Test
    void revoquerAvecSucces() {
        Application application = new Application();
        application.setId(1L);

        ApiKey key = new ApiKey();
        key.setId(10L);
        key.setApplication(application);
        key.setPrefix("a1b2c3d4");
        key.setStatut("ACTIVE");

        when(apiKeyRepository.findByIdAndApplicationId(10L, 1L))
                .thenReturn(Optional.of(key));

        apiKeyService.revoquer(1L, 10L);

        assertEquals("REVOQUEE", key.getStatut());

        verify(apiKeyRepository).save(key);
        verify(historyService).enregistrer(
                eq(application),
                eq("API_KEY_REVOKED"),
                contains("a1b2c3d4"),
                eq("WARNING")
        );
    }

    @Test
    void revoquerUneCleInexistante() {
        when(apiKeyRepository.findByIdAndApplicationId(99L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> apiKeyService.revoquer(1L, 99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(apiKeyRepository, never()).save(any(ApiKey.class));
        verifyNoInteractions(historyService);
    }
}