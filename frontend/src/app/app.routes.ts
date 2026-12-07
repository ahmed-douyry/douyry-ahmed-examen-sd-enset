import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'beneficiaries',
    title: 'Bénéficiaires · Rive',
    loadComponent: () =>
      import('./features/beneficiaries/beneficiaries.page').then(
        (module) => module.BeneficiariesPage
      )
  },
  {
    path: 'transfers',
    title: 'Virements · Rive',
    loadComponent: () =>
      import('./features/transfers/transfers.page').then((module) => module.TransfersPage)
  },
  {
    path: 'assistant',
    title: 'Assistant · Rive',
    loadComponent: () =>
      import('./features/chat/chat.page').then((module) => module.ChatPage)
  },
  { path: '', pathMatch: 'full', redirectTo: 'beneficiaries' },
  { path: '**', redirectTo: 'beneficiaries' }
];
