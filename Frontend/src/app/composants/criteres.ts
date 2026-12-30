import { DecimalPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { CRITERES, Notes } from '../core/modeles';

// Les six criteres de l'oral, notes sur 20. Le repere sert a comparer avec une autre note.
@Component({
  selector: 'app-criteres',
  imports: [DecimalPipe],
  template: `
    @if (reperes()) {
      <p class="legende"><span class="barre-cle"></span>{{ nom() }} <span class="repere-cle"></span>{{ nomRepere() }}</p>
    }
    <dl>
      @for (c of criteres; track c.cle) {
        <div [title]="reperes() ? c.nom + ' : ' + nom() + ' ' + notes()[c.cle] + ', ' + nomRepere() + ' ' + reperes()![c.cle] : c.nom">
          <dt>{{ c.nom }}</dt>
          <dd class="piste">
            <span class="barre" [style.width.%]="notes()[c.cle] * 5"></span>
            @if (reperes(); as r) { <span class="repere" [style.left.%]="r[c.cle] * 5"></span> }
          </dd>
          <dd class="valeur">{{ notes()[c.cle] | number: '1.0-1' }}</dd>
        </div>
      }
    </dl>
  `,
  styleUrl: './criteres.css',
})
export class Criteres {
  notes = input.required<Notes>();
  nom = input('Analyse');
  reperes = input<Notes | null>(null);
  nomRepere = input('Formateur');
  criteres = CRITERES;
}
