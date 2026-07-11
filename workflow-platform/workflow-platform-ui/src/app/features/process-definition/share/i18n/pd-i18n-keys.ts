// features/process-definition/shared/i18n/pd-i18n-keys.ts
// -----------------------------------------------------------------------------
// Registry typed cho i18n key. Component chỉ tham chiếu qua PD_I18N.xxx.
// Chống magic string, hỗ trợ IDE auto-complete, dễ refactor.
// -----------------------------------------------------------------------------

export const PD_I18N = {
    // ============ COMMON ============
    common: {
        actions: {
            cancel: 'common.actions.cancel',
            confirm: 'common.actions.confirm',
            save: 'common.actions.save',
            search: 'common.actions.search',
        },
        status: {
            loading: 'common.status.loading',
            error: 'common.status.error',
        },
        pagination: {
            previous: 'common.pagination.previous',
            next: 'common.pagination.next',
        },
    },

    // ============ TEAM ============
    team: {
        pickerPlaceholder: 'team.picker.placeholder',
    },

    // ============ STATUS ENUM ============
    status: {
        active: 'processDefinition.status.active',
        suspended: 'processDefinition.status.suspended',
        archived: 'processDefinition.status.archived',
    },

    // ============ LIST ============
    list: {
        title: 'processDefinition.list.title',
        subtitle: 'processDefinition.list.subtitle',
        refreshButton: 'processDefinition.list.refreshButton',
        deployButton: 'processDefinition.list.deployButton',
        searchPlaceholder: 'processDefinition.list.searchPlaceholder',
        filterAllStatus: 'processDefinition.list.filterAllStatus',
        pagination: 'processDefinition.list.pagination',
        columns: {
            name: 'processDefinition.list.columns.name',
            processId: 'processDefinition.list.columns.processId',
            version: 'processDefinition.list.columns.version',
            team: 'processDefinition.list.columns.team',
            runningInstances: 'processDefinition.list.columns.runningInstances',
            openIncidents: 'processDefinition.list.columns.openIncidents',
            status: 'processDefinition.list.columns.status',
            actions: 'processDefinition.list.columns.actions',
        },
        empty: {
            title: 'processDefinition.list.empty.title',
            message: 'processDefinition.list.empty.message',
            action: 'processDefinition.list.empty.action',
        },
    },

    // ============ DEPLOY ============
    deploy: {
        titleNew: 'processDefinition.deploy.titleNew',
        titleNewVersion: 'processDefinition.deploy.titleNewVersion',
        processing: 'processDefinition.deploy.processing',
        processingDesc: 'processDefinition.deploy.processingDesc',
        success: 'processDefinition.deploy.success',
        failed: 'processDefinition.deploy.failed',
        failedDesc: 'processDefinition.deploy.failedDesc',
        result: {
            processId: 'processDefinition.deploy.result.processId',
            version: 'processDefinition.deploy.result.version',
            zeebeKey: 'processDefinition.deploy.result.zeebeKey',
        },
        form: {
            name: 'processDefinition.deploy.form.name',
            namePlaceholder: 'processDefinition.deploy.form.namePlaceholder',
            ownerTeam: 'processDefinition.deploy.form.ownerTeam',
            changeSummary: 'processDefinition.deploy.form.changeSummary',
            changeSummaryPlaceholder: 'processDefinition.deploy.form.changeSummaryPlaceholder',
            bpmnFile: 'processDefinition.deploy.form.bpmnFile',
            selectFile: 'processDefinition.deploy.form.selectFile',
            validateButton: 'processDefinition.deploy.form.validateButton',
            deployButton: 'processDefinition.deploy.form.deployButton',
            deployNewVersionButton: 'processDefinition.deploy.form.deployNewVersionButton',
        },
        validate: {
            valid: 'processDefinition.deploy.validate.valid',
            invalid: 'processDefinition.deploy.validate.invalid',
        },
        migrationPolicy: {
            title: 'processDefinition.deploy.migrationPolicy.title',
            keepOld: 'processDefinition.deploy.migrationPolicy.keepOld',
            migrate: 'processDefinition.deploy.migrationPolicy.migrate',
        },
    },

    // ============ DETAIL ============
    detail: {
        backToList: 'processDefinition.detail.backToList',
        loading: 'processDefinition.detail.loading',
        actions: {
            deployNewVersion: 'processDefinition.detail.actions.deployNewVersion',
            suspend: 'processDefinition.detail.actions.suspend',
            activate: 'processDefinition.detail.actions.activate',
            archive: 'processDefinition.detail.actions.archive',
            editMetadata: 'processDefinition.detail.actions.editMetadata',
            changeOwner: 'processDefinition.detail.actions.changeOwner',
            diff: 'processDefinition.detail.actions.diff',
            migrate: 'processDefinition.detail.actions.migrate',
        },
        stats: {
            running: 'processDefinition.detail.stats.running',
            suspended: 'processDefinition.detail.stats.suspended',
            incident: 'processDefinition.detail.stats.incident',
            completed: 'processDefinition.detail.stats.completed',
        },
        info: {
            title: 'processDefinition.detail.info.title',
            processId: 'processDefinition.detail.info.processId',
            bpmnProcessId: 'processDefinition.detail.info.bpmnProcessId',
            latestVersion: 'processDefinition.detail.info.latestVersion',
            ownerTeam: 'processDefinition.detail.info.ownerTeam',
            noTeam: 'processDefinition.detail.info.noTeam',
            createdAt: 'processDefinition.detail.info.createdAt',
        },
        metadataPanel: {
            title: 'processDefinition.detail.metadataPanel.title',
            noDescription: 'processDefinition.detail.metadataPanel.noDescription',
            noTags: 'processDefinition.detail.metadataPanel.noTags',
        },
        versions: {
            title: 'processDefinition.detail.versions.title',
            deployedBy: 'processDefinition.detail.versions.deployedBy',
            empty: 'processDefinition.detail.versions.empty',
        },
        topics: {
            title: 'processDefinition.detail.topics.title',
            hint: 'processDefinition.detail.topics.hint',
            serviceCount: 'processDefinition.detail.topics.serviceCount',
            onlineCount: 'processDefinition.detail.topics.onlineCount',
            warningNoOnline: 'processDefinition.detail.topics.warningNoOnline',
            errorNoPermission: 'processDefinition.detail.topics.errorNoPermission',
            noServiceTask: 'processDefinition.detail.topics.noServiceTask',
        },
    },

    // ============ MODAL (Detail) ============
    modal: {
        editMetadata: {
            title: 'processDefinition.modal.editMetadata.title',
            description: 'processDefinition.modal.editMetadata.description',
            descriptionPlaceholder: 'processDefinition.modal.editMetadata.descriptionPlaceholder',
            tags: 'processDefinition.modal.editMetadata.tags',
            tagsPlaceholder: 'processDefinition.modal.editMetadata.tagsPlaceholder',
        },
        changeOwner: {
            title: 'processDefinition.modal.changeOwner.title',
            newTeam: 'processDefinition.modal.changeOwner.newTeam',
            selectTeam: 'processDefinition.modal.changeOwner.selectTeam',
        },
        diff: {
            title: 'processDefinition.modal.diff.title',
            fromVersion: 'processDefinition.modal.diff.fromVersion',
            toVersion: 'processDefinition.modal.diff.toVersion',
            compareButton: 'processDefinition.modal.diff.compareButton',
            calculating: 'processDefinition.modal.diff.calculating',
            added: 'processDefinition.modal.diff.added',
            removed: 'processDefinition.modal.diff.removed',
            modified: 'processDefinition.modal.diff.modified',
            noDiff: 'processDefinition.modal.diff.noDiff',
        },
        migrate: {
            title: 'processDefinition.modal.migrate.title',
            description: 'processDefinition.modal.migrate.description',
            targetVersion: 'processDefinition.modal.migrate.targetVersion',
            startButton: 'processDefinition.modal.migrate.startButton',
            processing: 'processDefinition.modal.migrate.processing',
        },
        bpmnViewer: {
            title: 'processDefinition.modal.bpmnViewer.title',
        },
    },
} as const;

/**
 * Kiểu tiện ích: extract mọi giá trị leaf (string i18n key) từ registry.
 * Dùng cho function nhận i18n key làm tham số.
 */
export type PdI18nKey =
    | typeof PD_I18N.common.actions[keyof typeof PD_I18N.common.actions]
    | typeof PD_I18N.status[keyof typeof PD_I18N.status]
    | string; // fallback cho các key động