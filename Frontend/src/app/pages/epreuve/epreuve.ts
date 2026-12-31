import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom, forkJoin } from 'rxjs';
import { Criteres } from '../../composants/criteres';
import { Onde } from '../../composants/onde';
import { Prise, Studio } from '../../composants/studio';
import { Api, messageErreur } from '../../core/api';
import { InsecablePipe, CERTIFICATIONS, ChronoPipe, NOMS_NIVEAUX, moyenne } from '../../core/libelles';
import { Langue, Notes, Regle, Session, Sujet } from '../../core/modeles';

type Etape = 'choix' | 'preparation' | 'passage' | 'analyse' | 'resultat';

// L'epreuve blanche, dans les conditions de l'examen :
// choix -> preparation chronometree -> reponses -> analyse -> note estimee
@Component({
  selector: 'app-epreuve',
  imports: [FormsModule, RouterLink, DecimalPipe, ChronoPipe, Studio, Onde, Criteres, InsecablePipe],
  templateUrl: './epreuve.html',
  styleUrl: './epreuve.css',
})
export class Epreuve implements OnDestroy {
  private api = inject(Api);

  etapes = [
    { code: 'preparation', nom: 'Préparation' },
    { code: 'passage', nom: 'Réponses' },
    { code: 'analyse', nom: 'Analyse' },
    { code: 'resultat', nom: 'Note' },
  ];
  noms = NOMS_NIVEAUX;

  // Choix de l'epreuve
  langue = signal<Langue>('FR');
  certification = signal('DELF');
  niveau = signal('B1');
  regles = signal<Regle[]>([]);
  certifications = computed(() => CERTIFICATIONS.filter((c) => c.langue === this.langue()));
  niveaux = computed(() => CERTIFICATIONS.find((c) => c.nom === this.certification())!.niveaux);
  regle = computed(() => this.regles().find((r) => r.niveau === this.niveau()));

  // Deroulement
  etape = signal<Etape>('choix');
  rang = computed(() => this.etapes.findIndex((e) => e.code === this.etape()));
  sujet = signal<Sujet | null>(null);
  question = signal(0);
  reste = signal(0); // secondes de preparation
  envoi = signal(false);
  erreur = signal('');
  dureeReponse = computed(() => Math.round(this.sujet()!.dureeParoleSec / this.sujet()!.relances.length));

  // Resultat
  session = signal<Session | null>(null);
  notes = signal<Notes | null>(null);
  analysees = signal(0);
  enregistrements: number[] = [];

  private sessionId = 0;
  private minuterie: ReturnType<typeof setInterval> | undefined;
  private quitte = false;

  constructor() {
    this.api.regles().subscribe({ next: (r) => this.regles.set(r), error: () => {} });
    // On propose l'examen que l'apprenant prepare
    this.api.mesObjectifs().subscribe({
      next: (objectifs) => {
        const o = objectifs.find((x) => x.statut === 'EN_COURS');
        if (!o || this.etape() !== 'choix') return;
        this.langue.set(o.langue);
        this.choisirCertification(o.certification);
        this.niveau.set(o.niveauCible);
      },
      error: () => {},
    });
  }

  choisirLangue(langue: Langue): void {
    this.langue.set(langue);
    this.choisirCertification(this.certifications()[0].nom);
  }

  choisirCertification(nom: string): void {
    this.certification.set(nom);
    if (!this.niveaux().includes(this.niveau())) this.niveau.set(this.niveaux()[0]);
  }

  // exam-service cree la session et demande un sujet a content-service
  commencer(): Promise<void> {
    return this.essayer(async () => {
      const cree = await firstValueFrom(this.api.creerSession(this.langue(), this.certification(), this.niveau()));
      await firstValueFrom(this.api.preparer(cree.sessionId));
      this.sessionId = cree.sessionId;
      this.sujet.set(cree.sujet);
      this.question.set(0);
      this.enregistrements = [];
      this.etape.set('preparation');
      this.lancerPreparation(cree.sujet.dureePreparationSec);
    });
  }

  private lancerPreparation(duree: number): void {
    this.reste.set(duree);
    if (!duree) return;
    this.minuterie = setInterval(() => {
      this.reste.update((s) => s - 1);
      if (this.reste() <= 0) this.passer(); // temps ecoule : l'epreuve commence
    }, 1000);
  }

  passer(): Promise<void> {
    clearInterval(this.minuterie);
    return this.essayer(async () => {
      await firstValueFrom(this.api.passer(this.sessionId));
      this.etape.set('passage');
    });
  }

  // recording-service enregistre la reponse, puis exam-service la rattache a la question
  repondre(prise: Prise): Promise<void> {
    return this.essayer(async () => {
      const ordre = this.question() + 1;
      const nom = `session-${this.sessionId}-question-${ordre}.wav`;
      const enregistrement = await firstValueFrom(this.api.deposer(this.sujet()!.id, nom, prise));
      await firstValueFrom(this.api.repondre(this.sessionId, ordre, enregistrement.id));
      this.enregistrements.push(enregistrement.id);
      if (ordre < this.sujet()!.relances.length) {
        this.question.set(ordre);
      } else {
        this.etape.set('analyse');
        await this.attendreNote();
      }
    });
  }

  // L'analyse est asynchrone (RabbitMQ) : on relit les enregistrements et la session jusqu'a la note
  private async attendreNote(): Promise<void> {
    for (let i = 0; i < 40 && !this.quitte; i++) {
      const [session, ...reponses] = await Promise.all([
        firstValueFrom(this.api.session(this.sessionId)),
        ...this.enregistrements.map((id) => firstValueFrom(this.api.enregistrement(id))),
      ]);
      this.analysees.set(reponses.filter((r) => r.statut === 'ANALYZED').length);
      if (session.noteExamen) {
        const rapports = await firstValueFrom(forkJoin(this.enregistrements.map((id) => this.api.rapport(id))));
        this.notes.set(moyenne(rapports));
        this.session.set(session);
        this.etape.set('resultat');
        return;
      }
      await new Promise((ok) => setTimeout(ok, 1200));
    }
    if (!this.quitte) {
      this.erreur.set("L'analyse prend plus de temps que prévu. La note apparaîtra dans vos résultats.");
    }
  }

  recommencer(): void {
    this.session.set(null);
    this.notes.set(null);
    this.analysees.set(0);
    this.etape.set('choix');
  }

  ngOnDestroy(): void {
    this.quitte = true;
    clearInterval(this.minuterie);
  }

  private async essayer(action: () => Promise<void>): Promise<void> {
    this.erreur.set('');
    this.envoi.set(true);
    try {
      await action();
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.envoi.set(false);
    }
  }
}
