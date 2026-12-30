package tn.esprit.spring.objectifservice.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Un APPRENANT ne voit et ne modifie que ses propres objectifs.
// Un FORMATEUR ou un ADMIN a acces a ceux de tous les apprenants.
@Component
public class AccesObjectif {

    /** Refuse (403) si l'objectif appartient a un autre apprenant. */
    public void verifier(String apprenantId) {
        if (!voitTout() && !utilisateur().getName().equals(apprenantId)) {
            throw new AccessDeniedException("Cet objectif appartient a un autre apprenant");
        }
    }

    /** Filtre a appliquer a la liste : null = tous les apprenants. */
    public String filtrer(String apprenantId) {
        if (apprenantId == null && !voitTout()) {
            return utilisateur().getName();
        }
        if (apprenantId != null) {
            verifier(apprenantId);
        }
        return apprenantId;
    }

    private boolean voitTout() {
        return utilisateur().getAuthorities().stream()
                .anyMatch(a -> "ROLE_FORMATEUR".equals(a.getAuthority()) || "ROLE_ADMIN".equals(a.getAuthority()));
    }

    // Utilisateur du jeton : getName() = claim "sub", l'apprenantId utilise par les microservices
    private Authentication utilisateur() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
