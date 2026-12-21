package tn.esprit.speakup.analysis.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.speakup.analysis.client.ContentClient;
import tn.esprit.speakup.analysis.client.SujetDTO;

@RestController
@RequestMapping("/api/analyses")
@RequiredArgsConstructor
public class AnalyseController {

    private final ContentClient contentClient;

    // Recupere le sujet aupres de content-service (appel synchrone)
    @GetMapping("/sujet/{id}")
    public SujetDTO sujetAnalyse(@PathVariable Long id) {
        return contentClient.getSujet(id);
    }
}