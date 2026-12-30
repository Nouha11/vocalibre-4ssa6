import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { GATEWAY } from './config';
import {
  Attestation, Correction, Enregistrement, Evenement, Niveau, Objectif,
  Rapport, Recommandation, Regle, Session, SessionCreee, Sujet,
} from './modeles';

// Un seul service pour tous les appels : chaque adresse est une route de la Gateway.
@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private url = `${GATEWAY}/api`;

  // content-service
  sujets = () => this.http.get<Sujet[]>(`${this.url}/sujets`);
  recommandations = (utilisateurId: number) =>
    this.http.get<Recommandation[]>(`${this.url}/recommandations`, { params: { apprenantId: utilisateurId } });

  // exam-service
  creerSession = (corps: object) => this.http.post<SessionCreee>(`${this.url}/sessions`, corps);
  preparer = (id: number) => this.http.post<Session>(`${this.url}/sessions/${id}/preparation/start`, {});
  passer = (id: number) => this.http.post<Session>(`${this.url}/sessions/${id}/passage/start`, {});
  repondre = (id: number, ordre: number, enregistrementId: number) =>
    this.http.post<Session>(`${this.url}/sessions/${id}/reponses`, { ordre, enregistrementId });
  session = (id: number) => this.http.get<Session>(`${this.url}/sessions/${id}`);
  sessions = (apprenantId: string) =>
    this.http.get<Session[]>(`${this.url}/sessions`, { params: { apprenantId } });

  // recording-service
  enregistrer = (corps: object) => this.http.post<Enregistrement>(`${this.url}/enregistrements`, corps);
  enregistrements = () => this.http.get<Enregistrement[]>(`${this.url}/enregistrements`);
  evenements = () => this.http.get<Evenement[]>(`${this.url}/outbox`);

  // analysis-service
  rapport = (enregistrementId: number) => this.http.get<Rapport>(`${this.url}/analyses/${enregistrementId}`);

  // feedback-service
  corrections = () => this.http.get<Correction[]>(`${this.url}/corrections`);
  corriger = (corps: object) => this.http.post<Correction>(`${this.url}/corrections`, corps);
  modifierCorrection = (id: number, corps: object) =>
    this.http.put<Correction>(`${this.url}/corrections/${id}`, corps);
  supprimerCorrection = (id: number) => this.http.delete<void>(`${this.url}/corrections/${id}`);

  // certification-service
  niveaux = (apprenantId: string) => this.http.get<Niveau[]>(`${this.url}/niveaux/${apprenantId}`);
  attestations = (apprenantId: string) =>
    this.http.get<Attestation[]>(`${this.url}/attestations/apprenant/${apprenantId}`);
  demanderAttestation = (apprenantId: string, langue: string) =>
    this.http.post<Attestation>(`${this.url}/attestations`, { apprenantId, langue });
  attestationPdf = (id: number) =>
    this.http.get(`${this.url}/attestations/${id}/pdf`, { responseType: 'blob' });
  regles = () => this.http.get<Regle[]>(`${this.url}/regles`);
  modifierRegle = (r: Regle) => this.http.put<Regle>(`${this.url}/regles/${r.id}`, r);

  // objectif-service
  objectifs = (apprenantId: string) =>
    this.http.get<Objectif[]>(`${this.url}/objectifs`, { params: { apprenantId } });
  creerObjectif = (corps: object) => this.http.post<Objectif>(`${this.url}/objectifs`, corps);
  supprimerObjectif = (id: number) => this.http.delete<void>(`${this.url}/objectifs/${id}`);
}

// Transforme une erreur HTTP en phrase lisible.
export function messageErreur(e: unknown): string {
  if (!(e instanceof HttpErrorResponse)) return 'Erreur inattendue.';
  if (e.status === 0) return 'La Gateway ne répond pas. Vérifiez que les services sont démarrés.';
  if (e.status === 401) return 'Session expirée : reconnectez-vous (401).';
  if (e.status === 403) return "Vous n'avez pas le rôle nécessaire (403).";
  if (e.status === 503) return e.error?.message ?? 'Un service est momentanément indisponible (503).';
  return e.error?.message ?? e.error?.detail ?? `Erreur ${e.status}.`;
}
