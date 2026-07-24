package com.workflowplatform.core.common.event;

/**
 * Giao diện trừu tượng hóa việc phát sự kiện nghiệp vụ,
 * giúp tách biệt hoàn toàn mã nguồn nghiệp vụ khỏi hạ tầng Spring Core.
 */
public interface EventPublisher {

    /**
     * Phát một sự kiện nghiệp vụ đến toàn bộ các thực thể lắng nghe trong hệ thống.
     *
     * @param event sự kiện nghiệp vụ cần phát
     */
    void publish(DomainEvent event);
}
