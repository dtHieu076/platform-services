package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.mapper.*;
import com.workflowplatform.core.processinstance.domain.policy.*;
import org.springframework.context.annotation.*;
import java.time.Clock;

@Configuration public class ProcessInstanceUseCaseConfig {
 @Bean Clock processInstanceClock(){return Clock.systemUTC();} @Bean ProcessInstanceViewMapper processInstanceViewMapper(){return new ProcessInstanceViewMapper();} @Bean ProcessInstanceDetailViewMapper processInstanceDetailViewMapper(){return new ProcessInstanceDetailViewMapper();} @Bean ProcessInstanceHistoryViewMapper processInstanceHistoryViewMapper(){return new ProcessInstanceHistoryViewMapper();} @Bean ProcessInstanceElementViewMapper processInstanceElementViewMapper(){return new ProcessInstanceElementViewMapper();} @Bean ProcessInstanceVariableViewMapper processInstanceVariableViewMapper(){return new ProcessInstanceVariableViewMapper();} @Bean BulkTerminateViewMapper bulkTerminateViewMapper(){return new BulkTerminateViewMapper();}
 @Bean StartProcessInstancePolicy startProcessInstancePolicy(){return new StartProcessInstancePolicy();} @Bean ProcessInstanceScopePolicy processInstanceScopePolicy(){return new ProcessInstanceScopePolicy();} @Bean ProcessInstanceStateTransitionPolicy processInstanceStateTransitionPolicy(){return new ProcessInstanceStateTransitionPolicy();} @Bean SuspendProcessInstancePolicy suspendProcessInstancePolicy(){return new SuspendProcessInstancePolicy();} @Bean ResumeProcessInstancePolicy resumeProcessInstancePolicy(){return new ResumeProcessInstancePolicy();} @Bean TerminateProcessInstancePolicy terminateProcessInstancePolicy(){return new TerminateProcessInstancePolicy();} @Bean BulkTerminateProcessInstancePolicy bulkTerminateProcessInstancePolicy(){return new BulkTerminateProcessInstancePolicy();} @Bean VariableOverridePolicy variableOverridePolicy(){return new VariableOverridePolicy();} @Bean TokenMovePolicy tokenMovePolicy(){return new TokenMovePolicy();} @Bean ProcessInstanceHistoryPolicy processInstanceHistoryPolicy(){return new ProcessInstanceHistoryPolicy();}
}
