package com.yourplatform.core.infrastructure.sync;

import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;

/**
 * Cấu hình riêng cho Sync Consumer (đã sử dụng cấu hình mặc định từ
 * KafkaConfig).
 * Đánh dấu @EnableKafka để kích hoạt @KafkaListener trong ZeebeRecordListener.
 */
@Configuration
@EnableKafka
public class SyncConsumerConfig {
}