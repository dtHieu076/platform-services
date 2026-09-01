package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.EnvironmentResolverPort;

public final class EnvironmentResolverAdapter implements EnvironmentResolverPort { public java.util.UUID resolve(String environment){return java.util.UUID.nameUUIDFromBytes((environment==null?"default":environment).getBytes());} }
