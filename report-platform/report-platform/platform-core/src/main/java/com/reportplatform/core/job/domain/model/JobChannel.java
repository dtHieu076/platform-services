package com.reportplatform.core.job.domain.model;

/**
 * Kênh xử lý đã được RESOLVE (khác ChannelDefault của reportdefinition ở chỗ
 * ChannelDefault có AUTO; JobChannel chỉ SYNC hoặc ASYNC — AUTO đã được
 * ChannelDecisionPolicy giải xong).
 */
public enum JobChannel {
    SYNC,
    ASYNC
}
