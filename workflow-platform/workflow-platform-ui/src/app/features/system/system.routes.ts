import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "system-settings",
    loadComponent: () => import("./system-settings/system-settings").then(m => m.SystemSettings)
  },
  {
    path: "system-logs",
    loadComponent: () => import("./system-logs/system-logs").then(m => m.SystemLogs)
  },
  {
    path: "auth-settings",
    loadComponent: () => import("./auth-settings/auth-settings").then(m => m.AuthSettings)
  },
  {
    path: "alerting-settings",
    loadComponent: () => import("./alerting-settings/alerting-settings").then(m => m.AlertingSettings)
  },
  {
    path: "webhooks",
    loadComponent: () => import("./webhook-list/webhook-list").then(m => m.WebhookList)
  },
  {
    path: "environments",
    loadComponent: () => import("./environment/component/environment-list/environment-list.component").then(m => m.EnvironmentListComponent)
  },
  {
    path: "",
    redirectTo: "system-settings",
    pathMatch: "full"
  }
];
