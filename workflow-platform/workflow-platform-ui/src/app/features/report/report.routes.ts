import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./reports/reports").then(m => m.Reports)
  }
];
