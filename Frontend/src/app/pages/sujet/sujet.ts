import { Component, computed, effect, inject, input, numberAttribute, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Prise, Studio } from '../../composants/studio';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, LANGUES, MinutesPipe, TACHES, nomCritere } from '../../core/libelles';
import { Sujet } from '../../core/modeles';

// Un sujet d'oral : l'apprenant peut s'enregistrer dessus, hors examen.
@Component({
  selector: 'app-sujet',
  imports: [RouterLink, Studio, MinutesPipe, InsecablePipe],
  templateUrl: './sujet.html',
  styleUrl: './sujet.css',
})
export class SujetPage {
  private api = inject(Api);
  private router = inject(Router);
  auth = inject(Auth);

  id = input.required({ transform: numberAttribute });
  sujet = signal<Sujet | null>(null);
  envoi = signal(false);
  erreur = signal('');

  langues = LANGUES;
  taches = TACHES;
  competences = computed(() => (this.sujet()?.competencesCiblees ?? []).map(nomCritere).join(', '));

  constructor() {
    effect(() =>
      this.api.sujet(this.id()).subscribe({
        next: (s) => this.sujet.set(s),
        error: (e) => this.erreur.set(messageErreur(e)),
      }),
    );
  }

  envoyer(prise: Prise): void {
    this.erreur.set('');
    this.envoi.set(true);
    this.api.deposer(this.id(), `entrainement-sujet-${this.id()}.wav`, prise).subscribe({
      next: (e) => this.router.navigate(['/enregistrements', e.id]),
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }

  supprimer(): void {
    if (!confirm('Supprimer ce sujet du catalogue ?')) return;
    this.api.supprimerSujet(this.id()).subscribe({
      next: () => this.router.navigate(['/sujets']),
      error: (e) =>
        this.erreur.set(
          e.status === 409 ? "Ce sujet fait partie d'un parcours. Supprimez d'abord le parcours." : messageErreur(e),
        ),
    });
  }
}
