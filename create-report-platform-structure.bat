@echo off
setlocal EnableExtensions EnableDelayedExpansion

REM =====================================================================
REM  Report Platform - project scaffold generator
REM  Tao toan bo cay thu muc + file rong (0 byte) theo PROJECT_STRUCTURE.md
REM  An toan khi chay lai nhieu lan: khong ghi de file da co noi dung.
REM =====================================================================

set "ROOT=C:\Users\Public\DAIHOC\platform-services\report-platform"

if not exist "%ROOT%" (
    echo [INFO] Khong tim thay "%ROOT%", dang tao moi...
    mkdir "%ROOT%"
)

cd /d "%ROOT%" || (
    echo [ERROR] Khong the cd vao "%ROOT%"
    pause
    exit /b 1
)

echo [INFO] Dang tao thu muc tai: %CD%
echo.

REM ---------------------------------------------------------------------
REM 1) DANH SACH THU MUC (mkdir tu dong tao luon cac thu muc cha)
REM ---------------------------------------------------------------------
for %%D in (
    "platform-core\src\main\java\com\reportplatform\core"
    "platform-core\src\main\java\com\reportplatform\core\tenant\dto"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto"
    "platform-core\src\main\java\com\reportplatform\core\consumer\dto"
    "platform-core\src\main\java\com\reportplatform\core\template\dto"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\dto"
    "platform-core\src\main\java\com\reportplatform\core\incomingdata"
    "platform-core\src\main\java\com\reportplatform\core\job\client\dto"
    "platform-core\src\main\java\com\reportplatform\core\job\dto"
    "platform-core\src\main\java\com\reportplatform\core\auditlog\dto"
    "platform-core\src\main\java\com\reportplatform\core\admin\dto"
    "platform-core\src\main\java\com\reportplatform\core\platformconfig"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\kafka\events"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\redis"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\storage"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\jasper"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\http"
    "platform-core\src\main\java\com\reportplatform\core\common\exception"
    "platform-core\src\main\java\com\reportplatform\core\common\response"
    "platform-core\src\main\java\com\reportplatform\core\common\base"
    "platform-core\src\main\resources\db\migration"
    "platform-core\src\test\java\com\reportplatform\core\tenant"
    "platform-core\src\test\java\com\reportplatform\core\job"
    "platform-core\src\test\java\com\reportplatform\core\provider"
    "platform-sdk\src\main\java\com\reportplatform\sdk\config"
    "platform-sdk\src\main\java\com\reportplatform\sdk\domain"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\request"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response"
    "platform-sdk\src\main\java\com\reportplatform\sdk\exception"
    "platform-sdk\src\main\java\com\reportplatform\sdk\internal"
    "platform-sdk-spring\src\main\java\com\reportplatform\sdk\spring"
    "platform-sdk-spring\src\main\resources\META-INF\spring"
) do (
    if not exist "%%~D" (
        mkdir "%%~D"
        echo   [DIR ]  %%~D
    )
)

echo.
echo [INFO] Dang tao file rong (placeholder)...
echo.

