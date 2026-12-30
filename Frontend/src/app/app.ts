import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './core/auth';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  auth = inject(Auth);

  // Le menu depend du role lu dans le jeton
  menu = [
    { lien: '/accueil', nom: 'Accueil', roles: ['APPRENANT'] },
    { lien: '/administration', nom: 'Administration', roles: ['ADMIN'] },
    { lien: '/corrections', nom: 'Corrections', roles: ['FORMATEUR', 'ADMIN'] },
    { lien: '/sujets', nom: 'Sujets', roles: ['APPRENANT', 'FORMATEUR', 'ADMIN'] },
    { lien: '/epreuve', nom: 'Épreuve blanche', roles: ['APPRENANT'] },
    { lien: '/resultats', nom: 'Résultats', roles: ['APPRENANT'] },
  ].filter((page) => this.auth.aRole(...page.roles));
}
