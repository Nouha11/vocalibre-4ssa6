import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { LANGUES, NOMS_NIVEAUX, statut } from '../../core/libelles';
import { Attestation, Correction, Enregistrement, Evenement, Regle, Session } from '../../core/modeles';

type Service = { nom: string; role: string; chemin: string; etat: 'test' | 'ok' | 'panne'; delai: number };

const SERVICES = [
  { nom: 'feedback-service', role: 'Corrections du formateur', chemin: 'corrections?enregistrementId=0' },
  { nom: 'content-service', role: 'Sujets, parcours, recommandations', chemin: 'parcours' },
  { nom: 'recording-service', role: 'Enregistrements et consentements', chemin: 'outbox/pending' },
  { nom: 'exam-service', role: 'Épreuves blanches', chemin: 'sessions?apprenantId=0' },
  { nom: 'certification-service', role: 'Niveaux et attestations', chemin: 'regles' },
  { nom: 'objectif-service', role: 'Objectifs des apprenants', chemin: 'objectifs' },
  { nom: 'analysis-service', role: 'Analyse de la parole', chemin: 'analyses/apprenants/0/erreurs' },
];

@Component({
  selector: 'app-administration',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './administration.html',
  styleUrl: './administration.css',
})
export class Administration {
  private api = inject(Api);

  services = signal<Service[]>([]);
  regles = signal<Regle[]>([]);
  evenements = signal<Evenement[]>([]);
  sessions = signal<Session[]>([]);
  enregistrements = signal<Enregistrement[]>([]);
  corrections = signal<Correction[]>([]);
  erreur = signal('');
  message = signal('');

  langues = LANGUES;
  noms = NOMS_NIVEAUX;
  statut = statut;

  // Indicateurs
  enPanne = computed(() => this.services().filter((s) => s.etat === 'panne').length);
  apprenants = computed(() => [...new Set(this.sessions().map((s) => s.apprenantId))].sort());
  validees = computed(() => this.sessions().filter((s) => s.statut === 'VALIDEE'));
  noteMoyenne = computed(() => {
    const notes = this.validees().map((s) => s.noteExamen?.noteAjusteeFormateur ?? 0);
    return notes.length ? notes.reduce((a, b) => a + b, 0) / notes.length : null;
  });
  enAttente = computed(() => {
    const faits = new Set(this.corrections().map((c) => c.enregistrementId));
    return this.enregistrements().filter((e) => e.statut === 'ANALYZED' && !faits.has(e.id)).length;
  });

  // Attestations d'un apprenant
  apprenant = '';
  cherche = signal('');
  attestations = signal<Attestation[]>([]);

  constructor() {
    this.charger();
  }

  charger(): void {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.erreur.set('');
    this.testerServices();
    this.api.regles().subscribe({ next: (r) => this.regles.set(r), error: erreur });
    this.api.evenements().subscribe({ next: (e) => this.evenements.set(e.sort((a, b) => b.id - a.id).slice(0, 8)), error: erreur });
    this.api.toutesLesSessions().subscribe({ next: (s) => this.sessions.set(s), error: erreur });
    this.api.enregistrements().subscribe({ next: (e) => this.enregistrements.set(e), error: erreur });
    this.api.corrections().subscribe({ next: (c) => this.corrections.set(c), error: erreur });
  }

  // Appelle chaque service a travers la Gateway et mesure sa reponse
  testerServices(): void {
    this.services.set(SERVICES.map((s) => ({ ...s, etat: 'test', delai: 0 })));
    SERVICES.forEach((service, i) => {
      const debut = performance.now();
      const noter = (etat: 'ok' | 'panne') =>
        this.services.update((liste) =>
          liste.map((s, j) => (i === j ? { ...s, etat, delai: Math.round(performance.now() - debut) } : s)),
        );
      this.api.tester(service.chemin).subscribe({ next: () => noter('ok'), error: () => noter('panne') });
    });
  }

  enregistrer(regle: Regle): void {
    this.executer(this.api.modifierRegle(regle), `Règle ${regle.niveau} enregistrée.`);
  }

  chercher(): void {
    this.erreur.set('');
    this.api.attestations(this.apprenant.trim()).subscribe({
      next: (a) => {
        this.attestations.set(a);
        this.cherche.set(this.apprenant.trim());
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  revoquer(a: Attestation): void {
    if (confirm(`Révoquer l'attestation ${a.numero} ? Son QR code ne sera plus valable.`)) {
      this.executer(this.api.revoquer(a.id), `Attestation ${a.numero} révoquée.`, () => this.chercher());
    }
  }

  private executer(appel: Observable<unknown>, message: string, suite = () => {}): void {
    this.erreur.set('');
    this.message.set('');
    appel.subscribe({
      next: () => {
        this.message.set(message);
        suite();
      },
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }
}
