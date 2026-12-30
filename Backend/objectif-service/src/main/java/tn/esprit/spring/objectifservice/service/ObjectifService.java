package tn.esprit.spring.objectifservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.objectifservice.client.CertificationClient;
import tn.esprit.spring.objectifservice.client.ContentClient;
import tn.esprit.spring.objectifservice.dto.*;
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

@Service
@RequiredArgsConstructor
public class ObjectifService {

    private final ObjectifRepository repository;
    private final CertificationClient certificationClient;
    private final ContentClient contentClient;
    private final AccesObjectif acces;

    /** Liste des objectifs, filtres facultatifs. Un apprenant ne recoit que les siens. */
    public List<ObjectifCertification> lister(String apprenantId, Certification certification) {
        String proprietaire = acces.filtrer(apprenantId);
        return repository.findAll().stream()
                .filter(o -> proprietaire == null || o.getApprenantId().equals(proprietaire))
                .filter(o -> certification == null || o.getCertification() == certification)
                .toList();
    }

    /** 404 si l'objectif n'existe pas, 403 s'il appartient a un autre apprenant. */
    public ObjectifCertification trouver(Long id) {
        ObjectifCertification objectif = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Objectif " + id + " introuvable"));
        acces.verifier(objectif.getApprenantId());
        return objectif;
    }

    /** Un objectif enrichi avec sa regle et son parcours (2 appels Feign). */
    public ObjectifDetail detail(Long id) {
        ObjectifCertification objectif = trouver(id);
        RegleDto regle = regleDuNiveau(objectif.getNiveauCible());
        ParcoursDto parcours = contentClient.findParcoursById(objectif.getParcoursId());
        return new ObjectifDetail(objectif, regle, parcours);
    }

    /**
     * Creation d'un objectif (un apprenant ne peut le creer que pour lui-meme, sinon 403). Regles :
     * 1. la langue doit etre celle de la certification (DELF/DALF/TCF : FR ; CAMBRIDGE/IELTS/TOEFL : EN), sinon 400 ;
     * 2. la date d'examen doit etre dans le futur, sinon 400 ;
     * 3. une regle de validation doit exister pour le niveau vise (appel CertificationClient), sinon 404 ;
     * 4. un parcours doit exister pour la langue et le niveau (appel ContentClient), sinon 404 ;
     * 5. un apprenant n'a qu'un objectif EN_COURS par certification, sinon 409.
     */
    @Transactional
    public ObjectifCertification creer(ObjectifRequest req) {
        acces.verifier(req.apprenantId());

        // Regle 1
        if (req.certification().getLangue() != req.langue()) {
            throw new BadRequestException("La certification " + req.certification()
                    + " evalue la langue " + req.certification().getLangue() + ", pas " + req.langue());
        }

        // Regle 2
        verifierDateFuture(req.dateExamen());

        // Regle 3 : appel synchrone vers certification-service
        RegleDto regle = regleDuNiveau(req.niveauCible());

        // Regle 4 : appel synchrone vers content-service
        List<ParcoursDto> parcours = contentClient.findParcours(req.langue().name(), req.niveauCible().name());
        if (parcours.isEmpty()) {
            throw new ResourceNotFoundException("Aucun parcours " + req.langue() + " " + req.niveauCible()
                    + " dans content-service");
        }

        // Regle 5
        if (repository.existsByApprenantIdAndCertificationAndStatut(
                req.apprenantId(), req.certification(), StatutObjectif.EN_COURS)) {
            throw new ConflictException("L'apprenant " + req.apprenantId()
                    + " a deja un objectif " + req.certification() + " en cours");
        }

        ObjectifCertification objectif = ObjectifCertification.builder()
                .apprenantId(req.apprenantId())
                .certification(req.certification())
                .langue(req.langue())
                .niveauCible(req.niveauCible())
                .dateExamen(req.dateExamen())
                .parcoursId(parcours.get(0).id())
                .noteMinimaleRequise(regle.noteMinimale())
                .nbSessionsMinRequis(regle.nbSessionsMin())
                .build();
        return repository.save(objectif);
    }

    /** Modifier la date d'examen ou le statut (champs absents : inchanges). */
    @Transactional
    public ObjectifCertification modifier(Long id, ObjectifUpdateRequest req) {
        ObjectifCertification objectif = trouver(id);
        if (req.dateExamen() != null) {
            verifierDateFuture(req.dateExamen());
            objectif.setDateExamen(req.dateExamen());
        }
        if (req.statut() != null) {
            objectif.setStatut(req.statut());
        }
        return repository.save(objectif);
    }

    /**
     * level.estimated : passe a ATTEINT les objectifs EN_COURS de l'apprenant dans cette langue
     * dont le niveau vise est atteint (niveau estime superieur ou egal au niveau cible).
     * Un message recu deux fois ne change rien : l'objectif n'est plus EN_COURS.
     */
    @Transactional
    public int marquerAtteints(String apprenantId, Langue langue, NiveauCECRL niveauEstime) {
        List<ObjectifCertification> atteints = repository
                .findByApprenantIdAndLangueAndStatut(apprenantId, langue, StatutObjectif.EN_COURS).stream()
                .filter(o -> niveauEstime.compareTo(o.getNiveauCible()) >= 0)
                .toList();
        atteints.forEach(o -> o.setStatut(StatutObjectif.ATTEINT));
        repository.saveAll(atteints);
        return atteints.size();
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    /** Regle de validation du niveau, recuperee aupres de certification-service. */
    private RegleDto regleDuNiveau(NiveauCECRL niveau) {
        return certificationClient.findAllRegles().stream()
                .filter(r -> niveau.name().equals(r.niveau()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Aucune regle de validation pour le niveau "
                        + niveau + " dans certification-service"));
    }

    private void verifierDateFuture(LocalDate date) {
        if (!date.isAfter(LocalDate.now())) {
            throw new BadRequestException("La date d'examen doit etre dans le futur");
        }
    }
}
