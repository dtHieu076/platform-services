using System.Text.Json.Serialization;

namespace WorkflowPlatform.Sdk.Dto.Common;

public sealed class ApiResponse<T>
{
    [JsonPropertyName("success")] public bool Success { get; set; }
    [JsonPropertyName("data")] public T? Data { get; set; }
    [JsonPropertyName("error")] public ErrorDetail? Error { get; set; }
    [JsonPropertyName("meta")] public ResponseMeta? Meta { get; set; }
}

public sealed class ErrorDetail
{
    [JsonPropertyName("code")] public string? Code { get; set; }
    [JsonPropertyName("message")] public string? Message { get; set; }
    [JsonPropertyName("details")] public List<object?>? Details { get; set; }
}

public sealed class ResponseMeta
{
    [JsonPropertyName("requestId")] public string? RequestId { get; set; }
    [JsonPropertyName("timestamp")] public DateTimeOffset? Timestamp { get; set; }
}