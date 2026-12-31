import { Component, ElementRef, OnDestroy, computed, inject, signal, viewChild } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable, catchError, of } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, LANGUES, MinutesPipe, epreuveDe, surVingt } from '../../core/libelles';
import { CRITERES, Correction, Critere, Enregistrement, Notes, Rapport, Sujet } from '../../core/modeles';

const arrondir = (note: number) => Math.round(note * 2) / 2; // au demi-point

// Le bureau du formateur : la file d'attente a gauche, la copie a corriger a droite.
@Component({
  selector: 'app-corrections',
  imports: [FormsModule, DatePipe, DecimalPipe, MinutesPipe, InsecablePipe],
  templateUrl: './corrections.html',
  styleUrl: './corrections.css',
})
export class Corrections implements OnDestroy {
  private api = inject(Api);
  private auth = inject(Auth);
  criteres = CRITERES;

  enregistrements = signal<Enregistrement[]>([]);
  corrections = signal<Correction[]>([]);
  sujets = signal<Sujet[]>([]);
  erreur = signal('');
  message = signal('');

  // Un formateur ne voit que sa langue ; l'admin supervise les deux
  admin = this.auth.aRole('ADMIN');
  langue = this.auth.langue;
  nomLangue = this.langue ? LANGUES[this.langue] : '';
  private deMaLangue = (e: Enregistrement | undefined) => {
    const langue = e?.langue ?? this.sujet(e?.sujetId ?? 0)?.langue;
    return this.admin || (!!this.langue && langue === this.langue);
  };

  // Analyses et pas encore corriges ; les epreuves blanches d'abord, car une note en depend
  aCorriger = computed(() => {
    const faits = new Set(this.corrections().map((c) => c.enregistrementId));
    return this.enregistrements()
      .filter((e) => e.statut === 'ANALYZED' && !faits.has(e.id) && this.deMaLangue(e))
      .sort((a, b) => Number(!!epreuveDe(b.nomFichier)) - Number(!!epreuveDe(a.nomFichier)) || a.id - b.id);
  });
  faites = computed(() =>
    this.corrections()
      .filter((c) => this.deMaLangue(this.enregistrement(c.enregistrementId)))
      .sort((a, b) => b.id - a.id),
  );

  // La copie ouverte
  copie = viewChild<ElementRef<HTMLElement>>('copie');
  ouvert = signal<Enregistrement | null>(null);
  correction = signal<Correction | null>(null); // null : nouvelle correction
  rapport = signal<Rapport | null>(null);
  notes = signal<Notes | null>(null);
  audio = signal(''); // adresse locale du son telecharge
  sansAudio = signal('');
  // Sans fichier audio (ex. test Postman), analysis-service invente la transcription et le dit ici
  simule = computed(() => this.rapport()?.transcription.modeleSTT === 'simulation');
  commentaire = '';
  suggestions = computed(() => (this.rapport() ? surVingt(this.rapport()!.scores) : null));
  // La meme moyenne que feedback-service
  globale = computed(() => {
    const n = this.notes();
    return n ? CRITERES.reduce((somme, c) => somme + n[c.cle], 0) / CRITERES.length : 0;
  });

  constructor() {
    if (!this.admin && !this.langue) {
      this.erreur.set("Aucune langue n'est attribuée à votre compte. Demandez à l'administrateur de l'ajouter dans Keycloak.");
      return;
    }
    // Les sujets d'abord : ils donnent la langue des anciens enregistrements
    this.api.sujets().pipe(catchError(() => of([]))).subscribe((s) => {
      this.sujets.set(s);
      this.charger();
    });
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
    this.ecouter(e.id);
    this.api.rapport(e.id).subscribe({
      next: (r) => {
        if (this.ouvert()?.id !== e.id) return; // une autre copie a ete ouverte entre-temps
        this.rapport.set(r);
        const depart = correction ?? surVingt(r.scores);
        const notes = {} as Notes;
        for (const c of CRITERES) notes[c.cle] = correction ? depart[c.cle] : arrondir(depart[c.cle]);
        this.notes.set(notes);
      },
      error: (err) => this.erreur.set(messageErreur(err)),
    });
  }

  // La voix de l'apprenant : le formateur l'entend avant de noter
  private ecouter(id: number): void {
    this.libererAudio();
    this.sansAudio.set('');
    this.api.audio(id).subscribe({
      next: (son) => {
        if (this.ouvert()?.id === id) this.audio.set(URL.createObjectURL(son));
      },
      error: (e) => {
        if (this.ouvert()?.id !== id) return;
        this.sansAudio.set(e.status === 404 ? "Aucun fichier audio pour cet enregistrement." : "L'audio n'a pas pu être chargé. Rouvrez la copie pour réessayer.");
      },
    });
  }

  private libererAudio(): void {
    if (this.audio()) URL.revokeObjectURL(this.audio());
    this.audio.set('');
  }

  ngOnDestroy(): void {
    this.libererAudio();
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
