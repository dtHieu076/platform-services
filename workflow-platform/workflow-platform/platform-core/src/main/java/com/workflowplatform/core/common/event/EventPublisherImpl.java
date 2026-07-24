package com.workflowplatform.core.common.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Lớp triển khai giao diện EventPublisher, bao bọc trực tiếp
 * cơ chế ApplicationEventPublisher của Spring để truyền tải thông điệp nội bộ.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisherImpl implements EventPublisher {

    private final ApplicationEventPublisher springEventPublisher;

    @Override
    public void publish(DomainEvent event) {
        if (log.isDebugEnabled()) {
            log.debug("Publishing local domain event [{}], envId={}",
                    event.getEventType(), event.getEnvironmentId());
        }
        // Chuyển tiếp sự kiện đến bộ điều phối sự kiện của Spring Core
        springEventPublisher.publishEvent(event);
    }
}
