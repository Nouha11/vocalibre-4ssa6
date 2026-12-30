import { Component, OnDestroy, inject, signal } from '@angular/core';
import { tracer } from '../../composants/courbe';
import { Onde } from '../../composants/onde';
import { Auth } from '../../core/auth';
import { Micro } from '../../core/micro';
import { Verifier } from '../verifier/verifier';

// Page publique : ce que fait Vocalibre, et un essai du micro sans compte.
@Component({
  selector: 'app-vitrine',
  imports: [Onde, Verifier],
  templateUrl: './vitrine.html',
  styleUrl: './vitrine.css',
})
export class Vitrine implements OnDestroy {
  auth = inject(Auth);
  micro = new Micro();
  essai = signal<'non' | 'oui' | 'refuse'>('non');

  // Le parcours : une voix hesitante qui se pose peu a peu
  ligne = tracer(
    Array.from({ length: 66 }, (_, i) => [3 + i * 15, 45 + Math.sin(i * 1.9) * Math.cos(i * 0.7) * 42 * (1 - i / 65) ** 1.4]),
  );

  // Rien n'est enregistre ici : on lit seulement le volume pour dessiner la ligne
  async essayer(): Promise<void> {
    if (this.essai() === 'oui') {
      this.micro.fermer();
      this.essai.set('non');
      return;
    }
    try {
      await this.micro.ouvrir();
      this.essai.set('oui');
    } catch {
      this.essai.set('refuse');
    }
  }

  ngOnDestroy(): void {
    this.micro.fermer();
  }
}
