using System.Text.Json.Serialization;

namespace WorkflowPlatform.Sdk.Worker;

public static class WsMessage
{
    // ============= OUTGOING (Worker → Core) =============
    public sealed record Register(
        string Type, string WorkerId, IReadOnlyList<string> Topics,
        int MaxJobsActive, long JobTimeoutMs,
        IReadOnlyDictionary<string, object?> Metadata)
    {
        public static Register Of(string workerId, IReadOnlyList<string> topics,
            int maxJobs, long timeoutMs, IReadOnlyDictionary<string, object?> metadata)
            => new("register", workerId, topics, maxJobs, timeoutMs, metadata);
    }

    public sealed record Capacity(string Type, int AvailableSlots)
    {
        public static Capacity Of(int slots) => new("capacity", slots);
    }

    public sealed record Complete(string Type, long JobKey, IReadOnlyDictionary<string, object?> Variables)
    {
        public static Complete Of(long jobKey, IReadOnlyDictionary<string, object?> vars)
            => new("complete", jobKey, vars);
    }

    public sealed record Fail(
        string Type, long JobKey, string ErrorMessage,
        string? ErrorDetails, long? RetryBackoffMs)
    {
        public static Fail Of(long jobKey, string msg, string? details, long? backoffMs)
            => new("fail", jobKey, msg, details, backoffMs);
    }

    public sealed record BpmnError(
        string Type, long JobKey, string ErrorCode, string ErrorMessage,
        IReadOnlyDictionary<string, object?> Variables)
    {
        public static BpmnError Of(long jobKey, string code, string msg,
            IReadOnlyDictionary<string, object?> vars)
            => new("bpmn-error", jobKey, code, msg, vars);
    }

    public sealed record Heartbeat(string Type, IReadOnlyList<long> ActiveJobKeys)
    {
        public static Heartbeat Of(IReadOnlyList<long> keys) => new("heartbeat", keys);
    }

    public sealed record Deregister(string Type, string Reason)
    {
        public static Deregister Of(string reason) => new("deregister", reason);
    }

    public sealed record Pong(string Type)
    {
        public static Pong Of() => new("pong");
    }

    // ============= INCOMING (Core → Worker) =============
    [JsonPolymorphic(TypeDiscriminatorPropertyName = "type")]
    [JsonDerivedType(typeof(Registered), "registered")]
    [JsonDerivedType(typeof(IncomingJob), "job")]
    [JsonDerivedType(typeof(Ping), "ping")]
    [JsonDerivedType(typeof(Shutdown), "shutdown")]
    [JsonDerivedType(typeof(ReRegisterRequired), "re-register-required")]
    public abstract record Incoming;

    public sealed record Registered(
        string SessionId, IReadOnlyList<string> GrantedTopics,
        IReadOnlyList<RejectedTopic> RejectedTopics, DateTimeOffset ServerTime) : Incoming;

    public sealed record RejectedTopic(string TopicName, string Reason);

    public sealed record IncomingJob(
        long JobKey, string TopicName, string? ProcessInstanceId, string? ProcessKey,
        string? ElementId, string? ElementName, long? ElementInstanceKey,
        IReadOnlyDictionary<string, object?> Variables,
        DateTimeOffset? Deadline, int? RetryCount) : Incoming;

    public sealed record Ping : Incoming;

    public sealed record Shutdown(string Reason, long GracePeriodMs) : Incoming;

    public sealed record ReRegisterRequired(string Reason) : Incoming;
}