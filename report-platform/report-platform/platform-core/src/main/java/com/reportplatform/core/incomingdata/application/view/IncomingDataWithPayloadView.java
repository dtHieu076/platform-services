package com.reportplatform.core.incomingdata.application.view;

/**
 * Trả về payload đầy đủ khi job claim data. Chỉ nội bộ (feature job dùng),
 * không expose ra REST.
 */
public record IncomingDataWithPayloadView(
        IncomingDataView metadata,
        String payloadJson
) {}
