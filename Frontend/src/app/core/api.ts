import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map, switchMap } from 'rxjs';
import { Auth } from './auth';
import { GATEWAY } from './config';
import {
  Attestation, Correction, Enregistrement, Evenement, Langue, Niveau, Objectif, Parcours,
  Rapport, Recommandation, Regle, Session, SessionCreee, Sujet,
} from './modeles';

// Un seul service pour tous les appels : chaque adresse est une route de la Gateway.
@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private auth = inject(Auth);
  private url = `${GATEWAY}/api`;

  // content-service
  sujets = () => this.http.get<Sujet[]>(`${this.url}/sujets`);
  sujet = (id: number) => this.http.get<Sujet>(`${this.url}/sujets/${id}`);
  creerSujet = (corps: object) => this.http.post<Sujet>(`${this.url}/sujets`, corps);
  modifierSujet = (id: number, corps: object) => this.http.put<Sujet>(`${this.url}/sujets/${id}`, corps);
  supprimerSujet = (id: number) => this.http.delete<void>(`${this.url}/sujets/${id}`);
  parcours = () => this.http.get<Parcours[]>(`${this.url}/parcours`);
  creerParcours = (corps: object) => this.http.post<Parcours>(`${this.url}/parcours`, corps);
  supprimerParcours = (id: number) => this.http.delete<void>(`${this.url}/parcours/${id}`);
  recommandations = () =>
    this.http.get<Recommandation[]>(`${this.url}/recommandations`, { params: { apprenantId: this.auth.utilisateurId } });

  // exam-service
  creerSession = (langue: Langue, certification: string, niveauVise: string) =>
    this.http.post<SessionCreee>(`${this.url}/sessions`, { apprenantId: this.auth.id, langue, certification, niveauVise });
  preparer = (id: number) => this.http.post<Session>(`${this.url}/sessions/${id}/preparation/start`, {});
  passer = (id: number) => this.http.post<Session>(`${this.url}/sessions/${id}/passage/start`, {});
  repondre = (id: number, ordre: number, enregistrementId: number) =>
    this.http.post<Session>(`${this.url}/sessions/${id}/reponses`, { ordre, enregistrementId });
  session = (id: number) => this.http.get<Session>(`${this.url}/sessions/${id}`);
  mesSessions = () => this.http.get<Session[]>(`${this.url}/sessions`, { params: { apprenantId: this.auth.id } });
  toutesLesSessions = () => this.http.get<Session[]>(`${this.url}/sessions`);

  // recording-service
  enregistrement = (id: number) => this.http.get<Enregistrement>(`${this.url}/enregistrements/${id}`);
  // Le navigateur ne met pas le jeton dans <audio src="..."> : on telecharge donc le son avec HttpClient
  audio = (id: number) => this.http.get(`${this.url}/enregistrements/${id}/audio`, { responseType: 'blob' });
  enregistrements = () => this.http.get<Enregistrement[]>(`${this.url}/enregistrements`);
  mesEnregistrements = () =>
    this.http.get<Enregistrement[]>(`${this.url}/enregistrements/utilisateur/${this.auth.utilisateurId}`);
  evenements = () => this.http.get<Evenement[]>(`${this.url}/outbox`);

  // Depose le fichier audio, cree l'enregistrement, puis le consentement donne par l'apprenant avant de parler
  deposer(sujetId: number, nomFichier: string, prise: { son: Blob; duree: number }) {
    const fichier = new FormData();
    fichier.append('fichier', prise.son, nomFichier);
    return this.http
      .post<{ cheminStockage: string }>(`${this.url}/enregistrements/audio`, fichier)
      .pipe(
        switchMap(({ cheminStockage }) =>
          this.http.post<Enregistrement>(`${this.url}/enregistrements`, {
            utilisateurId: this.auth.utilisateurId,
            sujetId,
            nomFichier,
            cheminStockage,
            dureeSecondes: Math.max(1, Math.round(prise.duree)),
          }),
        ),
        switchMap((enregistrement) =>
          this.http
            .post(`${this.url}/consentements`, {
              enregistrement: { id: enregistrement.id },
              accepte: true,
              versionPolitique: '1.0',
            })
            .pipe(map(() => enregistrement)),
        ),
      );
  }

  // analysis-service
  rapport = (enregistrementId: number) => this.http.get<Rapport>(`${this.url}/analyses/${enregistrementId}`);
  mesRapports = () =>
    this.http.get<Rapport[]>(`${this.url}/analyses`, { params: { apprenantId: this.auth.utilisateurId } });

  // feedback-service
  corrections = (enregistrementId?: number) =>
    this.http.get<Correction[]>(`${this.url}/corrections`, {
      params: enregistrementId ? new HttpParams().set('enregistrementId', enregistrementId) : {},
    });
  corriger = (corps: object) => this.http.post<Correction>(`${this.url}/corrections`, corps);
  modifierCorrection = (id: number, corps: object) => this.http.put<Correction>(`${this.url}/corrections/${id}`, corps);
  supprimerCorrection = (id: number) => this.http.delete<void>(`${this.url}/corrections/${id}`);

  // certification-service
  mesNiveaux = () => this.http.get<Niveau[]>(`${this.url}/niveaux/${this.auth.id}`);
  attestations = (apprenantId = this.auth.id) =>
    this.http.get<Attestation[]>(`${this.url}/attestations/apprenant/${encodeURIComponent(apprenantId)}`);
  demanderAttestation = (langue: Langue) =>
    this.http.post<Attestation>(`${this.url}/attestations`, { apprenantId: this.auth.id, langue });
  attestationPdf = (id: number) => this.http.get(`${this.url}/attestations/${id}/pdf`, { responseType: 'blob' });
  revoquer = (id: number) => this.http.patch<Attestation>(`${this.url}/attestations/${id}/revoquer`, {});
  controler = (code: string) =>
    this.http.get(`${this.url}/attestations/controle/${encodeURIComponent(code)}`, { responseType: 'text' });
  regles = () => this.http.get<Regle[]>(`${this.url}/regles`);
  modifierRegle = (r: Regle) => this.http.put<Regle>(`${this.url}/regles/${r.id}`, r);

  // objectif-service
  mesObjectifs = () => this.http.get<Objectif[]>(`${this.url}/objectifs`, { params: { apprenantId: this.auth.id } });
  creerObjectif = (corps: object) =>
    this.http.post<Objectif>(`${this.url}/objectifs`, { ...corps, apprenantId: this.auth.id });
  modifierObjectif = (id: number, corps: object) => this.http.put<Objectif>(`${this.url}/objectifs/${id}`, corps);
  supprimerObjectif = (id: number) => this.http.delete<void>(`${this.url}/objectifs/${id}`);

  // Pour la page Administration : une lecture simple de chaque service, a travers la Gateway
  tester = (chemin: string) => this.http.get(`${this.url}/${chemin}`, { responseType: 'text' });
}

// Transforme une erreur HTTP en phrase lisible.
export function messageErreur(e: unknown): string {
  if (!(e instanceof HttpErrorResponse)) return 'Une erreur est survenue. Réessayez.';
  if (e.status === 0) return 'La Gateway ne répond pas. Vérifiez que les services sont démarrés.';
  if (e.status === 401) return 'Votre session a expiré. Reconnectez-vous (401).';
  if (e.status === 403) return "Vous n'avez pas le rôle nécessaire (403).";
  if (e.status === 405) return "Cette action n'est pas encore disponible dans le service (405).";
  if (e.status === 503) return e.error?.message ?? 'Un service est momentanément indisponible. Réessayez dans un instant (503).';
  return e.error?.message ?? e.error?.detail ?? `La demande a été refusée (erreur ${e.status}).`;
}
