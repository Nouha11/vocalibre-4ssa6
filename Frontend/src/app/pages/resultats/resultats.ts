import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { Attestation, CERTIFICATIONS, Langue, NIVEAUX, Niveau, Objectif, Session } from '../../core/modeles';

const STATUTS: Record<string, string> = {
  CREEE: 'Créée',
  EN_PREPARATION: 'En préparation',
  EN_PASSAGE: 'En passage',
  EN_ANALYSE: 'En analyse',
  NOTEE: 'En attente du formateur',
  VALIDEE: 'Validée',
  EN_COURS: 'En cours',
  ATTEINT: 'Atteint',
  ABANDONNE: 'Abandonné',
  EMISE: 'Valide',
  REVOQUEE: 'Révoquée',
};

@Component({ selector: 'app-resultats', imports: [DatePipe, DecimalPipe, FormsModule], templateUrl: './resultats.html' })
export class Resultats {
  private api = inject(Api);
  private moi = inject(Auth).id;

  sessions = signal<Session[]>([]);
  niveaux = signal<Niveau[]>([]);
  attestations = signal<Attestation[]>([]);
  objectifs = signal<Objectif[]>([]);
  erreur = signal('');
  message = signal('');

  choixNiveaux = NIVEAUX;
  certifications = [...CERTIFICATIONS.FR, ...CERTIFICATIONS.EN];
  objectif = { certification: 'DELF', niveauCible: 'B1', dateExamen: '' };

  constructor() {
    this.charger();
  }

  statut = (s: string) => STATUTS[s] ?? s;

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.sessions(this.moi).subscribe({ next: (s) => this.sessions.set(s.reverse()), error: erreur });
    this.api.niveaux(this.moi).subscribe({ next: (n) => this.niveaux.set(n), error: erreur });
    this.api.attestations(this.moi).subscribe({ next: (a) => this.attestations.set(a), error: erreur });
    this.api.objectifs(this.moi).subscribe({ next: (o) => this.objectifs.set(o), error: erreur });
  }

  demanderAttestation(langue: Langue): void {
    this.executer(this.api.demanderAttestation(this.moi, langue), 'Attestation émise.');
  }

  // Le PDF est protege : on le demande avec le jeton, puis le navigateur l'enregistre
  telecharger(a: Attestation): void {
    this.erreur.set('');
    this.api.attestationPdf(a.id).subscribe({
      next: (pdf) => {
        const lien = document.createElement('a');
        lien.href = URL.createObjectURL(pdf);
        lien.download = `${a.numero}.pdf`;
        lien.click();
        URL.revokeObjectURL(lien.href);
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  ajouterObjectif(): void {
    const langue = CERTIFICATIONS.FR.includes(this.objectif.certification) ? 'FR' : 'EN';
    this.executer(this.api.creerObjectif({ ...this.objectif, apprenantId: this.moi, langue }), 'Objectif ajouté.');
  }

  supprimerObjectif(o: Objectif): void {
    if (confirm(`Supprimer l'objectif ${o.certification} ${o.niveauCible} ?`)) {
      this.executer(this.api.supprimerObjectif(o.id), 'Objectif supprimé.');
    }
  }

  private executer(appel: Observable<unknown>, message: string): void {
    this.erreur.set('');
    this.message.set('');
    appel.subscribe({
      next: () => {
        this.message.set(message);
        this.charger();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
