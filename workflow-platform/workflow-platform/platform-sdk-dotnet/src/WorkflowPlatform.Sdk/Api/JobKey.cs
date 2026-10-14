namespace WorkflowPlatform.Sdk.Api;

public readonly record struct JobKey(long Value)
{
    public static JobKey Of(long value)
    {
        if (value <= 0L)
            throw new ArgumentOutOfRangeException(nameof(value), value, "Job key must be positive");
        return new JobKey(value);
    }

    public override string ToString() => $"JobKey[{Value}]";
}