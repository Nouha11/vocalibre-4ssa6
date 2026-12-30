import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { NIVEAUX, NOMS_NIVEAUX, TACHES } from '../../core/libelles';
import { CRITERES, Langue } from '../../core/modeles';

// Creer un sujet (/sujets/nouveau) ou le modifier (/sujets/3/modifier)
@Component({
  selector: 'app-sujet-form',
  imports: [FormsModule, RouterLink],
  templateUrl: './sujet-form.html',
  styleUrl: './sujet-form.css',
})
export class SujetForm {
  private api = inject(Api);
  private router = inject(Router);
  private auteurId = inject(Auth).id;

  id = input<string>();
  titre = computed(() => (this.id() ? 'Modifier le sujet' : 'Créer un sujet'));
  erreur = signal('');
  envoi = signal(false);

  niveaux = NIVEAUX;
  noms = NOMS_NIVEAUX;
  taches = Object.entries(TACHES).map(([code, nom]) => ({ code, nom }));
  criteres = CRITERES;

  sujet = {
    intitule: '', theme: '', langue: 'FR' as Langue, niveau: 'B1', typeTache: 'MONOLOGUE',
    documentDeclencheur: '' as string | null, auteurId: this.auteurId,
  };
  preparation = 5; // minutes
  parole = 3;
  relances = '';
  competences: Record<string, boolean> = {};

  constructor() {
    effect(() => {
      const id = this.id();
      if (!id) return;
      this.api.sujet(Number(id)).subscribe({
        next: (s) => {
          this.sujet = { ...this.sujet, ...s };
          this.preparation = s.dureePreparationSec / 60;
          this.parole = s.dureeParoleSec / 60;
          this.relances = s.relances.join('\n');
          for (const c of s.competencesCiblees) this.competences[c] = true;
        },
        error: (e) => this.erreur.set(messageErreur(e)),
      });
    });
  }

  enregistrer(): void {
    this.erreur.set('');
    this.envoi.set(true);
    const corps = {
      ...this.sujet,
      documentDeclencheur: this.sujet.documentDeclencheur?.trim() || null,
      dureePreparationSec: Math.round(this.preparation * 60),
      dureeParoleSec: Math.round(this.parole * 60),
      relances: this.relances.split('\n').map((r) => r.trim()).filter(Boolean),
      competencesCiblees: Object.keys(this.competences).filter((c) => this.competences[c]),
    };
    const id = this.id();
    (id ? this.api.modifierSujet(Number(id), corps) : this.api.creerSujet(corps)).subscribe({
      next: (s) => this.router.navigate(['/sujets', s.id]),
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}
