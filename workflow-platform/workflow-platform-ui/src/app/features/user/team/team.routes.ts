import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./feature/team-list.page").then(m => m.TeamListPage)
  },
  {
    path: ":id",
    loadComponent: () => import("./feature/team-detail.page").then(m => m.TeamDetailPage)
  }
];