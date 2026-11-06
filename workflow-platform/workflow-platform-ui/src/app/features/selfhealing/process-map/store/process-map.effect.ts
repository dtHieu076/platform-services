import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { FailureService } from '../../services/failure.service';
import { ProcessMapService } from '../process-map.service';
import { ProcessMapActions } from './process-map.action';
import { selectProcessMapState } from './process-map.reducer';
import type { ProcessMapState } from '../types/process-map.state';

@Injectable()
export class ProcessMapEffects {
  private readonly actions$ = inject(Actions);
  private readonly store = inject(Store<{ processMap: ProcessMapState }>);
  private readonly mapApi = inject(ProcessMapService);
  private readonly failureApi = inject(FailureService);

  readonly loadDefinitions$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.loadDefinitions),
      switchMap(() =>
        this.mapApi.listActiveDefinitions().pipe(
          map((res) => ProcessMapActions.loadDefinitionsSuccess({ items: res.data ?? [] })),
          catchError((err) => of(ProcessMapActions.loadDefinitionsFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  // When definitions loaded (or explicit select) → load BPMN + heatmap
  readonly autoLoadOnInitOrSelect$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.loadDefinitionsSuccess, ProcessMapActions.selectProcessDefinition),
      withLatestFrom(this.store.select(selectProcessMapState)),
      switchMap(([, state]) => {
        const id = state.selectedProcessDefinitionId;
        if (!id) return of();
        return [ProcessMapActions.loadBpmn({ processDefinitionId: id }), ProcessMapActions.loadHeatmap()];
      }),
    ),
  );

  // When filter changes (time range / severity) → reload heatmap if a process is selected
  readonly reloadHeatmapOnFilterChange$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.changeTimeRange, ProcessMapActions.changeSeverityFilter),
      withLatestFrom(this.store.select(selectProcessMapState)),
      switchMap(([, state]) => (state.selectedProcessDefinitionId ? of(ProcessMapActions.loadHeatmap()) : of())),
    ),
  );

  readonly loadBpmn$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.loadBpmn),
      switchMap(({ processDefinitionId }) =>
        this.mapApi.getBpmnXml(processDefinitionId).pipe(
          map((xml) => ProcessMapActions.loadBpmnSuccess({ xml })),
          catchError((err) => of(ProcessMapActions.loadBpmnFailure({ error: normalizeApiError(err) }))),
        ),
      ),
    ),
  );

  readonly loadHeatmap$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.loadHeatmap),
      withLatestFrom(this.store.select(selectProcessMapState)),
      switchMap(([, state]) => {
        const id = state.selectedProcessDefinitionId;
        if (!id) return of();
        return this.mapApi
          .getHeatmap({
            processDefinitionId: id,
            from: state.from ?? undefined,
            to: state.to ?? undefined,
            severity: state.severityFilter,
          })
          .pipe(
            map((res) => ProcessMapActions.loadHeatmapSuccess({ heatmap: res.data ?? [] })),
            catchError((err) => of(ProcessMapActions.loadHeatmapFailure({ error: normalizeApiError(err) }))),
          );
      }),
    ),
  );

  readonly selectElement$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.selectElement),
      map(({ elementId }) => ProcessMapActions.loadElementFailures({ elementId })),
    ),
  );

  readonly loadElementFailures$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessMapActions.loadElementFailures),
      withLatestFrom(this.store.select(selectProcessMapState)),
      switchMap(([{ elementId }, state]) => {
        const pdId = state.selectedProcessDefinitionId;
        if (!pdId) return of();
        return this.failureApi
          .list({
            processDefinitionId: pdId,
            elementId,
            page: 1,
            pageSize: 50,
          })
          .pipe(
            map((res) => ProcessMapActions.loadElementFailuresSuccess({ items: res.data ?? [] })),
            catchError((err) => of(ProcessMapActions.loadElementFailuresFailure({ error: normalizeApiError(err) }))),
          );
      }),
    ),
  );
}
