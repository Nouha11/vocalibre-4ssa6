package tn.esprit.speakup.exam.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Ajoute un jeton a chaque appel Feign (content-service, feedback-service) :
// - requete d'un utilisateur : on retransmet son jeton ;
// - message RabbitMQ (correction.validee) : pas d'utilisateur, exam-service demande
//   son propre jeton a Keycloak (compte de service, grant type client_credentials).
@Component
public class FeignTokenInterceptor implements RequestInterceptor {

    private final OAuth2AuthorizedClientManager clientManager;

    public FeignTokenInterceptor(ClientRegistrationRepository registrations,
                                 OAuth2AuthorizedClientService clients) {
        this.clientManager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton());
    }

    private String jeton() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            return jwt.getToken().getTokenValue();
        }
        OAuth2AuthorizeRequest demande = OAuth2AuthorizeRequest
                .withClientRegistrationId("exam-service").principal("exam-service").build();
        return clientManager.authorize(demande).getAccessToken().getTokenValue();
    }
}
