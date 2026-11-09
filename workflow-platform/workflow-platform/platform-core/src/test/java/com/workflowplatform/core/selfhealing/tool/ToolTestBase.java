package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.selfhealing.pipeline.agent.model.SpringAiModelAdapter;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.annotation.DirtiesContext;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class ToolTestBase extends InfraTestBase {

    @MockBean
    protected SpringAiModelAdapter springAiModelAdapter;
}