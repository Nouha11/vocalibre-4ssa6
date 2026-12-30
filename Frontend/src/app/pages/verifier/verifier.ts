import { Component, inject, input, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Api, messageErreur } from '../../core/api';

type Resultat = { ton: 'bon' | 'mauvais'; titre: string; detail: string };

// Controle public d'une attestation, sans compte : le meme service que le QR code du PDF.
@Component({
  selector: 'app-verifier',
  imports: [FormsModule],
  templateUrl: './verifier.html',
  styleUrl: './verifier.css',
})
export class Verifier {
  private api = inject(Api);
  integre = input(false); // true quand le formulaire est place dans la page publique

  code = '';
  resultat = signal<Resultat | null>(null);

  verifier(): void {
    this.resultat.set(null);
    this.api.controler(this.code.trim().toUpperCase()).subscribe({
      next: (page) => this.resultat.set({ ton: 'bon', titre: 'Attestation valide', detail: this.lire(page) }),
      error: (e: HttpErrorResponse) => {
        if (e.status === 404) {
          this.resultat.set({ ton: 'mauvais', titre: 'Attestation introuvable', detail: 'Demandez au titulaire de vous renvoyer le code.' });
        } else if (e.status === 410) {
          this.resultat.set({ ton: 'mauvais', titre: 'Attestation révoquée', detail: 'Ce document n’est plus valable.' });
        } else {
          this.resultat.set({ ton: 'mauvais', titre: 'Vérification impossible', detail: messageErreur(e) });
        }
      },
    });
  }

  // Le service repond par une petite page HTML : on en garde le texte utile (numero, langue, niveau, date)
  private lire(page: string): string {
    const corps = new DOMParser().parseFromString(page, 'text/html').querySelector('main');
    corps?.querySelectorAll('b, h1').forEach((titre) => titre.remove());
    return corps?.textContent?.replace(/\s+/g, ' ').replace('Émise', ', émise').replace(' , ', ', ').trim() ?? '';
  }
}
