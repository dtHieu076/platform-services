import { createFeatureSelector, createReducer, on } from '@ngrx/store';
import { ValidateBpmnResponse } from '../../models';
import {
  ProcessDefinitionDeployFormState,
  initialProcessDefinitionDeployFormState,
} from '../types/process-definition-deploy-form.state';
import { TopicServiceAssignmentMap } from '../types/process-definition-deploy-form.interface';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';

function createEmptyTopicAssignments(response: ValidateBpmnResponse): TopicServiceAssignmentMap {
  if (!response.valid) {
    return {};
  }

  return response.serviceTasks.reduce<Record<string, string | null>>((assignments, serviceTask) => {
    const topicName = serviceTask.topicName.trim();
    if (!topicName) {
      return assignments;
    }
    return { ...assignments, [topicName]: null };
  }, {});
}

function resetTopicAssignments(topicAssignments: TopicServiceAssignmentMap): TopicServiceAssignmentMap {
  return Object.keys(topicAssignments).reduce<Record<string, string | null>>(
    (assignments, topicName) => ({ ...assignments, [topicName]: null }),
    {},
  );
}

function createEmptyWebhookAssignments(response: ValidateBpmnResponse): Record<string, string | null> {
  if (!response.valid || !response.messageEvents?.length) {
    return {};
  }
  return response.messageEvents.reduce<Record<string, string | null>>((acc, ev) => {
    acc[ev.elementId] = null;
    return acc;
  }, {});
}

