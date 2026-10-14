using System.Diagnostics;

namespace WorkflowPlatform.Sdk.Diagnostics;

public static class WorkflowPlatformActivitySource
{
    public const string Name = "WorkflowPlatform.Sdk";
    public static readonly ActivitySource Instance = new(Name);

    public static Activity? StartJobHandling(string topic, long jobKey)
    {
        var activity = Instance.StartActivity("job.handle", ActivityKind.Consumer);
        if (activity is null) return null;

        activity.SetTag("messaging.system", "workflow-platform");
        activity.SetTag("messaging.destination", topic);
        activity.SetTag("workflow.job_key", jobKey);
        return activity;
    }

    public static Activity? StartHttpCall(string method, string path)
    {
        var activity = Instance.StartActivity("http.client", ActivityKind.Client);
        activity?.SetTag("http.method", method);
        activity?.SetTag("http.url", path);
        return activity;
    }
}