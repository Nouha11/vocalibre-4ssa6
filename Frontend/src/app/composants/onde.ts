import { Component, ElementRef, NgZone, OnDestroy, afterNextRender, inject, input, viewChild } from '@angular/core';
import { tracer } from './courbe';

const NB_POINTS = 48;

// La ligne de la voix. Sans micro elle ondule doucement ; avec un micro elle suit le volume.
@Component({
  selector: 'app-onde',
  template: `
    <svg viewBox="0 0 470 100" preserveAspectRatio="none" aria-hidden="true">
      <path #ligne />
    </svg>
  `,
  styles: `
    :host { display: block; }
    svg { display: block; width: 100%; height: 100%; overflow: visible; }
    path { fill: none; stroke: var(--voix); stroke-width: 4; stroke-linecap: round; stroke-linejoin: round; vector-effect: non-scaling-stroke; }
  `,
})
export class Onde implements OnDestroy {
  niveau = input<(() => number) | null>(null); // donne le volume, entre 0 et 1

  private ligne = viewChild.required<ElementRef<SVGPathElement>>('ligne');
  private hauteurs: number[] = new Array(NB_POINTS).fill(0);
  private image = 0;
  private dernier = 0;

  constructor() {
    const zone = inject(NgZone);
    // Hors d'Angular : 25 dessins par seconde ne doivent pas rafraichir toute la page
    afterNextRender(() => zone.runOutsideAngular(() => this.dessiner(0)));
  }

  private dessiner = (temps: number): void => {
    this.image = requestAnimationFrame(this.dessiner);
    if (temps && temps - this.dernier < 40) return;
    this.dernier = temps;

    const volume = this.niveau();
    if (volume) {
      const precedent = this.hauteurs[NB_POINTS - 1];
      this.hauteurs.shift();
      this.hauteurs.push(precedent * 0.55 + volume() * 0.45);
    } else {
      const calme = matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : temps / 900;
      this.hauteurs = this.hauteurs.map(
        (_, i) => 0.3 + 0.17 * Math.sin(i / 3.1 - calme) + 0.12 * Math.sin(i / 7.3 + calme * 0.6),
      );
    }
    this.ligne().nativeElement.setAttribute('d', tracer(this.hauteurs.map((h, i) => [i * 10, 94 - h * 88])));
  };

  ngOnDestroy(): void {
    cancelAnimationFrame(this.image);
  }
}
