import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { InsecablePipe, MinutesPipe, epreuveDe, surVingt } from '../../core/libelles';
import { CRITERES, Correction, Critere, Enregistrement, Notes, Rapport, Sujet } from '../../core/modeles';

const arrondir = (note: number) => Math.round(note * 2) / 2; // au demi-point

// Le bureau du formateur : la file d'attente a gauche, la copie a corriger a droite.
@Component({
  selector: 'app-corrections',
  imports: [FormsModule, DatePipe, DecimalPipe, MinutesPipe, InsecablePipe],
  templateUrl: './corrections.html',
  styleUrl: './corrections.css',
})
export class Corrections {
  private api = inject(Api);
  criteres = CRITERES;

  enregistrements = signal<Enregistrement[]>([]);
  corrections = signal<Correction[]>([]);
  sujets = signal<Sujet[]>([]);
  erreur = signal('');
  message = signal('');

  // Analyses et pas encore corriges ; les epreuves blanches d'abord, car une note en depend
  aCorriger = computed(() => {
    const faits = new Set(this.corrections().map((c) => c.enregistrementId));
    return this.enregistrements()
      .filter((e) => e.statut === 'ANALYZED' && !faits.has(e.id))
      .sort((a, b) => Number(!!epreuveDe(b.nomFichier)) - Number(!!epreuveDe(a.nomFichier)) || a.id - b.id);
  });
  faites = computed(() => [...this.corrections()].sort((a, b) => b.id - a.id));

  // La copie ouverte
  copie = viewChild<ElementRef<HTMLElement>>('copie');
  ouvert = signal<Enregistrement | null>(null);
  correction = signal<Correction | null>(null); // null : nouvelle correction
  rapport = signal<Rapport | null>(null);
  notes = signal<Notes | null>(null);
  commentaire = '';
  suggestions = computed(() => (this.rapport() ? surVingt(this.rapport()!.scores) : null));
  // La meme moyenne que feedback-service
  globale = computed(() => {
    const n = this.notes();
    return n ? CRITERES.reduce((somme, c) => somme + n[c.cle], 0) / CRITERES.length : 0;
  });

  constructor() {
    this.api.sujets().subscribe({ next: (s) => this.sujets.set(s), error: () => {} });
    this.charger();
  }

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.corrections().subscribe({
      next: (c) => {
        this.corrections.set(c);
        this.api.enregistrements().subscribe({
          next: (e) => {
            this.enregistrements.set(e);
            if (!this.ouvert() && this.aCorriger().length) this.ouvrir(this.aCorriger()[0]);
          },
          error: erreur,
        });
      },
      error: erreur,
    });
  }

  origine(e: Enregistrement): string {
    const epreuve = epreuveDe(e.nomFichier);
    return epreuve ? `Épreuve ${epreuve.session}, réponse ${epreuve.question}` : 'Entraînement';
  }
  sujet = (id: number) => this.sujets().find((s) => s.id === id);
  enregistrement = (id: number) => this.enregistrements().find((e) => e.id === id);

  // Les notes partent de l'analyse automatique : le formateur les ajuste
  ouvrir(e: Enregistrement | undefined, correction: Correction | null = null): void {
    if (!e) return;
    this.erreur.set('');
    this.ouvert.set(e);
    this.correction.set(correction);
    this.commentaire = correction?.commentaireGeneral ?? '';
    this.rapport.set(null);
    this.notes.set(null);
    this.api.rapport(e.id).subscribe({
      next: (r) => {
        this.rapport.set(r);
        const depart = correction ?? surVingt(r.scores);
        const notes = {} as Notes;
        for (const c of CRITERES) notes[c.cle] = correction ? depart[c.cle] : arrondir(depart[c.cle]);
        this.notes.set(notes);
      },
      error: (err) => this.erreur.set(messageErreur(err)),
    });
  }

  choisir(e: Enregistrement | undefined, correction: Correction | null = null): void {
    this.ouvrir(e, correction);
    // Sur telephone, la copie est sous la liste : on y descend
    if (matchMedia('(max-width: 860px)').matches) setTimeout(() => this.copie()?.nativeElement.scrollIntoView());
  }

  noter(critere: Critere, valeur: number): void {
    this.notes.update((n) => ({ ...n!, [critere]: valeur }));
  }

  sauver(statut: 'BROUILLON' | 'VALIDEE'): void {
    const corps = { ...this.notes()!, commentaireGeneral: this.commentaire, statut };
    const correction = this.correction();
    const message =
      statut === 'BROUILLON'
        ? 'Brouillon gardé.'
        : epreuveDe(this.ouvert()!.nomFichier)
          ? "Correction validée. La note finale part à l'apprenant quand toutes les réponses de l'épreuve sont corrigées."
          : "Correction validée. L'apprenant peut la lire.";
    this.executer(
      correction
        ? this.api.modifierCorrection(correction.id, corps)
        : this.api.corriger({ ...corps, enregistrementId: this.ouvert()!.id }),
      message,
    );
  }

  supprimer(c: Correction): void {
    if (confirm('Supprimer cette correction ? L’enregistrement reviendra dans la file.')) {
      this.executer(this.api.supprimerCorrection(c.id), 'Correction supprimée.');
    }
  }

  private executer(appel: Observable<unknown>, message: string): void {
    this.erreur.set('');
    appel.subscribe({
      next: () => {
        this.message.set(message);
        this.ouvert.set(null);
        this.charger(); // ouvre la copie suivante
        scrollTo(0, 0);
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        scrollTo(0, 0);
      },
    });
  }
}
