package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.RegisterConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.RegisterConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;
import com.reportplatform.core.consumer.domain.exception.DuplicateConsumerCodeException;
import com.reportplatform.core.consumer.domain.exception.TenantNotActiveForRegistrationException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;
import com.reportplatform.core.consumer.domain.model.WebhookUrl;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;

public final class RegisterConsumerUseCaseImpl implements RegisterConsumerUseCase {

    private final ConsumerRepository repository;
    private final ConsumerEventPublisher publisher;
    private final ApiKeyGenerator keyGenerator;
    private final ApiKeyHasher keyHasher;
    private final WebhookSecretGenerator secretGenerator;
    private final TenantStatusLookupPort tenantStatusLookup;

    public RegisterConsumerUseCaseImpl(ConsumerRepository r, ConsumerEventPublisher p,
                                       ApiKeyGenerator kg, ApiKeyHasher kh,
            WebhookSecretGenerator sg,
            TenantStatusLookupPort tenantStatusLookup) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.keyGenerator = Objects.requireNonNull(kg);
        this.keyHasher = Objects.requireNonNull(kh);
        this.secretGenerator = Objects.requireNonNull(sg);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup, "tenantStatusLookup");
    }

    @Override
    public ConsumerRegisteredView execute(RegisterConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());

        // [S3/G1] Chỉ cho đăng ký khi tenant ACTIVE.
        if (!tenantStatusLookup.isActive(tenantId.value())) {
            throw new TenantNotActiveForRegistrationException(tenantId.value());
        }

        ConsumerCode code = ConsumerCode.of(cmd.consumerCode());
        if (repository.existsByTenantAndCode(tenantId, code)) {
            throw new DuplicateConsumerCodeException(tenantId, code); // Trùng consumerCode → 409
        }

        ApiKeyGenerator.GeneratedApiKey key = keyGenerator.generate();
        var apiKeyHash = keyHasher.hash(key.rawKey());
        var apiKeyPrefix = ApiKeyPrefix.of(key.prefix());

        WebhookUrl webhookUrl = cmd.webhookUrl() == null ? null : WebhookUrl.of(cmd.webhookUrl());
        WebhookSecretHash secretHash = null;
        String rawSecret = null;
        if (webhookUrl != null) {
            WebhookSecretGenerator.GeneratedSecret gs = secretGenerator.generate();
            secretHash = gs.hash();
            rawSecret = gs.rawSecret();
        }

        Consumer consumer = Consumer.register(tenantId, code, cmd.name(), cmd.description(),
                apiKeyHash, apiKeyPrefix, webhookUrl, secretHash);
        Consumer saved = repository.save(consumer);
        publisher.publishAll(saved.pullDomainEvents()); // audit CONSUMER_REGISTERED (S1)
        return new ConsumerRegisteredView(ConsumerViewFactory.of(saved), key.rawKey(), rawSecret);
    }
}
