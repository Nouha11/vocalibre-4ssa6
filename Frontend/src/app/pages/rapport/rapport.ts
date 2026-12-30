import { Component, OnDestroy, computed, effect, inject, input, numberAttribute, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Criteres } from '../../composants/criteres';
import { Onde } from '../../composants/onde';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, MinutesPipe, epreuveDe, nomCritere, surVingt } from '../../core/libelles';
import { Correction, Enregistrement, Rapport, Sujet } from '../../core/modeles';

// Le retour sur un enregistrement : analyse automatique, puis correction du formateur.
@Component({
  selector: 'app-rapport',
  imports: [RouterLink, DatePipe, DecimalPipe, MinutesPipe, Criteres, Onde, InsecablePipe],
  templateUrl: './rapport.html',
  styleUrl: './rapport.css',
})
export class RapportPage implements OnDestroy {
  private api = inject(Api);
  auth = inject(Auth);

  id = input.required({ transform: numberAttribute });
  enregistrement = signal<Enregistrement | null>(null);
  sujet = signal<Sujet | null>(null);
  rapport = signal<Rapport | null>(null);
  correction = signal<Correction | null>(null);
  erreur = signal('');
  private attente: ReturnType<typeof setTimeout> | undefined;

  epreuve = computed(() => epreuveDe(this.enregistrement()?.nomFichier ?? ''));
  notes = computed(() => (this.rapport() ? surVingt(this.rapport()!.scores) : null));
  // Le moteur d'analyse est simule pour l'instant : il ne donne pas encore de vraie transcription
  simule = computed(() => this.rapport()?.transcription.modeleSTT === 'simulation');
  erreurs = computed(() =>
    Object.entries(this.rapport()?.erreursParType ?? {})
      .map(([type, nombre]) => ({ type: nomCritere(type), nombre }))
      .sort((a, b) => b.nombre - a.nombre),
  );

  constructor() {
    effect(() => {
      const id = this.id();
      this.suivre(id, 0);
      this.api.corrections(id).subscribe({
        next: ([c]) => this.correction.set(c?.statut === 'VALIDEE' ? c : null),
        error: () => {},
      });
    });
  }

  // L'analyse est asynchrone (RabbitMQ) : on relit le statut jusqu'a ce que le rapport soit pret
  private suivre(id: number, essai: number): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.enregistrement(id).subscribe({
      next: (e) => {
        this.enregistrement.set(e);
        if (!this.sujet()) this.api.sujet(e.sujetId).subscribe({ next: (s) => this.sujet.set(s), error: () => {} });

        if (e.statut === 'ANALYZED') {
          this.api.rapport(id).subscribe({ next: (r) => this.rapport.set(r), error: erreur });
        } else if (e.statut === 'FAILED') {
          this.erreur.set("L'analyse a échoué. Recommencez cet enregistrement.");
        } else if (essai < 40) {
          this.attente = setTimeout(() => this.suivre(id, essai + 1), 1200);
        } else {
          this.erreur.set("L'analyse prend plus de temps que prévu. Revenez sur cette page dans quelques minutes.");
        }
      },
      error: erreur,
    });
  }

  ngOnDestroy(): void {
    clearTimeout(this.attente);
  }
}
