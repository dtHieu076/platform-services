package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import org.springframework.context.annotation.*;

@Configuration
public class IntegrationRestConfig {
    @Bean ServiceRestMapper integrationServiceRestMapper(){return new ServiceRestMapper();}
}