export const processDefinitionDeployFormReducer = createReducer(
  initialProcessDefinitionDeployFormState,

  on(ProcessDefinitionDeployFormActions.setFile, (state, { file }): ProcessDefinitionDeployFormState => ({
    ...state,
    file,
    deployStatus: 'idle',
    deployResult: null,
    deployError: null,
    validateStatus: 'idle',
    validateResult: null,
    validateError: null,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: {},
    preflightStatus: 'idle',
    preflightResult: null,
    preflightError: null,
    webhookListStatus: 'idle',
    webhookList: [],
    webhookListError: null,
    webhookAssignments: {},
  })),

  on(ProcessDefinitionDeployFormActions.clearFile, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    file: null,
    deployStatus: 'idle',
    deployResult: null,
    deployError: null,
    validateStatus: 'idle',
    validateResult: null,
    validateError: null,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: {},
    preflightStatus: 'idle',
    preflightResult: null,
    preflightError: null,
    webhookListStatus: 'idle',
    webhookList: [],
    webhookListError: null,
    webhookAssignments: {},
  })),

  // BPMN validation

  on(ProcessDefinitionDeployFormActions.validate, (state, { file }): ProcessDefinitionDeployFormState => ({
    ...state,
    file,
    validateStatus: 'loading',
    validateResult: null,
    validateError: null,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: {},
    webhookListStatus: 'idle',
    webhookList: [],
    webhookListError: null,
    webhookAssignments: {},
  })),

  on(ProcessDefinitionDeployFormActions.validateSuccess, (state, { response }): ProcessDefinitionDeployFormState => ({
    ...state,
    validateStatus: 'succeeded',
    validateResult: response,
    validateError: null,

    // Service lookup sẽ được Effect kích hoạt sau khi validation thành công và có Service Task.
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: createEmptyTopicAssignments(response),
    webhookAssignments: createEmptyWebhookAssignments(response),
  })),

  on(ProcessDefinitionDeployFormActions.validateFailure, (state, { error }): ProcessDefinitionDeployFormState => ({
    ...state,
    validateStatus: 'failed',
    validateResult: null,
    validateError: error,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: {},
    webhookAssignments: {},
  })),

  on(ProcessDefinitionDeployFormActions.resetValidate, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    validateStatus: 'idle',
    validateResult: null,
    validateError: null,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
    topicAssignments: {},
    webhookListStatus: 'idle',
    webhookList: [],
    webhookListError: null,
    webhookAssignments: {},
  })),

  // Assignable Service lookup

  on(ProcessDefinitionDeployFormActions.loadAssignableServices, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    assignableServicesStatus: 'loading',
    assignableServicesError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.loadAssignableServicesSuccess,
    (state, { services }): ProcessDefinitionDeployFormState => ({
      ...state,
      assignableServicesStatus: 'succeeded',
      assignableServices: services,
      assignableServicesError: null,
    }),
  ),

  on(
    ProcessDefinitionDeployFormActions.loadAssignableServicesFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      assignableServicesStatus: 'failed',
      assignableServices: [],
      assignableServicesError: error,
    }),
  ),

  on(ProcessDefinitionDeployFormActions.resetAssignableServices, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    assignableServicesStatus: 'idle',
    assignableServices: [],
    assignableServicesError: null,
  })),

  on(ProcessDefinitionDeployFormActions.acceptAgentFindingSuccess, (state, { finding }) => ({
    ...state,
    agentFindings: state.agentFindings.map((f) => (f.id === finding.id ? finding : f)),
  })),

  on(ProcessDefinitionDeployFormActions.dismissAgentFindingSuccess, (state, { finding }) => ({
    ...state,
    agentFindings: state.agentFindings.map((f) => (f.id === finding.id ? finding : f)),
  })),

  // Topic assignments
  on(
    ProcessDefinitionDeployFormActions.setTopicServiceAssignment,
    (state, { topicName, serviceId }): ProcessDefinitionDeployFormState => {
      const normalizedTopicName = topicName.trim();
      const normalizedServiceId = serviceId.trim();
      if (
        !normalizedTopicName ||
        !normalizedServiceId ||
        !Object.prototype.hasOwnProperty.call(state.topicAssignments, normalizedTopicName)
      ) {
        return state;
      }

      const nextTopicAssignments = {
        ...state.topicAssignments,
        [normalizedTopicName]: normalizedServiceId,
      };
      return {
        ...state,
        topicAssignments: nextTopicAssignments,
      };
    },
  ),

  on(
    ProcessDefinitionDeployFormActions.clearTopicServiceAssignment,
    (state, { topicName }): ProcessDefinitionDeployFormState => {
      const normalizedTopicName = topicName.trim();

      if (!normalizedTopicName || !Object.prototype.hasOwnProperty.call(state.topicAssignments, normalizedTopicName)) {
        return state;
      }

      return {
        ...state,
        topicAssignments: { ...state.topicAssignments, [normalizedTopicName]: null },
      };
    },
  ),

  on(ProcessDefinitionDeployFormActions.resetTopicAssignments, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    topicAssignments: resetTopicAssignments(state.topicAssignments),
  })),

  // Deploy new Process Definition

  on(ProcessDefinitionDeployFormActions.deploy, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    deployStatus: 'loading',
    deployResult: null,
    deployError: null,
  })),

  on(ProcessDefinitionDeployFormActions.deploySuccess, (state, { response }): ProcessDefinitionDeployFormState => ({
    ...state,
    deployStatus: 'succeeded',
    deployResult: response,
    deployError: null,
  })),

  on(ProcessDefinitionDeployFormActions.deployFailure, (state, { error }): ProcessDefinitionDeployFormState => ({
    ...state,
    deployStatus: 'failed',
    deployResult: null,
    deployError: error,
    deployFailureReview: null,
    deployFailureReviewStatus: 'idle',
    deployFailureReviewError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadDeployFailureReview, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    deployFailureReviewStatus: 'loading',
    deployFailureReviewError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.loadDeployFailureReviewSuccess,
    (state, { review }): ProcessDefinitionDeployFormState => ({
      ...state,
      deployFailureReviewStatus: 'succeeded',
      deployFailureReview: review,
      deployFailureReviewError: null,
    }),
  ),

  on(
    ProcessDefinitionDeployFormActions.loadDeployFailureReviewFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      deployFailureReviewStatus: 'failed',
      deployFailureReviewError: error,
    }),
  ),

  on(ProcessDefinitionDeployFormActions.resetDeployFailureReview, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    deployFailureReview: null,
    deployFailureReviewStatus: 'idle',
    deployFailureReviewError: null,
  })),

  // Deploy new version

  on(ProcessDefinitionDeployFormActions.deployNewVersion, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    deployStatus: 'loading',
    deployResult: null,
    deployError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.deployNewVersionSuccess,
    (state, { response, migrationPolicy }): ProcessDefinitionDeployFormState => ({
      ...state,
      deployStatus: 'succeeded',
      deployResult: response,
      deployError: null,
      migrationPolicy,
    }),
  ),

  on(
    ProcessDefinitionDeployFormActions.deployNewVersionFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      deployStatus: 'failed',
      deployResult: null,
      deployError: error,
    }),
  ),

  // Migration preflight

  on(ProcessDefinitionDeployFormActions.loadPreflightCheck, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    preflightStatus: 'loading',
    preflightResult: null,
    preflightError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.loadPreflightCheckSuccess,
    (state, { response }): ProcessDefinitionDeployFormState => ({
      ...state,
      preflightStatus: 'succeeded',
      preflightResult: response,
      preflightError: null,
    }),
  ),

  on(
    ProcessDefinitionDeployFormActions.loadPreflightCheckFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      preflightStatus: 'failed',
      preflightResult: null,
      preflightError: error,
    }),
  ),

  on(ProcessDefinitionDeployFormActions.resetPreflightCheck, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    preflightStatus: 'idle',
    preflightResult: null,
    preflightError: null,
  })),

  // Parent Process context

  on(ProcessDefinitionDeployFormActions.loadParentProcess, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    parentProcessStatus: 'loading',
    parentProcessError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.loadParentProcessSuccess,
    (state, { response }): ProcessDefinitionDeployFormState => ({
      ...state,
      parentProcessStatus: 'succeeded',
      parentProcess: response,
      parentProcessError: null,
    }),
  ),

  on(
    ProcessDefinitionDeployFormActions.loadParentProcessFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      parentProcessStatus: 'failed',
      parentProcess: null,
      parentProcessError: error,
    }),
  ),

  // Configuration
  on(ProcessDefinitionDeployFormActions.setMigrationPolicy, (state, { policy }): ProcessDefinitionDeployFormState => ({
    ...state,
    migrationPolicy: policy,

    // KEEP_OLD không dùng preflight result của chế độ MIGRATE.
    preflightStatus: policy === 'KEEP_OLD' ? 'idle' : state.preflightStatus,
    preflightResult: policy === 'KEEP_OLD' ? null : state.preflightResult,
    preflightError: policy === 'KEEP_OLD' ? null : state.preflightError,
  })),

  // Full reset
  on(ProcessDefinitionDeployFormActions.reset, (): ProcessDefinitionDeployFormState => ({
    ...initialProcessDefinitionDeployFormState,
  })),

  // Webhook lookup

  on(ProcessDefinitionDeployFormActions.loadAssignableWebhooks, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    webhookListStatus: 'loading',
    webhookListError: null,
  })),

  on(
    ProcessDefinitionDeployFormActions.loadAssignableWebhooksSuccess,
    (state, { webhooks }): ProcessDefinitionDeployFormState => {
      const messageEvents = state.validateResult?.messageEvents ?? [];
      const nextAssignments = { ...state.webhookAssignments };

      // Auto-select nếu có đúng 1 webhook match cho từng event chưa gán
      for (const ev of messageEvents) {
        if (nextAssignments[ev.elementId]) continue;

        const expectedAction = ev.elementType === 'startEvent' ? 'start_process' : 'correlate_message';

        const matches = webhooks.filter(
          (w) => w.enabled && w.actionType === expectedAction && w.targetMessageName === ev.messageName,
        );

        if (matches.length === 1) {
          nextAssignments[ev.elementId] = matches[0].id;
        }
      }

      return {
        ...state,
        webhookListStatus: 'succeeded',
        webhookList: webhooks,
        webhookListError: null,
        webhookAssignments: nextAssignments,
      };
    },
  ),

  on(
    ProcessDefinitionDeployFormActions.loadAssignableWebhooksFailure,
    (state, { error }): ProcessDefinitionDeployFormState => ({
      ...state,
      webhookListStatus: 'failed',
      webhookList: [],
      webhookListError: error,
    }),
  ),

  on(ProcessDefinitionDeployFormActions.resetAssignableWebhooks, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    webhookListStatus: 'idle',
    webhookList: [],
    webhookListError: null,
  })),

  // Webhook assignments
  on(
    ProcessDefinitionDeployFormActions.setWebhookAssignment,
    (state, { elementId, webhookId }): ProcessDefinitionDeployFormState => {
      const normalizedId = elementId.trim();
      const normalizedWebhookId = webhookId.trim();
      if (!normalizedId || !normalizedWebhookId) return state;
      if (!(normalizedId in state.webhookAssignments)) return state;
      return {
        ...state,
        webhookAssignments: {
          ...state.webhookAssignments,
          [normalizedId]: normalizedWebhookId,
        },
      };
    },
  ),

  on(
    ProcessDefinitionDeployFormActions.clearWebhookAssignment,
    (state, { elementId }): ProcessDefinitionDeployFormState => {
      const normalizedId = elementId.trim();
      if (!normalizedId || !(normalizedId in state.webhookAssignments)) return state;
      return {
        ...state,
        webhookAssignments: {
          ...state.webhookAssignments,
          [normalizedId]: null,
        },
      };
    },
  ),

  // Full check
  on(ProcessDefinitionDeployFormActions.fullCheck, (state) => ({
    ...state,
    validateStatus: 'loading' as const,
    validateError: null,
    agentFindingsStatus: 'idle' as const,
    agentFindings: [],
    agentFindingsSummary: null,
  })),

  on(ProcessDefinitionDeployFormActions.fullCheckSuccess, (state, { response }) => ({
    ...state,
    validateStatus: 'succeeded' as const,
    validateResult: response,
    validateError: null,
  })),

  on(ProcessDefinitionDeployFormActions.fullCheckFailure, (state, { error }) => ({
    ...state,
    validateStatus: 'failed' as const,
    validateResult: null,
    validateError: error,
  })),

  // Agent findings
  on(ProcessDefinitionDeployFormActions.loadAgentFindings, (state) => ({
    ...state,
    agentFindingsStatus: 'loading' as const,
    agentFindingsError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadAgentFindingsSuccess, (state, { findings, summary }) => ({
    ...state,
    agentFindingsStatus: 'succeeded' as const,
    agentFindings: findings,
    agentFindingsSummary: summary,
    agentFindingsError: null,
  })),

  on(ProcessDefinitionDeployFormActions.loadAgentFindingsFailure, (state, { error }) => ({
    ...state,
    agentFindingsStatus: 'failed' as const,
    agentFindings: [],
    agentFindingsError: error,
  })),

  on(ProcessDefinitionDeployFormActions.clearAgentFindings, (state) => ({
    ...state,
    agentFindingsStatus: 'idle' as const,
    agentFindings: [],
    agentFindingsSummary: null,
    agentFindingsError: null,
  })),

  on(ProcessDefinitionDeployFormActions.resetWebhookAssignments, (state): ProcessDefinitionDeployFormState => ({
    ...state,
    webhookAssignments: Object.keys(state.webhookAssignments).reduce<Record<string, string | null>>((acc, k) => {
      acc[k] = null;
      return acc;
    }, {}),
  })),
);

export const selectProcessDefinitionDeployFormState =
  createFeatureSelector<ProcessDefinitionDeployFormState>('processDefinitionDeployForm');
