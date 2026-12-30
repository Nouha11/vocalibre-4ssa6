import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Api, messageErreur } from '../../core/api';
import { InsecablePipe, LANGUES, NOMS_NIVEAUX, epreuveDe, statut } from '../../core/libelles';
import { Attestation, Enregistrement, Langue, Niveau, Session, Sujet } from '../../core/modeles';

@Component({
  selector: 'app-resultats',
  imports: [DatePipe, DecimalPipe, RouterLink, InsecablePipe],
  templateUrl: './resultats.html',
  styleUrl: './resultats.css',
})
export class Resultats {
  private api = inject(Api);

  sessions = signal<Session[]>([]);
  niveaux = signal<Niveau[]>([]);
  attestations = signal<Attestation[]>([]);
  enregistrements = signal<Enregistrement[]>([]);
  sujets = signal<Sujet[]>([]);
  erreur = signal('');
  message = signal('');

  langues = LANGUES;
  noms = NOMS_NIVEAUX;
  statut = statut;

  // Une carte par niveau obtenu, avec son attestation si elle existe
  obtenus = computed(() =>
    this.niveaux().map((n) => ({
      ...n,
      attestation: this.attestations().find(
        (a) => a.langue === n.langue && a.niveauAtteint === n.niveau && a.statut === 'EMISE',
      ),
    })),
  );

  // Les enregistrements des epreuves (retrouves par leur nom) et les entrainements libres
  epreuves = computed(() =>
    this.sessions().map((s) => ({
      ...s,
      reponses: this.enregistrements()
        .map((e) => ({ id: e.id, epreuve: epreuveDe(e.nomFichier) }))
        .filter((r) => r.epreuve?.session === s.id)
        .sort((a, b) => a.epreuve!.question - b.epreuve!.question),
    })),
  );
  entrainements = computed(() => this.enregistrements().filter((e) => !epreuveDe(e.nomFichier)));

  constructor() {
    this.charger();
    this.api.sujets().subscribe({ next: (s) => this.sujets.set(s), error: () => {} });
  }

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.mesSessions().subscribe({ next: (s) => this.sessions.set(s.sort((a, b) => b.id - a.id)), error: erreur });
    this.api.mesNiveaux().subscribe({ next: (n) => this.niveaux.set(n), error: erreur });
    this.api.attestations().subscribe({ next: (a) => this.attestations.set(a), error: erreur });
    this.api.mesEnregistrements().subscribe({
      next: (e) => this.enregistrements.set(e.sort((a, b) => b.id - a.id)),
      error: erreur,
    });
  }

  intitule = (sujetId: number) => this.sujets().find((s) => s.id === sujetId)?.intitule ?? `Sujet ${sujetId}`;

  demander(langue: Langue): void {
    this.erreur.set('');
    this.api.demanderAttestation(langue).subscribe({
      next: () => {
        this.message.set('Votre attestation est prête.');
        this.charger();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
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

  async copier(code: string): Promise<void> {
    await navigator.clipboard.writeText(code);
    this.message.set('Code de vérification copié. Vous pouvez le transmettre à une école ou un employeur.');
  }
}
