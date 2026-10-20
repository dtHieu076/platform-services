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
  {
    path: 'payment/return',
    loadComponent: () =>
      import('./features/payment-return/payment-return.component')
        .then((m) => m.PaymentReturnComponent),
    title: 'Kết quả thanh toán',
  },
  {
    path: 'payment/cancel',
    loadComponent: () =>
      import('./features/payment-cancel/payment-cancel.component')
        .then((m) => m.PaymentCancelComponent),
    title: 'Đã huỷ thanh toán',
  },
  { path: '**', redirectTo: '' },
];