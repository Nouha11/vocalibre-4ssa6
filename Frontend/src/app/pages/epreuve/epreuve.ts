import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DecimalPipe } from '@angular/common';
import { firstValueFrom } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { CERTIFICATIONS, Langue, NIVEAUX, Session, Sujet } from '../../core/modeles';

type Etape = 'choix' | 'preparation' | 'passage' | 'analyse' | 'resultat';

@Component({
  selector: 'app-epreuve',
  imports: [FormsModule, RouterLink, DecimalPipe],
  templateUrl: './epreuve.html',
})
export class Epreuve implements OnDestroy {
  private api = inject(Api);
  private auth = inject(Auth);

  certifications = CERTIFICATIONS;
  niveaux = NIVEAUX;
  langue: Langue = 'FR';
  certification = 'DELF';
  niveau = 'B1';

  etape = signal<Etape>('choix');
  sujet = signal<Sujet | null>(null);
  session = signal<Session | null>(null);
  question = signal(0);
  enCours = signal(false);
  envoi = signal(false);
  secondes = signal(0);
  audio = signal<string | null>(null);
  erreur = signal('');

  sessionId = 0;
  questionTexte = computed(() => this.sujet()?.relances[this.question()] ?? '');
  chrono = computed(() => {
    const s = this.secondes();
    return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
  });

  private enregistreur: MediaRecorder | null = null;
  private minuterie: ReturnType<typeof setInterval> | undefined;
  private quitte = false;

  changerLangue(langue: Langue): void {
    this.langue = langue;
    this.certification = CERTIFICATIONS[langue][0];
  }

  // exam-service cree la session et demande un sujet a content-service
  async commencer(): Promise<void> {
    await this.essayer(async () => {
      const cree = await firstValueFrom(
        this.api.creerSession({
          apprenantId: this.auth.id,
          langue: this.langue,
          certification: this.certification,
          niveauVise: this.niveau,
        }),
      );
      this.sessionId = cree.sessionId;
      this.sujet.set(cree.sujet);
      this.question.set(0);
      await firstValueFrom(this.api.preparer(this.sessionId));
      this.etape.set('preparation');
    });
  }

  async passer(): Promise<void> {
    await this.essayer(async () => {
      await firstValueFrom(this.api.passer(this.sessionId));
      this.etape.set('passage');
    });
  }

  async parler(): Promise<void> {
    this.erreur.set('');
    this.oublierAudio();
    let micro: MediaStream;
    try {
      micro = await navigator.mediaDevices.getUserMedia({ audio: true });
    } catch {
      this.erreur.set('Micro indisponible : autorisez-le dans le navigateur, ou choisissez un fichier audio.');
      return;
    }
    const morceaux: Blob[] = [];
    this.enregistreur = new MediaRecorder(micro);
    this.enregistreur.ondataavailable = (e) => morceaux.push(e.data);
    this.enregistreur.onstop = () => {
      micro.getTracks().forEach((t) => t.stop());
      this.audio.set(URL.createObjectURL(new Blob(morceaux, { type: 'audio/webm' })));
    };
    this.enregistreur.start();
    this.secondes.set(0);
    this.enCours.set(true);
    this.minuterie = setInterval(() => this.secondes.update((s) => s + 1), 1000);
  }

  arreter(): void {
    clearInterval(this.minuterie);
    if (this.enregistreur?.state === 'recording') {
      this.enregistreur.stop();
    }
    this.enCours.set(false);
  }

  choisirFichier(evenement: Event): void {
    const fichier = (evenement.target as HTMLInputElement).files?.[0];
    if (!fichier) return;
    this.oublierAudio();
    const adresse = URL.createObjectURL(fichier);
    this.audio.set(adresse);
    const lecteur = new Audio(adresse);
    lecteur.onloadedmetadata = () =>
      this.secondes.set(Number.isFinite(lecteur.duration) ? Math.round(lecteur.duration) : 0);
  }

  // recording-service enregistre la reponse, puis exam-service la rattache a la question
  async envoyer(): Promise<void> {
    await this.essayer(async () => {
      const ordre = this.question() + 1;
      const nomFichier = `session-${this.sessionId}-question-${ordre}.webm`;
      const enregistrement = await firstValueFrom(
        this.api.enregistrer({
          utilisateurId: this.auth.utilisateurId,
          sujetId: this.sujet()!.id,
          nomFichier,
          cheminStockage: `/audio/${nomFichier}`,
          dureeSecondes: Math.max(1, this.secondes()),
        }),
      );
      await firstValueFrom(this.api.repondre(this.sessionId, ordre, enregistrement.id));
      this.oublierAudio();
      if (ordre < this.sujet()!.relances.length) {
        this.question.set(ordre);
      } else {
        this.etape.set('analyse');
        await this.attendreNote();
      }
    });
  }

  // L'analyse est asynchrone (RabbitMQ) : on relit la session jusqu'a l'arrivee de la note
  private async attendreNote(): Promise<void> {
    for (let i = 0; i < 40 && !this.quitte; i++) {
      const session = await firstValueFrom(this.api.session(this.sessionId));
      if (session.noteExamen) {
        this.session.set(session);
        this.etape.set('resultat');
        return;
      }
      await new Promise((ok) => setTimeout(ok, 1500));
    }
    if (!this.quitte) {
      this.erreur.set("L'analyse prend plus de temps que prévu. La note apparaîtra dans « Mes résultats ».");
    }
  }

  recommencer(): void {
    this.sujet.set(null);
    this.session.set(null);
    this.etape.set('choix');
  }

  ngOnDestroy(): void {
    this.quitte = true;
    this.arreter();
    this.oublierAudio();
  }

  private oublierAudio(): void {
    if (this.audio()) URL.revokeObjectURL(this.audio()!);
    this.audio.set(null);
    this.secondes.set(0);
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
