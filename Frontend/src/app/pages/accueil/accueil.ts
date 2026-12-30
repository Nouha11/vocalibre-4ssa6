import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Criteres } from '../../composants/criteres';
import { RouteNiveaux } from '../../composants/route-niveaux';
import { Api, messageErreur } from '../../core/api';
import { Auth } from '../../core/auth';
import { InsecablePipe, LANGUES, MinutesPipe, NIVEAUX, moyenne, nomCritere } from '../../core/libelles';
import { Niveau, Objectif, Parcours, Rapport, Recommandation, Session, Sujet } from '../../core/modeles';

@Component({
  selector: 'app-accueil',
  imports: [RouterLink, DatePipe, DecimalPipe, MinutesPipe, Criteres, RouteNiveaux, InsecablePipe],
  templateUrl: './accueil.html',
  styleUrl: './accueil.css',
})
export class Accueil {
  private api = inject(Api);
  auth = inject(Auth);

  objectifs = signal<Objectif[] | null>(null);
  niveaux = signal<Niveau[]>([]);
  sessions = signal<Session[]>([]);
  rapports = signal<Rapport[]>([]);
  recommandations = signal<Recommandation[]>([]);
  parcours = signal<Parcours[]>([]);
  sujets = signal<Sujet[]>([]);
  erreur = signal('');

  langues = LANGUES;
  nomCritere = nomCritere;

  // L'objectif en cours dont l'examen est le plus proche
  objectif = computed<Objectif | undefined>(() =>
    (this.objectifs() ?? [])
      .filter((o) => o.statut === 'EN_COURS')
      .sort((a, b) => a.dateExamen.localeCompare(b.dateExamen))[0],
  );
  jours = computed(() => {
    const date = this.objectif()?.dateExamen;
    return date ? Math.ceil((new Date(date).getTime() - Date.now()) / 86_400_000) : 0;
  });

  // Niveau deja obtenu dans la langue de l'objectif (sinon, le meilleur niveau)
  niveau = computed(() => {
    const langue = this.objectif()?.langue;
    return this.niveaux()
      .filter((n) => !langue || n.langue === langue)
      .map((n) => n.niveau)
      .sort((a, b) => NIVEAUX.indexOf(b) - NIVEAUX.indexOf(a))[0] ?? null;
  });

  // Epreuves reussies pour cet objectif : bon niveau, bonne langue, note finale suffisante
  reussies = computed(() => {
    const o = this.objectif();
    if (!o) return [];
    return this.sessions().filter(
      (s) =>
        s.statut === 'VALIDEE' && s.langue === o.langue && s.niveauVise === o.niveauCible &&
        (s.noteExamen?.noteAjusteeFormateur ?? 0) >= o.noteMinimaleRequise,
    );
  });
  cases = computed(() =>
    Array.from({ length: this.objectif()?.nbSessionsMinRequis ?? 0 }, (_, i) => this.reussies()[i] ?? null),
  );

  profil = computed(() => (this.rapports().length ? moyenne(this.rapports()) : null));
  derniers = computed(() => this.rapports().slice(0, 4));
  monParcours = computed(() => this.parcours().find((p) => p.id === this.objectif()?.parcoursId));
  travailles = computed(() => new Set(this.rapports().map((r) => r.sujetId)));

  constructor() {
    const erreur = (e: unknown) => this.erreur.set(messageErreur(e));
    this.api.mesObjectifs().subscribe({
      next: (o) => this.objectifs.set(o),
      error: (e) => {
        this.objectifs.set([]);
        erreur(e);
      },
    });
    this.api.mesNiveaux().subscribe({ next: (n) => this.niveaux.set(n), error: erreur });
    this.api.mesSessions().subscribe({ next: (s) => this.sessions.set(s), error: erreur });
    this.api.mesRapports().subscribe({
      next: (r) => this.rapports.set(r.sort((a, b) => b.dateAnalyse.localeCompare(a.dateAnalyse))),
      error: erreur,
    });
    this.api.parcours().subscribe({ next: (p) => this.parcours.set(p), error: erreur });
    this.api.sujets().subscribe({ next: (s) => this.sujets.set(s), error: erreur });
    // Les recommandations sont un plus : si elles echouent, la page reste utilisable
    this.api.recommandations().subscribe({ next: (r) => this.recommandations.set(r.slice(0, 3)), error: () => {} });
  }

  intitule = (sujetId: number) => this.sujets().find((s) => s.id === sujetId)?.intitule ?? `Sujet ${sujetId}`;
}
