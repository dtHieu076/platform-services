import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./user-list/component/user-list.component").then(m => m.UserListComponent)
  },
  {
    path: "teams",
    loadChildren: () => import("./team/team.routes").then(m => m.routes)
  }
];