REM ---------------------------------------------------------------------
REM 2) DANH SACH FILE (rong - 0 byte). Khong ghi de neu file da ton tai.
REM ---------------------------------------------------------------------
for %%F in (
    "pom.xml"
    "ARCHITECTURE.md"
    "PROJECT_STRUCTURE.md"
    "repomix.core-feature.json"
    "repomix.infra.json"
    "repomix.sdk.json"
    "repomix.full.json"

    "platform-core\pom.xml"
    "platform-core\src\main\java\com\reportplatform\core\PlatformCoreApplication.java"

    "platform-core\src\main\java\com\reportplatform\core\tenant\TenantController.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\TenantService.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\TenantRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\TenantEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\dto\CreateTenantRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\dto\UpdateTenantStatusRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\tenant\dto\TenantResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\provider\ProviderAdminController.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\ProviderDataController.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\ProviderService.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\ProviderRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\ProviderRegistrationEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto\RegisterProviderRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto\ProviderRegistrationResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto\ApiKeyIssuedResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto\PushDataRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\provider\dto\PushDataResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerAdminController.java"
    "platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerService.java"
    "platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerRegistrationEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\consumer\dto\RegisterConsumerRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\consumer\dto\ConsumerRegistrationResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\template\TemplateController.java"
    "platform-core\src\main\java\com\reportplatform\core\template\TemplateService.java"
    "platform-core\src\main\java\com\reportplatform\core\template\TemplateRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\template\ReportTemplateEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\template\dto\TemplateResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\template\dto\TestRenderRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\template\dto\TestRenderResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionController.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionService.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\VersioningRuleService.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionVersionRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionVersionEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\CreateReportDefinitionRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\ReportDefinitionResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\ReportDefinitionVersionResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\PublishVersionResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionController.java"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionService.java"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\ReportSharePermissionEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\dto\GrantSharePermissionRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\sharepermission\dto\SharePermissionResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataService.java"
    "platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataCleanupScheduler.java"
    "platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataEntity.java"

    "platform-core\src\main\java\com\reportplatform\core\job\JobController.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobAdminController.java"
    "platform-core\src\main\java\com\reportplatform\core\job\DeadLetterController.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobQueryService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\ChannelDecisionService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\DataResolutionService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\RenderService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\RetryService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobRetryScheduler.java"
    "platform-core\src\main\java\com\reportplatform\core\job\DeadLetterService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\WebhookDeliveryService.java"
    "platform-core\src\main\java\com\reportplatform\core\job\AsyncJobDispatcher.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobAsyncConsumer.java"
    "platform-core\src\main\java\com\reportplatform\core\job\ResultCleanupScheduler.java"
    "platform-core\src\main\java\com\reportplatform\core\job\client\PullCallbackClient.java"
    "platform-core\src\main\java\com\reportplatform\core\job\client\dto\PullCallbackRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\job\client\dto\PullCallbackResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\ReportJobEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobStatusHistoryEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\job\RetryAttemptEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\job\DeadLetterRecordEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\job\ReportResultEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\job\JobStatusHistoryRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\job\RetryAttemptRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\job\DeadLetterRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\job\ReportResultRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\GenerateReportRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\DeliveryPreference.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\GenerateReportResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\JobStatusResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\JobSummaryResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\CancelJobResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\DownloadUrlResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\ForceCancelJobRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\DeadLetterSummaryResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\RetryDeadLetterResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\DiscardDeadLetterRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\job\dto\DiscardDeadLetterResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogController.java"
    "platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogService.java"
    "platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\auditlog\dto\AuditLogResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\admin\AdminAuthController.java"
    "platform-core\src\main\java\com\reportplatform\core\admin\AdminUserService.java"
    "platform-core\src\main\java\com\reportplatform\core\admin\AdminUserRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\admin\AdminUserEntity.java"
    "platform-core\src\main\java\com\reportplatform\core\admin\dto\AdminLoginRequest.java"
    "platform-core\src\main\java\com\reportplatform\core\admin\dto\AdminLoginResponse.java"

    "platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigService.java"
    "platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigRepository.java"
    "platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigEntity.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\kafka\KafkaConfig.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\kafka\KafkaProducerService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\kafka\events\ReportJobCreatedEvent.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\kafka\events\ReportJobCompletedEvent.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\redis\RedisConfig.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\redis\CacheService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\redis\QuotaService.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\storage\StorageConfig.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\storage\StorageService.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\jasper\JasperCompileService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\jasper\JasperFillService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\jasper\JasperExportService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\jasper\JasperCacheService.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\SecurityConfig.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\JwtTokenProvider.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\AdminJwtAuthFilter.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\ApiKeyAuthFilter.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\HashService.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\ApiKeyGenerator.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\AuthenticatedTenant.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\AuthenticatedAdmin.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\RequireRole.java"
    "platform-core\src\main\java\com\reportplatform\core\infrastructure\security\RoleCheckAspect.java"

    "platform-core\src\main\java\com\reportplatform\core\infrastructure\http\HttpClientConfig.java"

    "platform-core\src\main\java\com\reportplatform\core\common\exception\BusinessException.java"
    "platform-core\src\main\java\com\reportplatform\core\common\exception\GlobalExceptionHandler.java"
    "platform-core\src\main\java\com\reportplatform\core\common\response\ApiResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\common\response\ErrorResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\common\response\PageResponse.java"
    "platform-core\src\main\java\com\reportplatform\core\common\base\BaseEntity.java"

    "platform-core\src\main\resources\application.yml"
    "platform-core\src\main\resources\application-local.yml"
    "platform-core\src\main\resources\application-prod.yml"
    "platform-core\src\main\resources\db\migration\V1__create_tenant.sql"
    "platform-core\src\main\resources\db\migration\V2__create_provider_registration.sql"
    "platform-core\src\main\resources\db\migration\V3__create_consumer_registration.sql"
    "platform-core\src\main\resources\db\migration\V4__create_report_template.sql"
    "platform-core\src\main\resources\db\migration\V5__create_report_definition.sql"
    "platform-core\src\main\resources\db\migration\V6__create_report_definition_version.sql"
    "platform-core\src\main\resources\db\migration\V7__create_report_share_permission.sql"
    "platform-core\src\main\resources\db\migration\V8__create_incoming_data.sql"
    "platform-core\src\main\resources\db\migration\V9__create_report_job.sql"
    "platform-core\src\main\resources\db\migration\V10__create_job_status_history.sql"
    "platform-core\src\main\resources\db\migration\V11__create_retry_attempt.sql"
    "platform-core\src\main\resources\db\migration\V12__create_dead_letter_record.sql"
    "platform-core\src\main\resources\db\migration\V13__create_report_result.sql"
    "platform-core\src\main\resources\db\migration\V14__create_audit_log.sql"
    "platform-core\src\main\resources\db\migration\V15__create_admin_user.sql"
    "platform-core\src\main\resources\db\migration\V16__create_platform_config.sql"

    "platform-core\src\test\java\com\reportplatform\core\tenant\TenantServiceTest.java"
    "platform-core\src\test\java\com\reportplatform\core\job\ChannelDecisionServiceTest.java"
    "platform-core\src\test\java\com\reportplatform\core\job\JobServiceTest.java"
    "platform-core\src\test\java\com\reportplatform\core\job\JobControllerIntegrationTest.java"
    "platform-core\src\test\java\com\reportplatform\core\provider\ProviderDataControllerIntegrationTest.java"

    "platform-sdk\pom.xml"
    "platform-sdk\src\main\java\com\reportplatform\sdk\PlatformClient.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\config\PlatformConfig.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\config\RetryPolicy.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\domain\ReportOperations.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\domain\ProviderOperations.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\request\GenerateReportRequest.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\request\DeliveryPreference.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\request\PushDataRequest.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\GenerateReportResponse.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\JobStatusResponse.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\CancelJobResponse.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\DownloadUrlResponse.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\PushDataResponse.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\model\response\ReportResult.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\exception\PlatformException.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\exception\PlatformAuthException.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\internal\HttpClient.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\internal\RequestBuilder.java"
    "platform-sdk\src\main\java\com\reportplatform\sdk\internal\JsonMapper.java"

    "platform-sdk-spring\pom.xml"
    "platform-sdk-spring\src\main\java\com\reportplatform\sdk\spring\PlatformProperties.java"
    "platform-sdk-spring\src\main\java\com\reportplatform\sdk\spring\PlatformAutoConfiguration.java"
    "platform-sdk-spring\src\main\resources\META-INF\spring\org.springframework.boot.autoconfigure.AutoConfiguration.imports"
) do (
    if not exist "%%~F" (
        type nul > "%%~F"
        echo   [FILE]  %%~F
    ) else (
        echo   [SKIP]  %%~F  (da ton tai, khong ghi de)
    )
)

echo.
echo =====================================================================
echo  HOAN TAT. Cay thu muc da duoc tao tai:
echo  %ROOT%
echo =====================================================================
echo.
pause
endlocal
