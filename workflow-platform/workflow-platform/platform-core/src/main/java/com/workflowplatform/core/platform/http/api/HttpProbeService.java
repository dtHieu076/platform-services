package com.workflowplatform.core.platform.http.api;

import com.workflowplatform.core.platform.http.model.HttpProbeResult;
import java.net.URI;
import java.time.Duration;

/** Technical HTTP availability probe used by infrastructure adapters. */
@FunctionalInterface
public interface HttpProbeService {
    HttpProbeResult probe(URI uri, Duration timeout);
}
