namespace WorkflowPlatform.Sdk.Transport;

public sealed class CorrelationDelegatingHandler : DelegatingHandler
{
    protected override Task<HttpResponseMessage> SendAsync(
        HttpRequestMessage request, CancellationToken cancellationToken)
    {
        if (!request.Headers.Contains(CorrelationContext.HeaderName))
        {
            var cid = CorrelationContext.Current ?? Guid.NewGuid().ToString();
            request.Headers.TryAddWithoutValidation(CorrelationContext.HeaderName, cid);
        }
        return base.SendAsync(request, cancellationToken);
    }
}