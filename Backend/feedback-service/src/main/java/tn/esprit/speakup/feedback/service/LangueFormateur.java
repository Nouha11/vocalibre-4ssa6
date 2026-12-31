package tn.esprit.speakup.feedback.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Un formateur corrige une seule langue : le francais ou l'anglais.
 * Sa langue est un attribut de son compte Keycloak, lu dans le jeton (claim "langue").
 * L'ADMIN n'a pas de langue : il supervise les deux.
 */
@Component
public class LangueFormateur {

    public void verifier(String langueEnregistrement) {
        Authentication utilisateur = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = utilisateur.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (admin) {
            return;
        }
        String langue = utilisateur instanceof JwtAuthenticationToken jeton
                ? jeton.getToken().getClaimAsString("langue") : null;
        if (langue == null) {
            throw new AccessDeniedException("Aucune langue n'est attribuee a ce formateur dans Keycloak");
        }
        if (!langue.equals(langueEnregistrement)) {
            throw new AccessDeniedException("Ce formateur corrige la langue " + langue
                    + ", l'enregistrement est en " + langueEnregistrement);
        }
    }
}
