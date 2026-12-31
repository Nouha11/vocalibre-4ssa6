package tn.esprit.spring.recordingservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.entity.Enregistrement;

// La voix est une donnee personnelle. Qui peut l'ecouter ?
// - l'ADMIN : toutes les voix ;
// - le FORMATEUR : les enregistrements de sa langue (claim "langue" du jeton) ;
// - l'APPRENANT : seulement sa propre voix (claim "utilisateurId" du jeton).
@Component
public class AccesAudio {

    public void verifier(Enregistrement enregistrement) {
        Authentication utilisateur = SecurityContextHolder.getContext().getAuthentication();
        boolean autorise = aRole(utilisateur, "ADMIN")
                || aRole(utilisateur, "FORMATEUR") && egal(claim(utilisateur, "langue"), enregistrement.getLangue())
                || egal(claim(utilisateur, "utilisateurId"), enregistrement.getUtilisateurId());
        if (!autorise) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas ecouter cet enregistrement");
        }
    }

    private boolean aRole(Authentication utilisateur, String role) {
        return utilisateur.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    private Object claim(Authentication utilisateur, String nom) {
        return utilisateur instanceof JwtAuthenticationToken jeton ? jeton.getToken().getClaims().get(nom) : null;
    }

    private boolean egal(Object claim, Object valeur) {
        return claim != null && valeur != null && claim.toString().equals(valeur.toString());
    }
}
