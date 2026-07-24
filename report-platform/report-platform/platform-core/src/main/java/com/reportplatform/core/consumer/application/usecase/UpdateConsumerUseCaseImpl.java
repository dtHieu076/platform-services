package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.command.UpdateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.UpdateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.Consumer;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;
import com.reportplatform.core.consumer.domain.model.WebhookUrl;

import java.util.Objects;

/**
 * Note: nếu update webhookUrl từ NULL → non-null, hệ thống tự sinh secret mới
 * (client sẽ CHỈ nhận được secret qua RotateWebhookSecret sau đó — trade-off
 * bảo mật vs UX; nếu muốn trả secret ngay đây, đổi view kèm rawSecret).
 * Version này KHÔNG trả rawSecret khi update — client phải gọi rotate riêng.
 */
public final class UpdateConsumerUseCaseImpl implements UpdateConsumerUseCase {

    private final ConsumerRepository repository;
    private final WebhookSecretGenerator secretGenerator;

    public UpdateConsumerUseCaseImpl(ConsumerRepository r, WebhookSecretGenerator sg) {
        this.repository = Objects.requireNonNull(r);
        this.secretGenerator = Objects.requireNonNull(sg);
    }

    @Override
    public ConsumerView execute(UpdateConsumerCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConsumerId id = ConsumerId.of(cmd.consumerId());
        Consumer c = repository.findById(id).orElseThrow(() -> new ConsumerNotFoundException(id));

        WebhookUrl newUrl = cmd.webhookUrl() == null ? null : WebhookUrl.of(cmd.webhookUrl());
        WebhookSecretHash newHash = null;
        if (newUrl != null && c.webhookUrl().isEmpty()) {
            // Trước đây chưa có URL → giờ set → phải kèm secret mới.
            newHash = secretGenerator.generate().hash();
        } else if (newUrl != null && c.webhookUrl().isPresent()) {
            // Vẫn có URL — giữ secret cũ.
            newHash = c.webhookSecretHash().orElse(null);
        }
        c.updateProfile(cmd.name(), cmd.description(), newUrl, newHash);
        return ConsumerViewFactory.of(repository.save(c));
    }
}
