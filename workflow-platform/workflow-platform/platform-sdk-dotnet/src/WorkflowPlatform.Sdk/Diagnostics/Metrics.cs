using System.Diagnostics.Metrics;

namespace WorkflowPlatform.Sdk.Diagnostics;

public static class Metrics
{
    public const string MeterName = "WorkflowPlatform.Sdk";

    private static readonly Meter _meter = new(MeterName);

    public static readonly Counter<long> JobsProcessed = _meter.CreateCounter<long>(
        "workflow_sdk_jobs_processed_total",
        description: "Total jobs processed by the SDK worker");

    public static readonly Counter<long> JobsFailed = _meter.CreateCounter<long>(
        "workflow_sdk_jobs_failed_total",
        description: "Total jobs that failed (technical failure)");

    public static readonly Counter<long> BpmnErrors = _meter.CreateCounter<long>(
        "workflow_sdk_bpmn_errors_total",
        description: "Total BPMN errors thrown by handlers");

    public static readonly Histogram<double> HandlerDuration = _meter.CreateHistogram<double>(
        "workflow_sdk_handler_duration_seconds",
        unit: "s",
        description: "Handler execution duration in seconds");

    public static readonly Counter<long> HttpRetries = _meter.CreateCounter<long>(
        "workflow_sdk_http_retries_total",
        description: "Total HTTP retry attempts");

    public static readonly Counter<long> WsReconnects = _meter.CreateCounter<long>(
        "workflow_sdk_ws_reconnects_total",
        description: "Total WebSocket reconnection attempts");
}