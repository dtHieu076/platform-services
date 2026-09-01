package com.workflowplatform.core.systemconfig.domain.valueobject;

public record VersionedConfigValue(
        ConfigValue current,
        ConfigValue previous,
        ConfigVersion version,
        boolean secret) {

    public VersionedConfigValue changeTo(ConfigValue next, boolean nextSecret) {
        int nextVersion = version == null ? 1 : version.value() + 1;
        return new VersionedConfigValue(next, current, new ConfigVersion(nextVersion), nextSecret);
    }

    public static VersionedConfigValue empty() {
        return new VersionedConfigValue(null, null, new ConfigVersion(1), false);
    }

    public static VersionedConfigValue reconstitute(String current, String previous, int version, boolean secret) {
        return new VersionedConfigValue(
                current == null ? null : new ConfigValue(current),
                previous == null ? null : new ConfigValue(previous),
                new ConfigVersion(version <= 0 ? 1 : version),
                secret);
    }
}
