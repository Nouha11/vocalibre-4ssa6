package tn.esprit.spring.contentservice.client;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tn.esprit.spring.contentservice.dto.ErreurDto;
import tn.esprit.spring.contentservice.repository.ProfilErreursRepository;

// Repli : copie locale ProfilErreurs (alimentee par l'evenement analysis.completed)
@Component
@RequiredArgsConstructor
public class AnalysisClientFallback implements AnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(AnalysisClientFallback.class);

    private final ProfilErreursRepository profilRepository;

    @Override
    public List<ErreurDto> erreursApprenant(String apprenantId) {
        log.warn("analysis-service indisponible : repli sur la copie locale ProfilErreurs ({})", apprenantId);
        return profilRepository.findByApprenantIdOrderByOccurrencesDesc(apprenantId).stream()
                .map(ErreurDto::from)
                .toList();
    }
}
