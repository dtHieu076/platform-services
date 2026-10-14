using Microsoft.Extensions.Logging;

namespace WorkflowPlatform.Sdk.Transport.Retry;

public sealed class RetryDelegatingHandler : DelegatingHandler
{
    private static readonly HashSet<int> RetryableStatusCodes = new() { 429, 500, 502, 503, 504 };

    private readonly RetryPolicy _policy;
    private readonly ILogger<RetryDelegatingHandler>? _logger;

    public RetryDelegatingHandler(RetryPolicy policy, ILogger<RetryDelegatingHandler>? logger = null)
    {
        _policy = policy;
        _logger = logger;
    }

    protected override async Task<HttpResponseMessage> SendAsync(
        HttpRequestMessage request, CancellationToken cancellationToken)
    {
        HttpResponseMessage? response = null;
        Exception? lastEx = null;

        for (var attempt = 1; attempt <= _policy.MaxAttempts; attempt++)
        {
            var req = attempt == 1
                ? request
                : await CloneRequestAsync(request, cancellationToken);

            try
            {
                response = await base.SendAsync(req, cancellationToken);
                if (!RetryableStatusCodes.Contains((int)response.StatusCode))
                    return response;
                if (attempt == _policy.MaxAttempts)
                    return response;

                response.Dispose();
                response = null;
            }
            catch (HttpRequestException ex)
            {
                lastEx = ex;
                if (attempt == _policy.MaxAttempts) throw;
            }

            var backoff = _policy.NextBackoff(attempt + 1);
            _logger?.LogWarning(
                "HTTP retry {Attempt}/{Max} for {Method} {Uri} in {Backoff}ms",
                attempt, _policy.MaxAttempts, request.Method, request.RequestUri,
                backoff.TotalMilliseconds);

            await Task.Delay(backoff, cancellationToken);
        }

        if (response is not null) return response;
        if (lastEx is not null) throw lastEx;
        throw new InvalidOperationException("Retry loop exited without result");
    }

    private static async Task<HttpRequestMessage> CloneRequestAsync(
        HttpRequestMessage request, CancellationToken ct)
    {
        var clone = new HttpRequestMessage(request.Method, request.RequestUri)
        {
            Version = request.Version,
            VersionPolicy = request.VersionPolicy,
        };

        foreach (var header in request.Headers)
            clone.Headers.TryAddWithoutValidation(header.Key, header.Value);

        if (request.Content is not null)
        {
            var bytes = await request.Content.ReadAsByteArrayAsync(ct);
            clone.Content = new ByteArrayContent(bytes);
            foreach (var header in request.Content.Headers)
                clone.Content.Headers.TryAddWithoutValidation(header.Key, header.Value);
        }

        return clone;
    }
}