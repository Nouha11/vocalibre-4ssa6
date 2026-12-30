import { Component, OnDestroy, computed, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth } from '../core/auth';
import { ChronoPipe, MinutesPipe } from '../core/libelles';
import { Micro } from '../core/micro';
import { Onde } from './onde';

// Le studio : donner son accord, parler, se reecouter, envoyer.
// Il sert a l'entrainement et a l'epreuve blanche.
@Component({
  selector: 'app-studio',
  imports: [FormsModule, Onde, ChronoPipe, MinutesPipe],
  templateUrl: './studio.html',
  styleUrl: './studio.css',
})
export class Studio implements OnDestroy {
  // L'accord est retenu pour cet utilisateur, sur cet ordinateur
  private cleAccord = `vocalibre-accord-${inject(Auth).id}`;

  duree = input.required<number>(); // temps de parole maximum, en secondes
  occupe = input(false);
  bouton = input('Envoyer ma réponse');
  envoyer = output<number>(); // duree de l'enregistrement

  etat = signal<'pret' | 'parle' | 'relecture'>('pret');
  secondes = signal(0);
  audio = signal('');
  erreur = signal('');
  silence = signal(false);
  accord = signal(localStorage.getItem(this.cleAccord) === 'oui');
  reste = computed(() => this.duree() - this.secondes());

  micro = new Micro();
  private minuterie: ReturnType<typeof setInterval> | undefined;

  accepter(oui: boolean): void {
    this.accord.set(oui);
    localStorage.setItem(this.cleAccord, oui ? 'oui' : 'non');
  }

  async parler(): Promise<void> {
    this.erreur.set('');
    try {
      await this.micro.ouvrir();
    } catch {
      this.erreur.set("Le micro n'est pas accessible. Autorisez-le dans le navigateur, ou choisissez un fichier audio.");
      return;
    }
    this.micro.enregistrer();
    this.secondes.set(0);
    this.etat.set('parle');

    let dernierSon = 0;
    this.minuterie = setInterval(() => {
      this.secondes.update((s) => s + 1);
      if (this.micro.niveau() > 0.03) dernierSon = this.secondes();
      this.silence.set(this.secondes() - dernierSon >= 4);
      if (this.reste() <= 0) this.arreter(); // temps ecoule, comme a l'examen
    }, 1000);
  }

  async arreter(): Promise<void> {
    clearInterval(this.minuterie);
    this.silence.set(false);
    this.preparerRelecture(await this.micro.arreter());
  }

  choisirFichier(evenement: Event): void {
    const fichier = (evenement.target as HTMLInputElement).files?.[0];
    if (!fichier) return;
    this.erreur.set('');
    this.preparerRelecture(fichier);
    const lecteur = new Audio(this.audio());
    lecteur.onloadedmetadata = () => {
      if (Number.isFinite(lecteur.duration)) this.secondes.set(Math.round(lecteur.duration));
    };
  }

  recommencer(): void {
    URL.revokeObjectURL(this.audio());
    this.audio.set('');
    this.secondes.set(0);
    this.etat.set('pret');
  }

  private preparerRelecture(son: Blob): void {
    this.audio.set(URL.createObjectURL(son));
    this.etat.set('relecture');
  }

  ngOnDestroy(): void {
    clearInterval(this.minuterie);
    this.micro.fermer();
    URL.revokeObjectURL(this.audio());
  }
}
