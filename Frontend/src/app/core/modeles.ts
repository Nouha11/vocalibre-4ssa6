export type Langue = 'FR' | 'EN';
export const NIVEAUX = ['B1', 'B2', 'C1', 'C2'];
export const CERTIFICATIONS: Record<Langue, string[]> = {
  FR: ['DELF', 'DALF', 'TCF'],
  EN: ['CAMBRIDGE', 'IELTS', 'TOEFL'],
};

export const CRITERES = [
  { cle: 'prononciation', nom: 'Prononciation' },
  { cle: 'fluidite', nom: 'Fluidité' },
  { cle: 'intonation', nom: 'Intonation' },
  { cle: 'lexique', nom: 'Lexique' },
  { cle: 'grammaire', nom: 'Grammaire' },
  { cle: 'coherence', nom: 'Cohérence' },
] as const;
export type Critere = (typeof CRITERES)[number]['cle'];
export type Notes = Record<Critere, number>;

export interface Sujet {
  id: number;
  intitule: string;
  theme: string;
  langue: Langue;
  niveau: string;
  typeTache: string;
  documentDeclencheur: string | null;
  dureePreparationSec: number;
  dureeParoleSec: number;
  relances: string[];
}

export interface Recommandation {
  erreurCiblee: string;
  occurrences: number;
  sujet: Sujet;
}

export interface SessionCreee {
  sessionId: number;
  statut: string;
  sujet: Sujet;
}

export interface Session {
  id: number;
  apprenantId: string;
  langue: Langue;
  niveauVise: string;
  statut: string;
  noteExamen: { noteEstimee: number; noteAjusteeFormateur: number | null; validee: boolean } | null;
}

export interface Enregistrement {
  id: number;
  utilisateurId: number;
  sujetId: number;
  nomFichier: string;
  dureeSecondes: number;
  statut: string;
  dateCreation: string;
}

export interface Correction extends Notes {
  id: number;
  enregistrementId: number;
  formateurId: string;
  noteGlobale: number;
  commentaireGeneral: string;
  dateCorrection: string;
  statut: 'BROUILLON' | 'VALIDEE';
}

export interface Rapport {
  enregistrementId: number;
  niveauEstimeCECRL: string;
  scores: Notes;
  conseils: { texte: string }[];
}

export interface Niveau {
  id: number;
  langue: Langue;
  niveau: string;
  dateEstimation: string;
}

export interface Attestation {
  id: number;
  numero: string;
  langue: Langue;
  niveauAtteint: string;
  dateEmission: string;
  codeVerification: string;
  statut: string;
}

export interface Objectif {
  id: number;
  certification: string;
  langue: Langue;
  niveauCible: string;
  dateExamen: string;
  statut: string;
}

export interface Regle {
  id: number;
  niveau: string;
  noteMinimale: number;
  nbSessionsMin: number;
}

export interface Evenement {
  id: number;
  typeEvenement: string;
  aggregateId: number;
  statut: string;
  dateCreation: string;
  datePublication: string | null;
}
