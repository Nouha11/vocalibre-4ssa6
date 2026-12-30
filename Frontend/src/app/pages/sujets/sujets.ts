import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { NIVEAUX, Recommandation, Sujet } from '../../core/modeles';

@Component({ selector: 'app-sujets', imports: [FormsModule], templateUrl: './sujets.html' })
export class Sujets {
  private api = inject(Api);
  auth = inject(Auth);

  niveaux = NIVEAUX;
  langue = signal('');
  niveau = signal('');
  sujets = signal<Sujet[]>([]);
  recommandations = signal<Recommandation[]>([]);
  erreur = signal('');

  visibles = computed(() =>
    this.sujets().filter(
      (s) => (!this.langue() || s.langue === this.langue()) && (!this.niveau() || s.niveau === this.niveau()),
    ),
  );

  constructor() {
    this.api.sujets().subscribe({
      next: (s) => this.sujets.set(s),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    if (this.auth.aRole('APPRENANT')) {
      // les recommandations sont un plus : si elles echouent, la page reste utilisable
      this.api.recommandations(this.auth.utilisateurId).subscribe({
        next: (r) => this.recommandations.set(r.slice(0, 3)),
        error: () => this.recommandations.set([]),
      });
    }
  }
}
