import { Injectable, inject } from "@angular/core";
import { Dialog } from "@angular/cdk/dialog";
import { Observable } from "rxjs";
import { ConfirmDialogComponent, ConfirmDialogData } from "./confirm-dialog.component";

@Injectable({ providedIn: "root" })
export class ConfirmDialogService {
  private readonly dialog = inject(Dialog);

  confirm(data: ConfirmDialogData = {}): Observable<boolean> {
    const ref = this.dialog.open<boolean>(ConfirmDialogComponent, {
      data,
      backdropClass: "app-dialog-backdrop",
      panelClass: "app-dialog-panel",
      disableClose: false
    });
    return ref.closed as Observable<boolean>;
  }
}