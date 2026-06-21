# Report Platform — Project Structure

Mapping nguồn: `03-report-platform-database-spec.md` (16 bảng) +
`04-report-platform-api-spec-admin.md` (API-A01..A15) +
`04-report-platform-api-spec-integration.md` (API-C01..C04, API-P01..P02).

```
report-platform/
├── pom.xml                                          # root aggregator, packaging=pom
│
├── platform-core/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/reportplatform/core/
│       │   │   ├── PlatformCoreApplication.java
│       │   │   │
│       │   │   ├── tenant/                          # 3.1 tenant | API-A01, A02
│       │   │   │   ├── TenantController.java
│       │   │   │   ├── TenantService.java
│       │   │   │   ├── TenantRepository.java
│       │   │   │   ├── TenantEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── CreateTenantRequest.java
│       │   │   │       ├── UpdateTenantStatusRequest.java
│       │   │   │       └── TenantResponse.java
│       │   │   │
│       │   │   ├── provider/                        # 3.2 provider_registration | API-A03(provider), A04(provider), P01
│       │   │   │   ├── ProviderAdminController.java  # register / regenerate-key (admin)
│       │   │   │   ├── ProviderDataController.java   # POST /api/v1/provider/data (push)
│       │   │   │   ├── ProviderService.java
│       │   │   │   ├── ProviderRepository.java
│       │   │   │   ├── ProviderRegistrationEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── RegisterProviderRequest.java
│       │   │   │       ├── ProviderRegistrationResponse.java
│       │   │   │       ├── ApiKeyIssuedResponse.java     # { apiKey, apiKeyPrefix } - tái dùng cho regenerate
│       │   │   │       ├── PushDataRequest.java
│       │   │   │       └── PushDataResponse.java
│       │   │   │
│       │   │   ├── consumer/                        # 3.3 consumer_registration | API-A03(consumer), A04(consumer)
│       │   │   │   ├── ConsumerAdminController.java
│       │   │   │   ├── ConsumerService.java
│       │   │   │   ├── ConsumerRepository.java
│       │   │   │   ├── ConsumerRegistrationEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── RegisterConsumerRequest.java
│       │   │   │       └── ConsumerRegistrationResponse.java
│       │   │   │
│       │   │   ├── template/                        # 3.4 report_template | API-A05, A06
│       │   │   │   ├── TemplateController.java
│       │   │   │   ├── TemplateService.java
│       │   │   │   ├── TemplateRepository.java
│       │   │   │   ├── ReportTemplateEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── TemplateResponse.java
│       │   │   │       ├── TestRenderRequest.java
│       │   │   │       └── TestRenderResponse.java
│       │   │   │
│       │   │   ├── reportdefinition/                 # 3.5/3.6 report_definition(_version) | API-A07, A08
│       │   │   │   ├── ReportDefinitionController.java
│       │   │   │   ├── ReportDefinitionService.java
│       │   │   │   ├── VersioningRuleService.java     # UC-CORE-07 validateBump
│       │   │   │   ├── ReportDefinitionRepository.java
│       │   │   │   ├── ReportDefinitionVersionRepository.java
│       │   │   │   ├── ReportDefinitionEntity.java
│       │   │   │   ├── ReportDefinitionVersionEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── CreateReportDefinitionRequest.java
│       │   │   │       ├── ReportDefinitionResponse.java
│       │   │   │       ├── ReportDefinitionVersionResponse.java
│       │   │   │       └── PublishVersionResponse.java
│       │   │   │
│       │   │   ├── sharepermission/                  # 3.7 report_share_permission | API-A14
│       │   │   │   ├── SharePermissionController.java
│       │   │   │   ├── SharePermissionService.java    # exposes checkCrossTenantAccess() cho job feature
│       │   │   │   ├── SharePermissionRepository.java
│       │   │   │   ├── ReportSharePermissionEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── GrantSharePermissionRequest.java
│       │   │   │       └── SharePermissionResponse.java
│       │   │   │
│       │   │   ├── incomingdata/                     # 3.8 incoming_data | API-P01 (storage side)
│       │   │   │   ├── IncomingDataService.java       # save + findWaitingByCorrelationId + markResolved
│       │   │   │   ├── IncomingDataRepository.java
│       │   │   │   ├── IncomingDataCleanupScheduler.java  # xoá claimed/expired theo TTL
│       │   │   │   └── IncomingDataEntity.java
│       │   │   │
│       │   │   ├── job/                              # 3.9-3.13 report_job & vệ tinh | API-C01..C04, A09, A10, A11..A13
│       │   │   │   ├── JobController.java             # Consumer-facing: C01 generate, C02 status, C03 cancel, C04 download-url
│       │   │   │   ├── JobAdminController.java        # Admin: A09 list, A10 force-cancel
│       │   │   │   ├── DeadLetterController.java      # Admin: A11 list, A12 retry, A13 discard
│       │   │   │   ├── JobService.java                # createJob, transitionStatus, cancelJob
│       │   │   │   ├── JobQueryService.java           # filter/paginate cho dashboard A09
│       │   │   │   ├── ChannelDecisionService.java    # AUTO -> HTTP|KAFKA, 5 tín hiệu ưu tiên
│       │   │   │   ├── DataResolutionService.java     # resolve() : push-claim hoặc trigger pull
│       │   │   │   ├── RenderService.java              # orchestrate Jasper compile/fill/export (infra.jasper)
│       │   │   │   ├── RetryService.java               # scheduleRetry, backoff calc (UC-CORE-05)
│       │   │   │   ├── JobRetryScheduler.java          # @Scheduled poll AWAITING_RETRY theo next_retry_at
│       │   │   │   ├── DeadLetterService.java          # move-to-DLQ, retry-from-DLQ, discard
│       │   │   │   ├── WebhookDeliveryService.java     # gọi deliveryPreference.webhookUrl khi job xong (async)
│       │   │   │   ├── AsyncJobDispatcher.java         # submit()/resume() -> publish Kafka event
│       │   │   │   ├── JobAsyncConsumer.java           # @KafkaListener xử lý job nền (channel=KAFKA)
│       │   │   │   ├── ResultCleanupScheduler.java     # UC-D08: expire report_result theo ttl_expires_at
│       │   │   │   ├── client/
│       │   │   │   │   ├── PullCallbackClient.java     # gọi POST {callbackUrl} (API-P02 contract, phía Platform)
│       │   │   │   │   └── dto/
│       │   │   │   │       ├── PullCallbackRequest.java   # envelope + payload
│       │   │   │   │       └── PullCallbackResponse.java  # status/data hoặc status/errorCode
│       │   │   │   ├── ReportJobEntity.java
│       │   │   │   ├── JobStatusHistoryEntity.java
│       │   │   │   ├── RetryAttemptEntity.java
│       │   │   │   ├── DeadLetterRecordEntity.java
│       │   │   │   ├── ReportResultEntity.java
│       │   │   │   ├── JobStatusHistoryRepository.java
│       │   │   │   ├── RetryAttemptRepository.java
│       │   │   │   ├── DeadLetterRepository.java
│       │   │   │   ├── ReportResultRepository.java
│       │   │   │   └── dto/
│       │   │   │       ├── GenerateReportRequest.java
│       │   │   │       ├── DeliveryPreference.java
│       │   │   │       ├── GenerateReportResponse.java    # union sync(result)/async(statusCheckUrl)
│       │   │   │       ├── JobStatusResponse.java
│       │   │   │       ├── JobSummaryResponse.java        # dùng cho A09 list
│       │   │   │       ├── CancelJobResponse.java
│       │   │   │       ├── DownloadUrlResponse.java
│       │   │   │       ├── ForceCancelJobRequest.java
│       │   │   │       ├── DeadLetterSummaryResponse.java
│       │   │   │       ├── RetryDeadLetterResponse.java
│       │   │   │       ├── DiscardDeadLetterRequest.java
│       │   │   │       └── DiscardDeadLetterResponse.java
│       │   │   │
│       │   │   ├── auditlog/                         # 3.14 audit_log | API-A15
│       │   │   │   ├── AuditLogController.java
│       │   │   │   ├── AuditLogService.java           # record(actor, action, target, detail) - gọi từ mọi feature khác
│       │   │   │   ├── AuditLogRepository.java
│       │   │   │   ├── AuditLogEntity.java
│       │   │   │   └── dto/
│       │   │   │       └── AuditLogResponse.java
│       │   │   │
│       │   │   ├── admin/                            # 3.15 admin_user | login (nền tảng cho Bearer adminJwt)
│       │   │   │   ├── AdminAuthController.java       # POST /api/v1/admin/auth/login
│       │   │   │   ├── AdminUserService.java
│       │   │   │   ├── AdminUserRepository.java
│       │   │   │   ├── AdminUserEntity.java
│       │   │   │   └── dto/
│       │   │   │       ├── AdminLoginRequest.java
│       │   │   │       └── AdminLoginResponse.java
│       │   │   │
│       │   │   ├── platformconfig/                   # 3.16 platform_config (global + per-tenant override)
│       │   │   │   ├── PlatformConfigService.java     # getValue(key, tenantId) với fallback global
│       │   │   │   ├── PlatformConfigRepository.java
│       │   │   │   └── PlatformConfigEntity.java
│       │   │   │
│       │   │   ├── infrastructure/
│       │   │   │   ├── kafka/
│       │   │   │   │   ├── KafkaConfig.java
│       │   │   │   │   ├── KafkaProducerService.java
│       │   │   │   │   └── events/
│       │   │   │   │       ├── ReportJobCreatedEvent.java
│       │   │   │   │       └── ReportJobCompletedEvent.java
│       │   │   │   ├── redis/
│       │   │   │   │   ├── RedisConfig.java
│       │   │   │   │   ├── CacheService.java          # get/set/incr/expire generic
│       │   │   │   │   └── QuotaService.java          # token-bucket trên Redis cho UC-CORE-09
│       │   │   │   ├── storage/
│       │   │   │   │   ├── StorageConfig.java         # S3-compatible client bean
│       │   │   │   │   └── StorageService.java        # upload/uploadTemp/presign/cleanupTempFiles
│       │   │   │   ├── jasper/
│       │   │   │   │   ├── JasperCompileService.java  # compile .jrxml, dùng compiled_cache_key
│       │   │   │   │   ├── JasperFillService.java
│       │   │   │   │   ├── JasperExportService.java   # export PDF/XLSX/HTML
│       │   │   │   │   └── JasperCacheService.java    # cache .jasper theo jrxml_checksum
│       │   │   │   ├── security/
│       │   │   │   │   ├── SecurityConfig.java        # 2 filter chain: AdminJwt vs ApiKey
│       │   │   │   │   ├── JwtTokenProvider.java
│       │   │   │   │   ├── AdminJwtAuthFilter.java
│       │   │   │   │   ├── ApiKeyAuthFilter.java      # resolve Provider/Consumer theo prefix path
│       │   │   │   │   ├── HashService.java           # hash api key (bcrypt/SHA-256)
│       │   │   │   │   ├── ApiKeyGenerator.java
│       │   │   │   │   ├── AuthenticatedTenant.java   # request-scoped principal (provider/consumer)
│       │   │   │   │   ├── AuthenticatedAdmin.java
│       │   │   │   │   ├── RequireRole.java           # @RequireRole(min = SUPER_ADMIN)
│       │   │   │   │   └── RoleCheckAspect.java
│       │   │   │   └── http/
│       │   │   │       └── HttpClientConfig.java      # RestClient bean dùng cho pull-callback & webhook
│       │   │   │
│       │   │   └── common/
│       │   │       ├── exception/
│       │   │       │   ├── BusinessException.java     # errorCode, message, httpStatus
│       │   │       │   └── GlobalExceptionHandler.java
│       │   │       ├── response/
│       │   │       │   ├── ApiResponse.java           # wrapper dùng nội bộ/health-check (xem ARCHITECTURE.md)
│       │   │       │   ├── ErrorResponse.java         # { errorCode, message, details } - khớp spec lỗi
│       │   │       │   └── PageResponse.java          # { items, page, pageSize, totalItems }
│       │   │       └── base/
│       │   │           └── BaseEntity.java            # id (UUID), createdAt, updatedAt
│       │   │
│       │   └── resources/
│       │       ├── application.properties
│       │       ├── application-local.properties
│       │       ├── application-prod.properties
│       │       └── db/migration/                      # Flyway, đánh số theo thứ tự bảng trong spec §3
│       │           ├── V1__create_tenant.sql
│       │           ├── V2__create_provider_registration.sql
│       │           ├── V3__create_consumer_registration.sql
│       │           ├── V4__create_report_template.sql
│       │           ├── V5__create_report_definition.sql
│       │           ├── V6__create_report_definition_version.sql
│       │           ├── V7__create_report_share_permission.sql
│       │           ├── V8__create_incoming_data.sql
│       │           ├── V9__create_report_job.sql
│       │           ├── V10__create_job_status_history.sql
│       │           ├── V11__create_retry_attempt.sql
│       │           ├── V12__create_dead_letter_record.sql
│       │           ├── V13__create_report_result.sql
│       │           ├── V14__create_audit_log.sql
│       │           ├── V15__create_admin_user.sql
│       │           └── V16__create_platform_config.sql
│       │
│       └── test/
│           └── java/com/yourplatform/core/
│               ├── tenant/TenantServiceTest.java
│               ├── job/ChannelDecisionServiceTest.java
│               ├── job/JobServiceTest.java
│               ├── job/JobControllerIntegrationTest.java     # @SpringBootTest + Testcontainers
│               ├── provider/ProviderDataControllerIntegrationTest.java
│               └── ...                                       # 1 test class song song mỗi *Service/*Controller quan trọng
│
├── platform-sdk/
│   ├── pom.xml
│   └── src/main/java/com/reportplatform/sdk/
│       ├── PlatformClient.java                        # entry point: client.report(), client.provider()
│       ├── config/
│       │   ├── PlatformConfig.java                     # url, apiKey, timeout, retryPolicy (builder)
│       │   └── RetryPolicy.java
│       ├── domain/
│       │   ├── ReportOperations.java                   # generate/getStatus/cancel/refreshDownloadUrl
│       │   └── ProviderOperations.java                 # pushData
│       ├── model/
│       │   ├── request/
│       │   │   ├── GenerateReportRequest.java
│       │   │   ├── DeliveryPreference.java
│       │   │   └── PushDataRequest.java
│       │   └── response/
│       │       ├── GenerateReportResponse.java
│       │       ├── JobStatusResponse.java
│       │       ├── CancelJobResponse.java
│       │       ├── DownloadUrlResponse.java
│       │       ├── PushDataResponse.java
│       │       └── ReportResult.java
│       ├── exception/
│       │   ├── PlatformException.java                  # wraps {errorCode, message, details}
│       │   └── PlatformAuthException.java
│       └── internal/
│           ├── HttpClient.java                         # wraps java.net.http.HttpClient, không lộ ra ngoài
│           ├── RequestBuilder.java
│           └── JsonMapper.java                         # jackson-databind wrapper
│
└── platform-sdk-spring/
    ├── pom.xml
    └── src/main/
        ├── java/com/reportplatform/sdk/spring/
        │   ├── PlatformProperties.java                  # @ConfigurationProperties(prefix="platform")
        │   └── PlatformAutoConfiguration.java            # @Configuration, @ConditionalOnMissingBean(PlatformClient.class)
        └── resources/META-INF/spring/
            └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
```

## Ghi chú thiết kế khác với khung mẫu gốc

- **Thêm `infrastructure/storage`, `infrastructure/jasper`, `infrastructure/security`, `infrastructure/http`** bên cạnh `kafka`/`redis` mặc định — bắt buộc bởi spec thật (Object Storage cho template/result, JasperReports compile/fill/export, 2 cơ chế auth song song AdminJwt vs ApiKey, HTTP client gọi ra ngoài cho pull-callback/webhook). Xem chi tiết lý do ở `ARCHITECTURE.md` §4.
- **`incomingdata` và `platformconfig`** là feature không có Controller riêng (không có endpoint Admin/Consumer trực tiếp theo spec) — chỉ Service + Repository, được feature khác (`provider`, `job`) gọi vào.
- **`job` là feature lớn nhất** vì `report_job` là bảng trung tâm (5 bảng vệ tinh: `job_status_history`, `retry_attempt`, `dead_letter_record`, `report_result`, và tham chiếu `incoming_data`) — gom theo nguyên tắc "feature tự chứa", không tách layer.
