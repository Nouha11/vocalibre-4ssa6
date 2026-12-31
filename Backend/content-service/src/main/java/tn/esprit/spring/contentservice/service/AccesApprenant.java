package tn.esprit.spring.contentservice.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Un APPRENANT ne voit que ses propres recommandations (403 sinon).
// Un FORMATEUR ou un ADMIN voit celles de tous les apprenants.
@Component
public class AccesApprenant {

    public void verifier(String apprenantId) {
        Authentication utilisateur = SecurityContextHolder.getContext().getAuthentication();
        if (!voitTout(utilisateur) && !identifiant(utilisateur).equals(apprenantId)) {
            throw new AccessDeniedException("Ces recommandations appartiennent a un autre apprenant");
        }
    }

    private boolean voitTout(Authentication utilisateur) {
        return utilisateur.getAuthorities().stream()
                .anyMatch(a -> "ROLE_FORMATEUR".equals(a.getAuthority()) || "ROLE_ADMIN".equals(a.getAuthority()));
    }

    // recording et analysis identifient l'apprenant par le claim numerique "utilisateurId" du jeton.
    // S'il est absent, on utilise le claim "sub" (getName).
    private String identifiant(Authentication utilisateur) {
        if (utilisateur instanceof JwtAuthenticationToken jeton) {
            Object id = jeton.getToken().getClaims().get("utilisateurId");
            if (id != null) {
                return id.toString();
            }
        }
        return utilisateur.getName();
    }
}
