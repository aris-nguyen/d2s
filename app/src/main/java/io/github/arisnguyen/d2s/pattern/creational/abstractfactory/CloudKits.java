package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Objects;

/** Composition-root helper that maps a {@link CloudProvider} to its {@link CloudKit}. */
public final class CloudKits {

    private CloudKits() {
    }

    /** Returns the kit for {@code provider}; the switch is exhaustive, so a new vendor fails to compile until added. */
    public static CloudKit forProvider(CloudProvider provider) {
        Objects.requireNonNull(provider, "provider must not be null");
        return switch (provider) {
            case AWS -> new AwsCloudKit();
            case GCP -> new GcpCloudKit();
        };
    }
}
