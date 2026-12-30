import { Routes } from '@angular/router';
import { roleGuard } from './core/auth';
import { Administration } from './pages/administration/administration';
import { Corrections } from './pages/corrections/corrections';
import { Epreuve } from './pages/epreuve/epreuve';
import { Resultats } from './pages/resultats/resultats';
import { Sujets } from './pages/sujets/sujets';

export const routes: Routes = [
  { path: 'sujets', component: Sujets },
  { path: 'epreuve', component: Epreuve, canActivate: [roleGuard('APPRENANT')] },
  { path: 'resultats', component: Resultats, canActivate: [roleGuard('APPRENANT')] },
  { path: 'corrections', component: Corrections, canActivate: [roleGuard('FORMATEUR', 'ADMIN')] },
  { path: 'administration', component: Administration, canActivate: [roleGuard('ADMIN')] },
  { path: '**', redirectTo: 'sujets' },
];
