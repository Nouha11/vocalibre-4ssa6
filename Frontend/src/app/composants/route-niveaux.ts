import { Component, computed, input } from '@angular/core';
import { NIVEAUX, NOMS_NIVEAUX } from '../core/libelles';
import { tracer } from './courbe';

// Position de chaque niveau sur la courbe, en pourcentage
const PLACES: Record<string, number[]> = { B1: [12, 80], B2: [37, 57], C1: [63, 35], C2: [88, 13] };
// Entre deux niveaux, la courbe monte et redescend un peu, comme une phrase
const POINTS = [
  [0, 90], [5, 84], PLACES['B1'], [18, 82], [24, 72], [29, 67], PLACES['B2'], [44, 58], [50, 48], [55, 45],
  PLACES['C1'], [69, 36], [75, 27], [81, 23], PLACES['C2'], [94, 8], [100, 9],
];

// La route de B1 a C2 : la partie doree est deja parcourue.
@Component({
  selector: 'app-route-niveaux',
  template: `
    <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
      <path class="fond" [attr.d]="courbe" />
      <path class="parcouru" [attr.d]="courbe" [style.clip-path]="'inset(-20% ' + (100 - avance()) + '% -20% 0)'" />
    </svg>
    <ol>
      @for (n of niveaux; track n) {
        <li [style.left.%]="places[n][0]" [style.top.%]="places[n][1]"
            [class.atteint]="rang(n) <= rang(actuel())" [class.actuel]="n === actuel()" [class.cible]="n === cible()">
          <span class="point"></span>
          <strong>{{ n }}</strong>
          <small>{{ n === cible() ? 'Objectif' : n === actuel() ? 'Vous êtes ici' : noms[n] }}</small>
        </li>
      }
    </ol>
  `,
  styleUrl: './route-niveaux.css',
})
export class RouteNiveaux {
  actuel = input<string | null>(null);
  cible = input<string | null>(null);

  niveaux = NIVEAUX;
  noms = NOMS_NIVEAUX;
  places = PLACES;
  courbe = tracer(POINTS);

  rang = (n: string | null) => (n ? NIVEAUX.indexOf(n) : -1);
  avance = computed(() => PLACES[this.actuel() ?? '']?.[0] ?? 0);
}
