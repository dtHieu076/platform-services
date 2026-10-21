import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/catalog/catalog.component').then((m) => m.CatalogComponent),
    title: 'Demo Store — Sản phẩm',
  },
  {
    path: 'checkout/:productId',
    loadComponent: () =>
      import('./features/checkout/checkout.component').then((m) => m.CheckoutComponent),
    title: 'Đặt hàng',
  },
  { path: '**', redirectTo: '' },
];