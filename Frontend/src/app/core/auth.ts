import { Injectable, inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { from, switchMap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { GATEWAY, KEYCLOAK } from './config';
import { Langue } from './modeles';

@Injectable({ providedIn: 'root' })
export class Auth {
  private keycloak = new Keycloak(KEYCLOAK);

  // Au demarrage : Keycloak dit si l'utilisateur est deja connecte (check-sso).
  // S'il ne l'est pas, il voit la page publique.
  async demarrer(): Promise<void> {
    await this.keycloak.init({
      onLoad: 'check-sso',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
  }

  get connecte(): boolean {
    return this.keycloak.authenticated ?? false;
  }

  // Ouvre la page de connexion de Keycloak, puis revient a la page demandee
  connecter(retour = '/'): Promise<void> {
    return this.keycloak.login({ locale: 'fr', redirectUri: window.location.origin + retour });
  }

  deconnecter(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  // Jeton a envoyer a la Gateway, renouvele s'il expire dans moins de 30 secondes.
  async jeton(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.connecter(window.location.pathname);
    }
    return this.keycloak.token ?? '';
  }

  // Identifiant Keycloak (claim "sub") : c'est l'apprenantId utilise par les microservices
  get id(): string {
    return this.keycloak.tokenParsed?.sub ?? '';
  }

  get nom(): string {
    return this.keycloak.tokenParsed?.['name'] ?? '';
  }

  get prenom(): string {
    return this.keycloak.tokenParsed?.['given_name'] ?? this.nom;
  }

  // Numero de l'utilisateur dans recording-service (attribut Keycloak)
  get utilisateurId(): number {
    return Number(this.keycloak.tokenParsed?.['utilisateurId'] ?? 0);
  }

  // Un formateur corrige une seule langue (attribut Keycloak) ; vide pour les autres roles
  get langue(): Langue | null {
    return this.keycloak.tokenParsed?.['langue'] ?? null;
  }

  aRole(...roles: string[]): boolean {
    const siens = this.keycloak.tokenParsed?.realm_access?.roles ?? [];
    return roles.some((r) => siens.includes(r));
  }

  // Premiere page de chacun apres la connexion
  get accueil(): string {
    if (this.aRole('ADMIN')) return '/administration';
    if (this.aRole('FORMATEUR')) return '/corrections';
    return '/accueil';
  }
}

// Ajoute "Authorization: Bearer <jeton>" a chaque appel vers la Gateway.
export const jetonInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(Auth);
  if (!req.url.startsWith(GATEWAY) || !auth.connecte) {
    return next(req);
  }
  return from(auth.jeton()).pipe(
    switchMap((jeton) => next(req.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }))),
  );
};

// Ouvre une page seulement aux bons roles (la vraie protection reste dans la Gateway).
export const roleGuard = (...roles: string[]): CanActivateFn => async (_route, etat) => {
  const auth = inject(Auth);
  const router = inject(Router);
  if (!auth.connecte) {
    await auth.connecter(etat.url);
    return false;
  }
  return !roles.length || auth.aRole(...roles) || router.createUrlTree([auth.accueil]);
};
