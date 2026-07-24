package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

// Topic được tham chiếu bởi 1 BPMN process definition
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferencedTopicResponse {
    private UUID topicId;
    private String topicName;
    private Integer serviceCount; // số service đang được phép xử lý topic này
    private Integer onlineServiceCount; // số service đang online
    private Instant firstSeenAt; // topic được tạo lần đầu khi nào
}