import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { CRITERES, Correction, Enregistrement, Notes, Rapport } from '../../core/modeles';

const NOTES_VIDES: Notes = { prononciation: 10, fluidite: 10, intonation: 10, lexique: 10, grammaire: 10, coherence: 10 };

@Component({ selector: 'app-corrections', imports: [FormsModule, DatePipe, DecimalPipe], templateUrl: './corrections.html' })
export class Corrections {
  private api = inject(Api);
  criteres = CRITERES;

  enregistrements = signal<Enregistrement[]>([]);
  corrections = signal<Correction[]>([]);
  erreur = signal('');
  message = signal('');

  // Seuls les enregistrements analyses et pas encore corriges
  aCorriger = computed(() => {
    const faits = new Set(this.corrections().map((c) => c.enregistrementId));
    return this.enregistrements().filter((e) => e.statut === 'ANALYZED' && !faits.has(e.id));
  });

  // Formulaire : une nouvelle correction (id = null) ou une correction existante
  id: number | null = null;
  enregistrementId = signal<number | null>(null);
  rapport = signal<Rapport | null>(null);
  notes: Notes = { ...NOTES_VIDES };
  commentaire = '';

  constructor() {
    this.charger();
  }

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.enregistrements().subscribe({ next: (e) => this.enregistrements.set(e), error: erreur });
    this.api.corrections().subscribe({ next: (c) => this.corrections.set(c.reverse()), error: erreur });
  }

  ouvrir(enregistrementId: number, correction?: Correction): void {
    this.erreur.set('');
    this.message.set('');
    this.id = correction?.id ?? null;
    this.commentaire = correction?.commentaireGeneral ?? '';
    this.notes = { ...NOTES_VIDES };
    if (correction) {
      for (const c of CRITERES) this.notes[c.cle] = correction[c.cle];
    }
    this.rapport.set(null);
    this.enregistrementId.set(enregistrementId);
    this.api.rapport(enregistrementId).subscribe({ next: (r) => this.rapport.set(r), error: () => {} });
  }

  fermer(): void {
    this.enregistrementId.set(null);
  }

  sauver(statut: 'BROUILLON' | 'VALIDEE'): void {
    const corps = { ...this.notes, commentaireGeneral: this.commentaire, statut };
    this.executer(
      this.id === null
        ? this.api.corriger({ ...corps, enregistrementId: this.enregistrementId() })
        : this.api.modifierCorrection(this.id, corps),
      statut === 'VALIDEE' ? 'Correction validée.' : 'Brouillon enregistré.',
    );
  }

  supprimer(c: Correction): void {
    if (confirm(`Supprimer la correction de l'enregistrement ${c.enregistrementId} ?`)) {
      this.executer(this.api.supprimerCorrection(c.id), 'Correction supprimée.');
    }
  }

  private executer(appel: Observable<unknown>, message: string): void {
    this.erreur.set('');
    appel.subscribe({
      next: () => {
        this.message.set(message);
        this.fermer();
        this.charger();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
