using System.Text.Json;
using WorkflowPlatform.Sdk.Transport;

namespace WorkflowPlatform.Sdk.Worker;

public sealed class WsMessageSerializer
{
    public string Serialize(object message)
        => JsonSerializer.Serialize(message, JsonDefaults.Options);

    public WsMessage.Incoming Deserialize(string payload)
        => JsonSerializer.Deserialize<WsMessage.Incoming>(payload, JsonDefaults.Options)
           ?? throw new InvalidOperationException("Deserialization returned null");
}