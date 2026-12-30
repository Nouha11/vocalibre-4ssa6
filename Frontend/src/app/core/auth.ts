import { Injectable } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { from, switchMap } from 'rxjs';
import Keycloak from 'keycloak-js';
import { GATEWAY, KEYCLOAK } from './config';

@Injectable({ providedIn: 'root' })
export class Auth {
  private keycloak = new Keycloak(KEYCLOAK);

  // Au demarrage : si l'utilisateur n'est pas connecte, Keycloak affiche sa page de connexion.
  async demarrer(): Promise<void> {
    await this.keycloak.init({
      onLoad: 'login-required',
      locale: 'fr',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
  }

  // Jeton a envoyer a la Gateway, renouvele s'il expire dans moins de 30 secondes.
  async jeton(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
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

  // Numero de l'utilisateur dans recording-service (attribut Keycloak)
  get utilisateurId(): number {
    return Number(this.keycloak.tokenParsed?.['utilisateurId'] ?? 0);
  }

  aRole(...roles: string[]): boolean {
    const siens = this.keycloak.tokenParsed?.realm_access?.roles ?? [];
    return roles.some((r) => siens.includes(r));
  }

  deconnecter(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}

// Ajoute "Authorization: Bearer <jeton>" a chaque appel vers la Gateway.
export const jetonInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY)) {
    return next(req);
  }
  return from(inject(Auth).jeton()).pipe(
    switchMap((jeton) => next(req.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }))),
  );
};

// Masque une page a ceux qui n'ont pas le role (la vraie protection reste dans la Gateway).
export const roleGuard = (...roles: string[]): CanActivateFn => () =>
  inject(Auth).aRole(...roles) || inject(Router).createUrlTree(['/sujets']);
