import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./audit-log-list/audit-log-list").then(m => m.AuditLogList)
  }
];
