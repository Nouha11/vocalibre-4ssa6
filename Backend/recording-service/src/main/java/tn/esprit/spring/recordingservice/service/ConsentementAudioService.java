
package tn.esprit.spring.recordingservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.entity.ConsentementAudio;
import tn.esprit.spring.recordingservice.repository.ConsentementAudioRepository;
import tn.esprit.spring.recordingservice.repository.EnregistrementRepository;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ConsentementAudioService {

    private final ConsentementAudioRepository consentementAudioRepository;
    private final EnregistrementRepository enregistrementRepository;

    // 1. Ajouter un consentement
    public ConsentementAudio ajouter(ConsentementAudio consentement) {

        // Vérifier que l'enregistrement est indiqué et existe
        if (consentement.getEnregistrement() == null || consentement.getEnregistrement().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "enregistrement.id est obligatoire");
        }
        Long enregistrementId = consentement.getEnregistrement().getId();
        if (!enregistrementRepository.existsById(enregistrementId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enregistrement " + enregistrementId + " introuvable");
        }

        // Vérifier si un consentement existe déjà
        if (consentementAudioRepository.existsByEnregistrement_Id(enregistrementId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un consentement existe déjà pour cet enregistrement."
            );
        }

        // Vérifier que le consentement est accepté
        if (!Boolean.TRUE.equals(consentement.getAccepte())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le consentement audio doit être accepté pour envoyer un enregistrement."
            );
        }

        return consentementAudioRepository.save(consentement);
    }

    // 2. Récupérer un consentement par son ID
    @Transactional(readOnly = true)
    public Optional<ConsentementAudio> recupererParId(Long id) {
        return consentementAudioRepository.findById(id);
    }

    // 3. Récupérer le consentement d'un enregistrement
    @Transactional(readOnly = true)
    public Optional<ConsentementAudio> recupererParEnregistrement(Long enregistrementId) {
        return consentementAudioRepository.findByEnregistrement_Id(enregistrementId);
    }

    // 4. Vérifier si un enregistrement possède un consentement
    @Transactional(readOnly = true)
    public boolean possedeConsentement(Long enregistrementId) {
        return consentementAudioRepository.existsByEnregistrement_Id(enregistrementId);
    }

    // 5. Récupérer tous les consentements
    @Transactional(readOnly = true)
    public java.util.List<ConsentementAudio> recupererTous() {
        return consentementAudioRepository.findAll();
    }
}
