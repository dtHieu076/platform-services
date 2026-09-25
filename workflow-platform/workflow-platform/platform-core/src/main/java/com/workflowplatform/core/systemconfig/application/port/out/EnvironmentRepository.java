package com.workflowplatform.core.systemconfig.application.port.out;

import com.workflowplatform.core.systemconfig.domain.model.Environment;
import java.util.*;

public interface EnvironmentRepository {

    Optional<Environment> findByName(String name);

    Environment save(Environment environment);

    List<Environment> findAll();
}
