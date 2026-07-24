package com.reportplatform.core.reportdefinition.domain.model;

/**
 * Channel default khi consumer submit report mà không chỉ định:
 *   SYNC  — luôn xử lý đồng bộ, trả file trực tiếp
 *   ASYNC — luôn xử lý bất đồng bộ, publish qua Kafka
 *   AUTO  — job service quyết định dựa trên TemplateComplexity + threshold
 */
public enum ChannelDefault {
    SYNC,
    ASYNC,
    AUTO
}
