package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.EnvironmentResolverPort;

public final class EnvironmentResolverAdapter implements EnvironmentResolverPort { public java.util.UUID resolve(String environment){return java.util.UUID.nameUUIDFromBytes((environment==null?"default":environment).getBytes());} }
