import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api, messageErreur } from '../../core/api';
import { Evenement, Regle } from '../../core/modeles';

@Component({ selector: 'app-administration', imports: [FormsModule, DatePipe], templateUrl: './administration.html' })
export class Administration {
  private api = inject(Api);

  regles = signal<Regle[]>([]);
  evenements = signal<Evenement[]>([]);
  erreur = signal('');
  message = signal('');

  constructor() {
    this.charger();
  }

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.regles().subscribe({ next: (r) => this.regles.set(r), error: erreur });
    this.api.evenements().subscribe({ next: (e) => this.evenements.set(e.reverse().slice(0, 15)), error: erreur });
  }

  enregistrer(regle: Regle): void {
    this.erreur.set('');
    this.api.modifierRegle(regle).subscribe({
      next: () => this.message.set(`Règle ${regle.niveau} enregistrée.`),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
