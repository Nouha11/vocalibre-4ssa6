import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, LANGUES, MinutesPipe, NIVEAUX, NOMS_NIVEAUX, TACHES } from '../../core/libelles';
import { Langue, Parcours, Sujet } from '../../core/modeles';

@Component({
  selector: 'app-sujets',
  imports: [FormsModule, RouterLink, MinutesPipe, InsecablePipe],
  templateUrl: './sujets.html',
  styleUrl: './sujets.css',
})
export class Sujets {
  private api = inject(Api);
  auth = inject(Auth);

  langues = LANGUES;
  noms = NOMS_NIVEAUX;
  taches = TACHES;
  codesTaches = Object.keys(TACHES);

  langue = signal<Langue>('FR');
  tache = signal('');
  sujets = signal<Sujet[] | null>(null);
  parcours = signal<Parcours[]>([]);
  erreur = signal('');

  // Les sujets choisis, ranges par niveau
  groupes = computed(() => {
    const choisis = (this.sujets() ?? []).filter(
      (s) => s.langue === this.langue() && (!this.tache() || s.typeTache === this.tache()),
    );
    return NIVEAUX.map((niveau) => ({ niveau, sujets: choisis.filter((s) => s.niveau === niveau) })).filter(
      (g) => g.sujets.length,
    );
  });
  parcoursVisibles = computed(() => this.parcours().filter((p) => p.langue === this.langue()));

  constructor() {
    this.api.sujets().subscribe({
      next: (s) => this.sujets.set(s),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
    this.chargerParcours();
  }

  private chargerParcours(): void {
    this.api.parcours().subscribe({ next: (p) => this.parcours.set(p), error: () => {} });
  }

  supprimer(p: Parcours): void {
    if (!confirm(`Supprimer le parcours « ${p.titre} » ? Les sujets restent dans le catalogue.`)) return;
    this.api.supprimerParcours(p.id).subscribe({
      next: () => this.chargerParcours(),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
