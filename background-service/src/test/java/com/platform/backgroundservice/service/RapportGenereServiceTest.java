package com.platform.backgroundservice.service;

import com.platform.backgroundservice.entity.RapportGenere;
import com.platform.backgroundservice.repository.RapportGenereRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RapportGenereServiceTest {

    @Mock
    private RapportGenereRepository repository;

    @InjectMocks
    private RapportGenereService service;

    @Test
    void enregistrerUnRapport() {
        byte[] contenu = "PDF-TEST".getBytes();

        when(repository.save(any(RapportGenere.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RapportGenere resultat = service.enregistrerRapport(
                "AI",
                "Rapport des evaluations IA",
                "PDF",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                1L,
                contenu
        );

        assertEquals("AI", resultat.getType());
        assertEquals("Rapport des evaluations IA", resultat.getNom());
        assertEquals("PDF", resultat.getFormat());
        assertEquals(1L, resultat.getEntrepriseId());
        assertArrayEquals(contenu, resultat.getContenuFichier());
        assertEquals("Rapport_des_evaluations_IA.pdf", resultat.getNomFichier());

        verify(repository).save(any(RapportGenere.class));
    }

    @Test
    void recupererTousLesRapports() {
        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport test");

        when(repository.findAllByOrderByDateGenerationDesc())
                .thenReturn(List.of(rapport));

        List<RapportGenere> resultat = service.recupererRapports();

        assertEquals(1, resultat.size());
        assertEquals("Rapport test", resultat.get(0).getNom());

        verify(repository).findAllByOrderByDateGenerationDesc();
    }

    @Test
    void recupererUnRapportExistant() {
        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport test");

        when(repository.findById(1L))
                .thenReturn(Optional.of(rapport));

        RapportGenere resultat = service.recupererRapport(1L);

        assertNotNull(resultat);
        assertEquals("Rapport test", resultat.getNom());

        verify(repository).findById(1L);
    }

    @Test
    void retournerErreurSiRapportIntrouvable() {
        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.recupererRapport(99L)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(repository).findById(99L);
    }

    @Test
    void supprimerUnRapportExistant() {
        RapportGenere rapport = new RapportGenere();
        rapport.setNom("Rapport à supprimer");

        when(repository.findById(1L))
                .thenReturn(Optional.of(rapport));

        service.supprimerRapport(1L);

        verify(repository).findById(1L);
        verify(repository).delete(rapport);
    }
}