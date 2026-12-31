export type Langue = 'FR' | 'EN';
export type Notes = Record<Critere, number>;

export const CRITERES = [
  { cle: 'prononciation', nom: 'Prononciation' },
  { cle: 'fluidite', nom: 'Fluidité' },
  { cle: 'intonation', nom: 'Intonation' },
  { cle: 'lexique', nom: 'Lexique' },
  { cle: 'grammaire', nom: 'Grammaire' },
  { cle: 'coherence', nom: 'Cohérence' },
] as const;
export type Critere = (typeof CRITERES)[number]['cle'];

// content-service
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
  competencesCiblees: string[];
  auteurId?: string;
}

export interface Parcours {
  id: number;
  titre: string;
  description: string;
  langue: Langue;
  niveau: string;
  sujets: Sujet[];
}

export interface Recommandation {
  erreurCiblee: string;
  occurrences: number;
  sujet: Sujet;
}

// exam-service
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

// recording-service
export interface Enregistrement {
  id: number;
  utilisateurId: number;
  sujetId: number;
  langue: Langue | null;
  nomFichier: string;
  dureeSecondes: number;
  statut: string;
  dateCreation: string;
}

export interface Evenement {
  id: number;
  typeEvenement: string;
  aggregateId: number;
  statut: string;
  dateCreation: string;
  datePublication: string | null;
}

// analysis-service
export interface Rapport {
  enregistrementId: number;
  sujetId: number;
  langue: Langue;
  niveauEstimeCECRL: string;
  dateAnalyse: string;
  transcription: { texte: string; modeleSTT: string; debitMotsParMinute: number; nbPauses: number };
  scores: Notes; // de 0 a 100
  erreurs: { type: string; extrait: string; correction: string; regle: string }[];
  conseils: { texte: string }[];
  erreursParType: Record<string, number>;
}

// feedback-service
export interface Correction extends Notes {
  id: number;
  enregistrementId: number;
  formateurId: string;
  noteGlobale: number;
  commentaireGeneral: string;
  dateCorrection: string;
  statut: 'BROUILLON' | 'VALIDEE';
}

// certification-service
export interface Niveau {
  id: number;
  langue: Langue;
  niveau: string;
  dateEstimation: string;
}

export interface Attestation {
  id: number;
  numero: string;
  apprenantId: string;
  langue: Langue;
  niveauAtteint: string;
  dateEmission: string;
  codeVerification: string;
  statut: string;
}

export interface Regle {
  id: number;
  niveau: string;
  noteMinimale: number;
  nbSessionsMin: number;
}

// objectif-service
export interface Objectif {
  id: number;
  certification: string;
  langue: Langue;
  niveauCible: string;
  dateExamen: string;
  parcoursId: number;
  noteMinimaleRequise: number;
  nbSessionsMinRequis: number;
  statut: string;
}
