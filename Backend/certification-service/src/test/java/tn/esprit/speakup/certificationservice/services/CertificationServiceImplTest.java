package tn.esprit.speakup.certificationservice.services;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;
import tn.esprit.speakup.certificationservice.clients.ExamClient;
import tn.esprit.speakup.certificationservice.dto.AttestationRequest;
import tn.esprit.speakup.certificationservice.dto.AttestationResponse;
import tn.esprit.speakup.certificationservice.dto.NoteExamenDto;
import tn.esprit.speakup.certificationservice.dto.SessionExamenDto;
import tn.esprit.speakup.certificationservice.entities.Attestation;
import tn.esprit.speakup.certificationservice.entities.EvenementTraite;
import tn.esprit.speakup.certificationservice.entities.NiveauEstime;
import tn.esprit.speakup.certificationservice.entities.RegleValidation;
import tn.esprit.speakup.certificationservice.enums.Langue;
import tn.esprit.speakup.certificationservice.enums.NiveauCECRL;
import tn.esprit.speakup.certificationservice.enums.StatutAttestation;
import tn.esprit.speakup.certificationservice.exceptions.ServiceIndisponibleException;
import tn.esprit.speakup.certificationservice.producer.LevelEstimatedProducer;
import tn.esprit.speakup.certificationservice.repositories.AttestationRepository;
import tn.esprit.speakup.certificationservice.repositories.EvenementTraiteRepository;
import tn.esprit.speakup.certificationservice.repositories.NiveauEstimeRepository;
import tn.esprit.speakup.certificationservice.repositories.RegleValidationRepository;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class CertificationServiceImplTest {

    private static final String APPRENANT_ID = "apprenant-demo-001";

    @Test
    void emettreAttestation_delivreSiAssezDepreuvesReussies() {
        AtomicInteger saveCount = new AtomicInteger();
        List<SessionExamenDto> sessions = List.of(
                new SessionExamenDto(1L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(10L, 13.5, null, true)),
                new SessionExamenDto(2L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(11L, 11.0, 14.0, true))
        );

        CertificationServiceImpl service = createService(
                NiveauCECRL.B2, 12.0, 2,
                id -> sessions,
                saveCount
        );

        AttestationResponse response = service.emettreAttestation(
                new AttestationRequest(APPRENANT_ID, Langue.FR));

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.apprenantId()).isEqualTo(APPRENANT_ID);
        assertThat(response.langue()).isEqualTo(Langue.FR);
        assertThat(response.niveauAtteint()).isEqualTo(NiveauCECRL.B2);
        assertThat(response.statut()).isEqualTo(StatutAttestation.EMISE);
        assertThat(saveCount.get()).isEqualTo(1);
    }

    @Test
    void emettreAttestation_refuseSiNombreEpreuvesReussiesInsuffisant() {
        AtomicInteger saveCount = new AtomicInteger();
        // 1 seule session FR validee >= 12.0; les autres ne doivent pas compter
        List<SessionExamenDto> sessions = List.of(
                new SessionExamenDto(1L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(10L, 14.0, null, true)),
                new SessionExamenDto(2L, APPRENANT_ID, Langue.FR, "B2", "NOTEE",
                        new NoteExamenDto(11L, 16.0, null, false)),
                new SessionExamenDto(3L, APPRENANT_ID, Langue.EN, "B2", "VALIDEE",
                        new NoteExamenDto(12L, 15.0, null, true)),
                new SessionExamenDto(4L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(13L, 10.5, null, true)),
                new SessionExamenDto(1L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(10L, 14.0, null, true)),
                new SessionExamenDto(6L, APPRENANT_ID, Langue.FR, "B1", "VALIDEE",
                        new NoteExamenDto(15L, 18.0, null, true)),
                new SessionExamenDto(7L, "autre", Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(16L, 18.0, null, true)),
                new SessionExamenDto(5L, APPRENANT_ID, Langue.FR, "B2", "VALIDEE",
                        new NoteExamenDto(14L, 15.0, 11.5, true))
        );

        CertificationServiceImpl service = createService(
                NiveauCECRL.B2, 12.0, 2,
                id -> sessions,
                saveCount
        );

        assertThatThrownBy(() -> service.emettreAttestation(
                new AttestationRequest(APPRENANT_ID, Langue.FR)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Éligibilité non atteinte")
                .hasMessageContaining("1/2");

        assertThat(saveCount.get()).isZero();
    }

    @Test
    void emettreAttestation_refuseSiAucuneSession() {
        AtomicInteger saveCount = new AtomicInteger();
        CertificationServiceImpl service = createService(
                NiveauCECRL.B1, 10.0, 1,
                id -> List.of(),
                saveCount
        );

        assertThatThrownBy(() -> service.emettreAttestation(
                new AttestationRequest(APPRENANT_ID, Langue.FR)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("0/1");

        assertThat(saveCount.get()).isZero();
    }

    @Test
    void emettreAttestation_remonte503SiExamServiceIndisponible() {
        AtomicInteger saveCount = new AtomicInteger();
        Request req = Request.create(
                Request.HttpMethod.GET,
                "http://exam-service/api/sessions?apprenantId=" + APPRENANT_ID,
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                new RequestTemplate()
        );

        CertificationServiceImpl service = createService(
                NiveauCECRL.B2, 12.0, 2,
                id -> {
                    throw new FeignException.ServiceUnavailable("Service Unavailable", req, null, null);
                },
                saveCount
        );

        assertThatThrownBy(() -> service.emettreAttestation(
                new AttestationRequest(APPRENANT_ID, Langue.FR)))
                .isInstanceOf(ServiceIndisponibleException.class)
                .hasMessageContaining("exam-service");

        assertThat(saveCount.get()).isZero();
    }

    @Test
    void traiterExamGraded_metAJourNiveauEtPublieLevelEstimated_etIgnoreDoublon() {
        List<NiveauEstime> savedNiveaux = new ArrayList<>();
        List<NiveauEstime> publishedNiveaux = new ArrayList<>();
        Set<String> processedEventIds = new HashSet<>();

        CertificationServiceImpl service = createServiceForAsync(
                10.0,
                null,
                savedNiveaux,
                publishedNiveaux,
                processedEventIds
        );

        service.traiterExamGraded("evt-1", 1L, "sarra", Langue.FR, NiveauCECRL.B1, 13.5);
        // Doublon avec le même eventId -> ignoré
        service.traiterExamGraded("evt-1", 1L, "sarra", Langue.FR, NiveauCECRL.B1, 13.5);

        assertThat(savedNiveaux).hasSize(1);
        assertThat(savedNiveaux.get(0).getApprenantId()).isEqualTo("sarra");
        assertThat(savedNiveaux.get(0).getLangue()).isEqualTo(Langue.FR);
        assertThat(savedNiveaux.get(0).getNiveau()).isEqualTo(NiveauCECRL.B1);
        assertThat(savedNiveaux.get(0).getSourceSessionId()).isEqualTo(1L);
        assertThat(publishedNiveaux).hasSize(1);
        assertThat(processedEventIds).containsExactly("evt-1");
    }

    @Test
    void traiterExamGraded_noteInsuffisante_nePromeutPasLeNiveau() {
        List<NiveauEstime> savedNiveaux = new ArrayList<>();
        List<NiveauEstime> publishedNiveaux = new ArrayList<>();
        Set<String> processedEventIds = new HashSet<>();

        CertificationServiceImpl service = createServiceForAsync(
                12.0,
                null,
                savedNiveaux,
                publishedNiveaux,
                processedEventIds
        );

        service.traiterExamGraded("evt-2", 2L, "sarra", Langue.FR, NiveauCECRL.B2, 9.5);

        assertThat(savedNiveaux).isEmpty();
        assertThat(publishedNiveaux).isEmpty();
        assertThat(processedEventIds).containsExactly("evt-2");
    }

    private CertificationServiceImpl createService(
            NiveauCECRL niveau,
            double noteMinimale,
            int nbSessionsMin,
            Function<String, List<SessionExamenDto>> examHandler,
            AtomicInteger saveCount) {

        AttestationRepository attestationRepo = proxy(AttestationRepository.class, (method, args) -> {
            if ("save".equals(method.getName())) {
                saveCount.incrementAndGet();
                Attestation a = (Attestation) args[0];
                a.setId(99L);
                return a;
            }
            throw new UnsupportedOperationException(method.getName());
        });

        NiveauEstimeRepository niveauRepo = proxy(NiveauEstimeRepository.class, (method, args) -> {
            if ("findFirstByApprenantIdAndLangueOrderByDateEstimationDesc".equals(method.getName())) {
                return Optional.of(NiveauEstime.builder()
                        .id(1L)
                        .apprenantId(APPRENANT_ID)
                        .langue(Langue.FR)
                        .niveau(niveau)
                        .dateEstimation(LocalDateTime.now())
                        .sourceSessionId(1L)
                        .build());
            }
            throw new UnsupportedOperationException(method.getName());
        });

        RegleValidationRepository regleRepo = proxy(RegleValidationRepository.class, (method, args) -> {
            if ("findByNiveau".equals(method.getName())) {
                return Optional.of(RegleValidation.builder()
                        .id(1L)
                        .niveau(niveau)
                        .noteMinimale(noteMinimale)
                        .nbSessionsMin(nbSessionsMin)
                        .build());
            }
            throw new UnsupportedOperationException(method.getName());
        });

        EvenementTraiteRepository evenementRepo = proxy(EvenementTraiteRepository.class, (method, args) -> {
            throw new UnsupportedOperationException(method.getName());
        });

        ExamClient examClient = examHandler::apply;
        LevelEstimatedProducer producer = mock(LevelEstimatedProducer.class);
        return new CertificationServiceImpl(
                attestationRepo, niveauRepo, regleRepo, evenementRepo, examClient, producer);
    }

    private CertificationServiceImpl createServiceForAsync(
            double noteMinimale,
            NiveauEstime existingNiveau,
            List<NiveauEstime> savedNiveaux,
            List<NiveauEstime> publishedNiveaux,
            Set<String> processedEventIds) {

        AttestationRepository attestationRepo = proxy(AttestationRepository.class, (method, args) -> {
            throw new UnsupportedOperationException(method.getName());
        });

        NiveauEstimeRepository niveauRepo = proxy(NiveauEstimeRepository.class, (method, args) -> {
            if ("findFirstByApprenantIdAndLangueOrderByDateEstimationDesc".equals(method.getName())) {
                return Optional.ofNullable(existingNiveau);
            }
            if ("save".equals(method.getName())) {
                NiveauEstime ne = (NiveauEstime) args[0];
                savedNiveaux.add(ne);
                return ne;
            }
            throw new UnsupportedOperationException(method.getName());
        });

        RegleValidationRepository regleRepo = proxy(RegleValidationRepository.class, (method, args) -> {
            if ("findByNiveau".equals(method.getName())) {
                return Optional.of(RegleValidation.builder()
                        .id(1L)
                        .niveau((NiveauCECRL) args[0])
                        .noteMinimale(noteMinimale)
                        .nbSessionsMin(1)
                        .build());
            }
            throw new UnsupportedOperationException(method.getName());
        });

        EvenementTraiteRepository evenementRepo = proxy(EvenementTraiteRepository.class, (method, args) -> {
            if ("existsById".equals(method.getName())) {
                return processedEventIds.contains(args[0]);
            }
            if ("save".equals(method.getName())) {
                EvenementTraite ev = (EvenementTraite) args[0];
                processedEventIds.add(ev.getEventId());
                return ev;
            }
            throw new UnsupportedOperationException(method.getName());
        });

        ExamClient examClient = id -> List.of();
        LevelEstimatedProducer producer = new LevelEstimatedProducer(null, null) {
            @Override
            public void publier(NiveauEstime niveauEstime) {
                publishedNiveaux.add(niveauEstime);
            }
        };

        return new CertificationServiceImpl(
                attestationRepo, niveauRepo, regleRepo, evenementRepo, examClient, producer);
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, MethodHandler handler) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> handler.invoke(method, args)
        );
    }

    @FunctionalInterface
    private interface MethodHandler {
        Object invoke(java.lang.reflect.Method method, Object[] args);
    }
}
