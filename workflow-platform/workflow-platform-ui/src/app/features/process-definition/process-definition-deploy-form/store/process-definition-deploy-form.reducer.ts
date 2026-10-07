import { createFeatureSelector, createReducer, on } from '@ngrx/store';
import { ValidateBpmnResponse } from '../../models';
import {
    ProcessDefinitionDeployFormState,
    initialProcessDefinitionDeployFormState
} from '../types/process-definition-deploy-form.state';
import { TopicServiceAssignmentMap } from '../types/process-definition-deploy-form.interface';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';

function createEmptyTopicAssignments(response: ValidateBpmnResponse): TopicServiceAssignmentMap {
    if (!response.valid) {
        return {};
    }

    return response.serviceTasks.reduce<Record<string, string | null>>(
        (assignments, serviceTask) => {
            const topicName = serviceTask.topicName.trim();
            if (!topicName) {
                return assignments;
            }
            return { ...assignments, [topicName]: null };
        },
        {}
    );
}

function resetTopicAssignments(topicAssignments: TopicServiceAssignmentMap): TopicServiceAssignmentMap {
    return Object.keys(topicAssignments).reduce<Record<string, string | null>>(
        (assignments, topicName) => ({ ...assignments, [topicName]: null }),
        {}
    );
}

export const processDefinitionDeployFormReducer = createReducer(
    initialProcessDefinitionDeployFormState,

    // File management

    on(
        ProcessDefinitionDeployFormActions.setFile,
        (state, { file }): ProcessDefinitionDeployFormState => ({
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
            preflightError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.clearFile,
        (state): ProcessDefinitionDeployFormState => ({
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
            preflightError: null
        })
    ),

    // BPMN validation

    on(
        ProcessDefinitionDeployFormActions.validate,
        (state, { file }): ProcessDefinitionDeployFormState => ({
            ...state,
            file,
            validateStatus: 'loading',
            validateResult: null,
            validateError: null,
            assignableServicesStatus: 'idle',
            assignableServices: [],
            assignableServicesError: null,
            topicAssignments: {}
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.validateSuccess,
        (state, { response }): ProcessDefinitionDeployFormState => ({
            ...state,
            validateStatus: 'succeeded',
            validateResult: response,
            validateError: null,

            // Service lookup sẽ được Effect kích hoạt sau khi validation thành công và có Service Task.
            assignableServicesStatus: 'idle',
            assignableServices: [],
            assignableServicesError: null,
            topicAssignments: createEmptyTopicAssignments(response)
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.validateFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            validateStatus: 'failed',
            validateResult: null,
            validateError: error,
            assignableServicesStatus: 'idle',
            assignableServices: [],
            assignableServicesError: null,
            topicAssignments: {}
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.resetValidate,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            validateStatus: 'idle',
            validateResult: null,
            validateError: null,
            assignableServicesStatus: 'idle',
            assignableServices: [],
            assignableServicesError: null,
            topicAssignments: {}
        })
    ),

    // Assignable Service lookup

    on(
        ProcessDefinitionDeployFormActions.loadAssignableServices,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            assignableServicesStatus: 'loading',
            assignableServicesError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadAssignableServicesSuccess,
        (state, { services }): ProcessDefinitionDeployFormState => ({
            ...state,
            assignableServicesStatus: 'succeeded',
            assignableServices: services,
            assignableServicesError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadAssignableServicesFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            assignableServicesStatus: 'failed',
            assignableServices: [],
            assignableServicesError: error
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.resetAssignableServices,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            assignableServicesStatus: 'idle',
            assignableServices: [],
            assignableServicesError: null
        })
    ),

    // Topic assignments
    on(
        ProcessDefinitionDeployFormActions.setTopicServiceAssignment,
        (state, { topicName, serviceId }): ProcessDefinitionDeployFormState => {
            const normalizedTopicName = topicName.trim();
            const normalizedServiceId = serviceId.trim();
            if (
                !normalizedTopicName ||
                !normalizedServiceId ||
                !Object.prototype.hasOwnProperty.call(
                    state.topicAssignments,
                    normalizedTopicName
                )
            ) {

                return state;
            }

            const nextTopicAssignments = {
                ...state.topicAssignments,
                [normalizedTopicName]: normalizedServiceId
            };
            return {
                ...state,
                topicAssignments: nextTopicAssignments
            };
        }
    ),

    on(
        ProcessDefinitionDeployFormActions.clearTopicServiceAssignment,
        (state, { topicName }): ProcessDefinitionDeployFormState => {
            const normalizedTopicName = topicName.trim();

            if (
                !normalizedTopicName ||
                !Object.prototype.hasOwnProperty.call(state.topicAssignments, normalizedTopicName)
            ) {
                return state;
            }

            return {
                ...state,
                topicAssignments: { ...state.topicAssignments, [normalizedTopicName]: null }
            };
        }
    ),

    on(
        ProcessDefinitionDeployFormActions.resetTopicAssignments,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            topicAssignments: resetTopicAssignments(state.topicAssignments)
        })
    ),

    // Deploy new Process Definition

    on(
        ProcessDefinitionDeployFormActions.deploy,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'loading',
            deployResult: null,
            deployError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.deploySuccess,
        (state, { response }): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'succeeded',
            deployResult: response,
            deployError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.deployFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'failed',
            deployResult: null,
            deployError: error
        })
    ),

    // Deploy new version

    on(
        ProcessDefinitionDeployFormActions.deployNewVersion,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'loading',
            deployResult: null,
            deployError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.deployNewVersionSuccess,
        (state, { response, migrationPolicy }): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'succeeded',
            deployResult: response,
            deployError: null,
            migrationPolicy
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.deployNewVersionFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            deployStatus: 'failed',
            deployResult: null,
            deployError: error
        })
    ),

    // Migration preflight

    on(
        ProcessDefinitionDeployFormActions.loadPreflightCheck,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            preflightStatus: 'loading',
            preflightResult: null,
            preflightError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadPreflightCheckSuccess,
        (state, { response }): ProcessDefinitionDeployFormState => ({
            ...state,
            preflightStatus: 'succeeded',
            preflightResult: response,
            preflightError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadPreflightCheckFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            preflightStatus: 'failed',
            preflightResult: null,
            preflightError: error
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.resetPreflightCheck,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            preflightStatus: 'idle',
            preflightResult: null,
            preflightError: null
        })
    ),

    // Parent Process context

    on(
        ProcessDefinitionDeployFormActions.loadParentProcess,
        (state): ProcessDefinitionDeployFormState => ({
            ...state,
            parentProcessStatus: 'loading',
            parentProcessError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadParentProcessSuccess,
        (state, { response }): ProcessDefinitionDeployFormState => ({
            ...state,
            parentProcessStatus: 'succeeded',
            parentProcess: response,
            parentProcessError: null
        })
    ),

    on(
        ProcessDefinitionDeployFormActions.loadParentProcessFailure,
        (state, { error }): ProcessDefinitionDeployFormState => ({
            ...state,
            parentProcessStatus: 'failed',
            parentProcess: null,
            parentProcessError: error
        })
    ),

    // Configuration
    on(
        ProcessDefinitionDeployFormActions.setMigrationPolicy,
        (state, { policy }): ProcessDefinitionDeployFormState => ({
            ...state,
            migrationPolicy: policy,

            // KEEP_OLD không dùng preflight result của chế độ MIGRATE.
            preflightStatus: policy === 'KEEP_OLD' ? 'idle' : state.preflightStatus,
            preflightResult: policy === 'KEEP_OLD' ? null : state.preflightResult,
            preflightError: policy === 'KEEP_OLD' ? null : state.preflightError
        })
    ),

    // Full reset
    on(
        ProcessDefinitionDeployFormActions.reset,
        (): ProcessDefinitionDeployFormState => ({ ...initialProcessDefinitionDeployFormState })
    )
);

export const selectProcessDefinitionDeployFormState =
    createFeatureSelector<ProcessDefinitionDeployFormState>('processDefinitionDeployForm');