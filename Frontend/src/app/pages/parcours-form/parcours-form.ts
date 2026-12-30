import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, NIVEAUX } from '../../core/libelles';
import { Langue, Sujet } from '../../core/modeles';

// Un parcours : des sujets choisis par le formateur pour un niveau
@Component({
  selector: 'app-parcours-form',
  imports: [FormsModule, RouterLink, InsecablePipe],
  templateUrl: './parcours-form.html',
  styleUrl: './parcours-form.css',
})
export class ParcoursForm {
  private api = inject(Api);
  private router = inject(Router);
  private auteurId = inject(Auth).id;

  niveaux = NIVEAUX;
  titre = '';
  description = '';
  niveau = 'B1';
  langue = signal<Langue>('FR');
  sujets = signal<Sujet[]>([]);
  choisis = signal<number[]>([]); // id des sujets coches
  erreur = signal('');

  visibles = computed(() => this.sujets().filter((s) => s.langue === this.langue()));

  constructor() {
    this.api.sujets().subscribe({
      next: (s) => this.sujets.set(s),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  changerLangue(langue: Langue): void {
    this.langue.set(langue);
    this.choisis.set([]);
  }

  basculer(id: number): void {
    this.choisis.update((liste) => (liste.includes(id) ? liste.filter((x) => x !== id) : [...liste, id]));
  }

  enregistrer(): void {
    this.api
      .creerParcours({
        titre: this.titre, description: this.description, langue: this.langue(), niveau: this.niveau,
        auteurId: this.auteurId, sujetIds: this.choisis(),
      })
      .subscribe({
        next: () => this.router.navigate(['/sujets']),
        error: (e) => this.erreur.set(messageErreur(e)),
      });
  }
}
