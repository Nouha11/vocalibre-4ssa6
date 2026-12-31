package tn.esprit.spring.contentservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.exception.ConflictException;
import tn.esprit.spring.contentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.contentservice.repository.ParcoursRepository;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SujetOralServiceTest {

    @Mock SujetOralRepository sujetRepository;
    @Mock ParcoursRepository parcoursRepository;
    @InjectMocks SujetOralService service;

    @Test
    void supprimerUnSujetUtiliseDansUnParcours_409() {
        when(sujetRepository.findById(1L)).thenReturn(Optional.of(new SujetOral()));
        when(parcoursRepository.existsBySujetsId(1L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.supprimer(1L));
        verify(sujetRepository, never()).delete(any());
    }

    @Test
    void supprimerUnSujetLibre() {
        SujetOral sujet = new SujetOral();
        when(sujetRepository.findById(5L)).thenReturn(Optional.of(sujet));
        service.supprimer(5L);
        verify(sujetRepository).delete(sujet);
    }

    @Test
    void leTirageRespecteLaLangue() {
        when(sujetRepository.findAll()).thenReturn(List.of(sujet(Langue.FR), sujet(Langue.EN), sujet(Langue.FR)));
        assertEquals(Langue.EN, service.tirerAuSort(Langue.EN, null, null).getLangue());
    }

    @Test
    void aucunSujetPourCesCriteres_404() {
        when(sujetRepository.findAll()).thenReturn(List.of(sujet(Langue.FR)));
        assertThrows(ResourceNotFoundException.class, () -> service.tirerAuSort(Langue.EN, null, null));
    }

    private static SujetOral sujet(Langue langue) {
        SujetOral s = new SujetOral();
        s.setLangue(langue);
        return s;
    }
}
