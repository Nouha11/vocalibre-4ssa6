import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { Auth, roleGuard } from './core/auth';

const APPRENANT = [roleGuard('APPRENANT')];
const FORMATEUR = [roleGuard('FORMATEUR', 'ADMIN')];
const ADMIN = [roleGuard('ADMIN')];

export const routes: Routes = [
  // Page publique. Une personne deja connectee va directement a son accueil.
  {
    path: '',
    pathMatch: 'full',
    title: "Vocalibre : l'oral s'apprend en parlant",
    canActivate: [() => !inject(Auth).connecte || inject(Router).createUrlTree([inject(Auth).accueil])],
    loadComponent: () => import('./pages/vitrine/vitrine').then((m) => m.Vitrine),
  },
  {
    path: 'verifier',
    title: 'Vérifier une attestation | Vocalibre',
    loadComponent: () => import('./pages/verifier/verifier').then((m) => m.Verifier),
  },

  // Apprenant
  { path: 'accueil', title: 'Accueil | Vocalibre', canActivate: APPRENANT, loadComponent: () => import('./pages/accueil/accueil').then((m) => m.Accueil) },
  { path: 'epreuve', title: 'Épreuve blanche | Vocalibre', canActivate: APPRENANT, loadComponent: () => import('./pages/epreuve/epreuve').then((m) => m.Epreuve) },
  { path: 'resultats', title: 'Mes résultats | Vocalibre', canActivate: APPRENANT, loadComponent: () => import('./pages/resultats/resultats').then((m) => m.Resultats) },
  { path: 'objectifs', title: 'Mes objectifs | Vocalibre', canActivate: APPRENANT, loadComponent: () => import('./pages/objectifs/objectifs').then((m) => m.Objectifs) },

  // Formateur (et admin)
  { path: 'corrections', title: 'Corrections | Vocalibre', canActivate: FORMATEUR, loadComponent: () => import('./pages/corrections/corrections').then((m) => m.Corrections) },
  { path: 'sujets/nouveau', title: 'Nouveau sujet | Vocalibre', canActivate: FORMATEUR, loadComponent: () => import('./pages/sujet-form/sujet-form').then((m) => m.SujetForm) },
  { path: 'sujets/:id/modifier', title: 'Modifier un sujet | Vocalibre', canActivate: FORMATEUR, loadComponent: () => import('./pages/sujet-form/sujet-form').then((m) => m.SujetForm) },
  { path: 'parcours/nouveau', title: 'Nouveau parcours | Vocalibre', canActivate: FORMATEUR, loadComponent: () => import('./pages/parcours-form/parcours-form').then((m) => m.ParcoursForm) },

  // Admin
  { path: 'administration', title: 'Administration | Vocalibre', canActivate: ADMIN, loadComponent: () => import('./pages/administration/administration').then((m) => m.Administration) },

  // Toute personne connectee
  { path: 'sujets', title: "Sujets d'oral | Vocalibre", canActivate: [roleGuard()], loadComponent: () => import('./pages/sujets/sujets').then((m) => m.Sujets) },
  { path: 'sujets/:id', title: "Sujet d'oral | Vocalibre", canActivate: [roleGuard()], loadComponent: () => import('./pages/sujet/sujet').then((m) => m.SujetPage) },
  { path: 'enregistrements/:id', title: 'Analyse | Vocalibre', canActivate: [roleGuard()], loadComponent: () => import('./pages/rapport/rapport').then((m) => m.RapportPage) },

  { path: '**', redirectTo: '' },
];
