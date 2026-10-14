using System.Text.Json;
using WorkflowPlatform.Sdk.Api.Exceptions;
using WorkflowPlatform.Sdk.Dto.Common;

namespace WorkflowPlatform.Sdk.Transport;

public static class EnvelopeParser
{
    private static readonly HashSet<string> AuthErrorCodes = new(StringComparer.OrdinalIgnoreCase)
    {
        "INVALID_API_KEY", "CREDENTIAL_EXPIRED", "UNAUTHENTICATED",
        "SERVICE_NOT_AUTHORIZED", "ACCESS_DENIED"
    };

    public static T? Parse<T>(HttpResponseMessage response, string? body)
    {
        var status = (int)response.StatusCode;

        // Bypass envelope for raw string responses (e.g. BPMN XML)
        if (typeof(T) == typeof(string))
        {
            if (status >= 400)
                throw new PlatformException(status, "ERROR_RESPONSE", body ?? string.Empty);
            return (T)(object)(body ?? string.Empty);
        }

        ApiResponse<T>? envelope = null;
        try
        {
            if (!string.IsNullOrWhiteSpace(body))
                envelope = JsonSerializer.Deserialize<ApiResponse<T>>(body, JsonDefaults.Options);
        }
        catch (JsonException)
        {
            if (status >= 400)
                throw new PlatformException(status, "MALFORMED_RESPONSE",
                    $"Server returned HTTP {status} with an unparseable body");
            throw;
        }

        if (envelope is null)
        {
            if (status is >= 200 and < 300) return default;
            throw new PlatformException(status, "EMPTY_RESPONSE", "Server returned an empty body");
        }

        var success = envelope.Success || status is >= 200 and < 300;
        if (success) return envelope.Data;

        var code = envelope.Error?.Code ?? "UNKNOWN_ERROR";
        var message = envelope.Error?.Message ?? $"Request failed with HTTP {status}";
        var details = envelope.Error?.Details;

        if (AuthErrorCodes.Contains(code) || status is 401 or 403)
            throw new PlatformAuthException(status, code, message);

        throw new PlatformException(status, code, message, details);
    }
}