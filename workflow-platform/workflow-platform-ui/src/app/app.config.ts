import {
  ApplicationConfig,
  importProvidersFrom,
  provideBrowserGlobalErrorListeners
} from "@angular/core";
import { provideRouter } from "@angular/router";
import { provideEffects } from "@ngrx/effects";
import { provideStore } from "@ngrx/store";
import { provideAnimations } from "@angular/platform-browser/animations";
import { provideHttpClient, withInterceptors, withInterceptorsFromDi } from "@angular/common/http";
import { provideTranslateService } from "@ngx-translate/core";
import { provideTranslateHttpLoader } from "@ngx-translate/http-loader";

import { routes } from "./app.routes";
import { ApiModule, Configuration } from "./core/api";
import { authInterceptor } from "./core/auth/auth.interceptor";
import { DEFAULT_APP_ICONS } from "./share/icon/icons.config";
import { APP_ICONS } from "./share/icon/icons.token";

import { correlationIdInterceptor } from "./core/interceptors/correlation-id.interceptor";
import { authReducer } from "./features/auth/store/auth.reducer";
import { AuthEffects } from "./features/auth/store/auth.effect";
import { serviceListReducer } from "./features/service/service-list/store/service-list.reducer";
import { ServiceListEffects } from "./features/service/service-list/store/service-list.effect";
import { serviceDetailReducer } from "./features/service/service-detail/store/service-detail.reducer";
import { ServiceDetailEffects } from "./features/service/service-detail/store/service-detail.effect";
import { processDefinitionDeployFormReducer } from "./features/process-definition/process-definition-deploy-form/store/process-definition-deploy-form.reducer";
import { ProcessDefinitionDeployFormEffects } from "./features/process-definition/process-definition-deploy-form/store/process-definition-deploy-form.effect";
import { processInstanceListReducer } from "./features/process-instance/process-instance-list/store/process-instance-list.reducer";
import { ProcessInstanceListEffects } from "./features/process-instance/process-instance-list/store/process-instance-list.effect";
import { processDefinitionListReducer } from "./features/process-definition/process-definition-list/store/process-definition-list.reducer";
import { ProcessDefinitionListEffects } from "./features/process-definition/process-definition-list/store/process-definition-list.effect";
import { processDefinitionDetailReducer } from "./features/process-definition/process-definition-detail/store/process-definition-detail.reducer";
import { ProcessDefinitionDetailEffects } from "./features/process-definition/process-definition-detail/store/process-definition-detail.effect";
import { processInstanceDetailReducer } from "./features/process-instance/process-instance-detail/store/process-instance-detail.reducer";
import { ProcessInstanceDetailEffects } from "./features/process-instance/process-instance-detail/store/process-instance-detail.effect";
import { processInstanceHistoryReducer } from "./features/process-instance/process-instance-history/store/process-instance-history.reducer";
import { ProcessInstanceHistoryEffects } from "./features/process-instance/process-instance-history/store/process-instance-history.effect";
import { backgroundJobProgressReducer } from "./features/background-job/background-job-progress-modal/store/background-job-progress.reducer";
import { BackgroundJobProgressEffects } from "./features/background-job/background-job-progress-modal/store/background-job-progress.effect";
import { workerListReducer } from "./features/service/worker-list/store/worker-list.reducer";
import { WorkerListEffects } from "./features/service/worker-list/store/worker-list.effect";

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideAnimations(),
    provideRouter(routes),

    provideHttpClient(
      withInterceptors([correlationIdInterceptor, authInterceptor]),
      withInterceptorsFromDi()
    ),

    provideTranslateService({
      fallbackLang: "vi",
      lang: "vi",
      loader: provideTranslateHttpLoader({
        resources: [
          { prefix: "./assets/i18n/", suffix: ".json" },
          { prefix: "./assets/i18n/features/process-definition/i18n/", suffix: ".json" },
          // { prefix: "./assets/i18n/features/process-instance/i18n/",   suffix: ".json" },
          // { prefix: "./assets/i18n/features/incident/i18n/",           suffix: ".json" },
        ],
      }),
    }),

    { provide: APP_ICONS, useValue: DEFAULT_APP_ICONS },

    provideStore({
      auth: authReducer,
      serviceList: serviceListReducer,
      serviceDetail: serviceDetailReducer,
      workerList: workerListReducer,
      processDefinitionList: processDefinitionListReducer,
      processDefinitionDetail: processDefinitionDetailReducer,
      processDefinitionDeployForm: processDefinitionDeployFormReducer,
      processInstanceList: processInstanceListReducer,
      processInstanceDetail: processInstanceDetailReducer,
      processInstanceHistory: processInstanceHistoryReducer,
      backgroundJobProgress: backgroundJobProgressReducer,
    }),
    provideEffects([
      AuthEffects,
      ServiceListEffects,
      ServiceDetailEffects,
      WorkerListEffects,
      ProcessDefinitionListEffects,
      ProcessDefinitionDetailEffects,
      ProcessDefinitionDeployFormEffects,
      ProcessInstanceListEffects,
      ProcessInstanceDetailEffects,
      ProcessInstanceHistoryEffects,
      BackgroundJobProgressEffects,
    ]),

    importProvidersFrom(
      ApiModule.forRoot(() => new Configuration({ basePath: "http://localhost:8080" }))
    ),
  ],
};
