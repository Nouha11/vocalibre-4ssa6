package tn.esprit.spring.objectifservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import tn.esprit.spring.objectifservice.client.CertificationClient;
import tn.esprit.spring.objectifservice.client.ContentClient;
import tn.esprit.spring.objectifservice.dto.ObjectifRequest;
import tn.esprit.spring.objectifservice.dto.ObjectifUpdateRequest;
import tn.esprit.spring.objectifservice.dto.ParcoursDto;
import tn.esprit.spring.objectifservice.dto.RegleDto;
import tn.esprit.spring.objectifservice.entity.ObjectifCertification;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.objectifservice.entity.enums.StatutObjectif;
import tn.esprit.spring.objectifservice.exception.BadRequestException;
import tn.esprit.spring.objectifservice.exception.ConflictException;
import tn.esprit.spring.objectifservice.exception.ResourceNotFoundException;
import tn.esprit.spring.objectifservice.repository.ObjectifRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Les 5 regles de creation, la modification et le passage a ATTEINT (sans base ni autre service). */
@ExtendWith(MockitoExtension.class)
class ObjectifServiceTest {

    private static final String AHMED = "ahmed.bensalah";
    private static final LocalDate DANS_6_MOIS = LocalDate.now().plusMonths(6);

    @Mock ObjectifRepository repository;
    @Mock CertificationClient certificationClient;
    @Mock ContentClient contentClient;
    @Mock AccesObjectif acces;
    @InjectMocks ObjectifService service;

    @Test
    void regle1_langueDifferenteDeLaCertification_400() {
        ObjectifRequest req = new ObjectifRequest(AHMED, Certification.DELF, Langue.EN, NiveauCECRL.B2, DANS_6_MOIS);
        assertThatThrownBy(() -> service.creer(req)).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(certificationClient, contentClient, repository);
    }

    @Test
    void regle2_dateDuJourOuPassee_400() {
        for (LocalDate date : List.of(LocalDate.now(), LocalDate.now().minusDays(1))) {
            assertThatThrownBy(() -> service.creer(delfB2(date))).isInstanceOf(BadRequestException.class);
        }
        verifyNoInteractions(certificationClient, contentClient, repository);
    }

    @Test
    void regle3_aucuneRegleDeValidationPourLeNiveau_404() {
        when(certificationClient.findAllRegles()).thenReturn(List.of(new RegleDto(1L, "B1", 10.0, 1)));
        assertThatThrownBy(() -> service.creer(delfB2(DANS_6_MOIS))).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void regle4_aucunParcours_404() {
        regleB2();
        when(contentClient.findParcours("FR", "B2")).thenReturn(List.of());
        assertThatThrownBy(() -> service.creer(delfB2(DANS_6_MOIS))).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void regle5_objectifDejaEnCours_409() {
        regleB2();
        parcoursB2();
        when(repository.existsByApprenantIdAndCertificationAndStatut(AHMED, Certification.DELF, StatutObjectif.EN_COURS))
                .thenReturn(true);
        assertThatThrownBy(() -> service.creer(delfB2(DANS_6_MOIS))).isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void creation_copieLaRegleEtLeParcours() {
        regleB2();
        parcoursB2();
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        ObjectifCertification cree = service.creer(delfB2(DANS_6_MOIS));

        assertThat(cree.getApprenantId()).isEqualTo(AHMED);
        assertThat(cree.getParcoursId()).isEqualTo(1L);
        assertThat(cree.getNoteMinimaleRequise()).isEqualTo(12.0);
        assertThat(cree.getNbSessionsMinRequis()).isEqualTo(2);
    }

    @Test
    void objectifDUnAutre_niModifieNiSupprime() {
        when(repository.findById(1L)).thenReturn(Optional.of(objectif(NiveauCECRL.B2)));
        doThrow(new AccessDeniedException("interdit")).when(acces).verifier(AHMED);

        assertThatThrownBy(() -> service.detail(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.modifier(1L, new ObjectifUpdateRequest(null, StatutObjectif.ABANDONNE)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.creer(delfB2(DANS_6_MOIS))).isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    @Test
    void modifier_datePassee_400() {
        when(repository.findById(1L)).thenReturn(Optional.of(objectif(NiveauCECRL.B2)));
        ObjectifUpdateRequest req = new ObjectifUpdateRequest(LocalDate.now().minusDays(1), null);
        assertThatThrownBy(() -> service.modifier(1L, req)).isInstanceOf(BadRequestException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void levelEstimated_seulsLesNiveauxAtteintsChangent() {
        ObjectifCertification b1 = objectif(NiveauCECRL.B1);
        ObjectifCertification b2 = objectif(NiveauCECRL.B2);
        ObjectifCertification c1 = objectif(NiveauCECRL.C1);
        when(repository.findByApprenantIdAndLangueAndStatut(AHMED, Langue.FR, StatutObjectif.EN_COURS))
                .thenReturn(List.of(b1, b2, c1));

        assertThat(service.marquerAtteints(AHMED, Langue.FR, NiveauCECRL.B2)).isEqualTo(2);

        assertThat(b1.getStatut()).isEqualTo(StatutObjectif.ATTEINT);
        assertThat(b2.getStatut()).isEqualTo(StatutObjectif.ATTEINT);
        assertThat(c1.getStatut()).isEqualTo(StatutObjectif.EN_COURS);
        // message RabbitMQ : pas d'utilisateur connecte, donc pas de controle d'acces
        verifyNoInteractions(acces);
    }

    private ObjectifRequest delfB2(LocalDate date) {
        return new ObjectifRequest(AHMED, Certification.DELF, Langue.FR, NiveauCECRL.B2, date);
    }

    private void regleB2() {
        when(certificationClient.findAllRegles()).thenReturn(List.of(new RegleDto(2L, "B2", 12.0, 2)));
    }

    private void parcoursB2() {
        when(contentClient.findParcours("FR", "B2"))
                .thenReturn(List.of(new ParcoursDto(1L, "Preparer le DELF B2", "", "FR", "B2")));
    }

    private ObjectifCertification objectif(NiveauCECRL niveau) {
        return ObjectifCertification.builder()
                .id(1L).apprenantId(AHMED).certification(Certification.DELF).langue(Langue.FR)
                .niveauCible(niveau).dateExamen(DANS_6_MOIS).parcoursId(1L).statut(StatutObjectif.EN_COURS)
                .build();
    }
}
