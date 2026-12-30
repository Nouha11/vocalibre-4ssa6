import { Pipe, PipeTransform } from '@angular/core';
import { CRITERES, Langue, Notes, Rapport } from './modeles';

// Les mots affiches a l'ecran, au meme endroit pour toute l'application.

export const NIVEAUX = ['B1', 'B2', 'C1', 'C2'];
export const NOMS_NIVEAUX: Record<string, string> = {
  B1: 'Seuil',
  B2: 'Avancé',
  C1: 'Autonome',
  C2: 'Maîtrise',
};

export const LANGUES: Record<Langue, string> = { FR: 'Français', EN: 'Anglais' };

// Le DELF s'arrete a B2, le DALF commence a C1
export const CERTIFICATIONS: { nom: string; langue: Langue; niveaux: string[] }[] = [
  { nom: 'DELF', langue: 'FR', niveaux: ['B1', 'B2'] },
  { nom: 'DALF', langue: 'FR', niveaux: ['C1', 'C2'] },
  { nom: 'TCF', langue: 'FR', niveaux: NIVEAUX },
  { nom: 'CAMBRIDGE', langue: 'EN', niveaux: NIVEAUX },
  { nom: 'IELTS', langue: 'EN', niveaux: NIVEAUX },
  { nom: 'TOEFL', langue: 'EN', niveaux: NIVEAUX },
];

export const TACHES: Record<string, string> = {
  ENTRETIEN: 'Entretien',
  INTERACTION: 'Jeu de rôle',
  MONOLOGUE: 'Point de vue',
  DESCRIPTION_IMAGE: "Description d'image",
  EXPOSE_DEBAT: 'Exposé et débat',
};

const STATUTS: Record<string, string> = {
  CREEE: 'Pas commencée',
  EN_PREPARATION: 'Interrompue',
  EN_PASSAGE: 'Interrompue',
  EN_ANALYSE: 'En analyse',
  NOTEE: 'Chez le formateur',
  VALIDEE: 'Note finale',
  EN_COURS: 'En cours',
  ATTEINT: 'Atteint',
  ABANDONNE: 'Abandonné',
  EMISE: 'Valide',
  REVOQUEE: 'Révoquée',
};
export const statut = (code: string) => STATUTS[code] ?? code;

// 'FLUIDITE' (services) -> 'Fluidité' (ecran)
export const nomCritere = (code: string) =>
  CRITERES.find((c) => c.cle === code.toLowerCase())?.nom ?? code;

// L'analyse donne des scores sur 100, l'examen note sur 20
export function surVingt(scores: Notes): Notes {
  const notes = {} as Notes;
  for (const c of CRITERES) notes[c.cle] = scores[c.cle] / 5;
  return notes;
}

// Moyenne de plusieurs analyses, critere par critere, sur 20
export function moyenne(rapports: Rapport[]): Notes {
  const notes = {} as Notes;
  for (const c of CRITERES) {
    notes[c.cle] = rapports.reduce((somme, r) => somme + r.scores[c.cle], 0) / rapports.length / 5;
  }
  return notes;
}

// "session-12-question-2.webm" -> { session: 12, question: 2 } ; null pour un entrainement
export function epreuveDe(nomFichier: string): { session: number; question: number } | null {
  const trouve = /^session-(\d+)-question-(\d+)/.exec(nomFichier);
  return trouve ? { session: Number(trouve[1]), question: Number(trouve[2]) } : null;
}

// 95 -> "1:35"
@Pipe({ name: 'chrono' })
export class ChronoPipe implements PipeTransform {
  transform(secondes: number): string {
    const s = Math.max(0, Math.round(secondes));
    return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
  }
}

// 90 -> "1 min 30", 600 -> "10 min"
@Pipe({ name: 'minutes' })
export class MinutesPipe implements PipeTransform {
  transform(secondes: number): string {
    const minutes = Math.floor(secondes / 60);
    const reste = Math.round(secondes % 60);
    if (!minutes) return `${reste} s`;
    return reste ? `${minutes} min ${String(reste).padStart(2, '0')}` : `${minutes} min`;
  }
}

// "la vie ?" : la ponctuation ne passe jamais seule a la ligne
@Pipe({ name: 'insecable' })
export class InsecablePipe implements PipeTransform {
  transform = (texte: string): string => texte.replace(/ (?=[?!:;])/g, '\u00a0');
}
