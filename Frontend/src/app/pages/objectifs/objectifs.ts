import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, messageErreur } from '../../core/api';
import { CERTIFICATIONS, LANGUES, NOMS_NIVEAUX, statut } from '../../core/libelles';
import { Objectif, Parcours, Regle } from '../../core/modeles';

@Component({
  selector: 'app-objectifs',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './objectifs.html',
  styleUrl: './objectifs.css',
})
export class Objectifs {
  private api = inject(Api);

  objectifs = signal<Objectif[]>([]);
  regles = signal<Regle[]>([]);
  parcours = signal<Parcours[] | null>(null);
  erreur = signal('');
  message = signal('');

  certifications = CERTIFICATIONS;
  langues = LANGUES;
  noms = NOMS_NIVEAUX;
  statut = statut;
  demain = new Date(Date.now() + 86_400_000).toISOString().slice(0, 10);

  certification = signal('DELF');
  niveau = signal('B2');
  dateExamen = signal('');
  choisie = computed(() => CERTIFICATIONS.find((c) => c.nom === this.certification())!);
  regle = computed(() => this.regles().find((r) => r.niveau === this.niveau()));
  // objectif-service demande un parcours a content-service : on ne propose que les niveaux qui en ont un
  possibles = computed(() => {
    const { langue, niveaux } = this.choisie();
    const parcours = this.parcours();
    return parcours ? niveaux.filter((n) => parcours.some((p) => p.langue === langue && p.niveau === n)) : niveaux;
  });

  constructor() {
    this.charger();
    this.api.regles().subscribe({ next: (r) => this.regles.set(r), error: () => {} });
    this.api.parcours().subscribe({
      next: (p) => {
        this.parcours.set(p);
        this.choisirCertification(this.certification());
      },
      error: () => {},
    });
  }

  charger(): void {
    this.api.mesObjectifs().subscribe({
      next: (o) => this.objectifs.set(o),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  choisirCertification(nom: string): void {
    this.certification.set(nom);
    if (!this.possibles().includes(this.niveau())) this.niveau.set(this.possibles()[0] ?? '');
  }

  ajouter(): void {
    const corps = {
      certification: this.certification(),
      langue: this.choisie().langue,
      niveauCible: this.niveau(),
      dateExamen: this.dateExamen(),
    };
    this.executer(this.api.creerObjectif(corps), 'Objectif enregistré. Bon courage !');
  }

  abandonner(o: Objectif): void {
    this.executer(this.api.modifierObjectif(o.id, { statut: 'ABANDONNE' }), 'Objectif abandonné.');
  }

  supprimer(o: Objectif): void {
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
