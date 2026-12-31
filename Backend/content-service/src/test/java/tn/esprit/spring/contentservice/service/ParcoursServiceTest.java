package tn.esprit.spring.contentservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.spring.contentservice.dto.ParcoursRequest;
import tn.esprit.spring.contentservice.entity.Parcours;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.exception.BadRequestException;
import tn.esprit.spring.contentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.contentservice.repository.ParcoursRepository;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ParcoursServiceTest {

    @Mock ParcoursRepository parcoursRepository;
    @Mock SujetOralRepository sujetRepository;
    @InjectMocks ParcoursService service;

    @BeforeEach
    void preparer() {
        lenient().when(sujetRepository.findById(1L)).thenReturn(Optional.of(sujet(1L, Langue.FR)));
        lenient().when(sujetRepository.findById(3L)).thenReturn(Optional.of(sujet(3L, Langue.FR)));
        lenient().when(sujetRepository.findById(7L)).thenReturn(Optional.of(sujet(7L, Langue.EN)));
        lenient().when(parcoursRepository.save(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    @Test
    void lesSujetsGardentLOrdreChoisiParLeFormateur() {
        Parcours cree = service.creer(requete(3L, 1L));
        assertEquals(List.of(3L, 1L), cree.getSujets().stream().map(SujetOral::getId).toList());
    }

    @Test
    void sujetInexistant_400_etRienNEstEnregistre() {
        assertThrows(BadRequestException.class, () -> service.creer(requete(1L, 999L)));
        verify(parcoursRepository, never()).save(any());
    }

    @Test
    void sujetAnglaisDansUnParcoursFrancais_400() {
        assertThrows(BadRequestException.class, () -> service.creer(requete(1L, 7L)));
        verify(parcoursRepository, never()).save(any());
    }

    @Test
    void modifierUnParcoursInconnu_404() {
        assertThrows(ResourceNotFoundException.class, () -> service.modifier(42L, requete(1L)));
    }

    private static ParcoursRequest requete(Long... sujetIds) {
        return new ParcoursRequest("DELF B2", null, Langue.FR, NiveauCECRL.B2, "leila.mansour", List.of(sujetIds));
    }

    private static SujetOral sujet(Long id, Langue langue) {
        SujetOral s = new SujetOral();
        s.setId(id);
        s.setLangue(langue);
        return s;
    }
}
