package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.backgroundjob.domain.policy.*;
import org.springframework.context.annotation.*;
import java.time.Clock;

@Configuration public class BackgroundJobUseCaseConfig {
 @Bean Clock backgroundJobClock(){ return Clock.systemUTC(); }
 @Bean BackgroundJobCreationPolicy backgroundJobCreationPolicy(){return new BackgroundJobCreationPolicy();} @Bean BackgroundJobCancellationPolicy backgroundJobCancellationPolicy(){return new BackgroundJobCancellationPolicy();} @Bean BackgroundJobClaimPolicy backgroundJobClaimPolicy(){return new BackgroundJobClaimPolicy();} @Bean BackgroundJobCompletionPolicy backgroundJobCompletionPolicy(){return new BackgroundJobCompletionPolicy();} @Bean BackgroundJobFailurePolicy backgroundJobFailurePolicy(){return new BackgroundJobFailurePolicy();} @Bean BackgroundJobItemPolicy backgroundJobItemPolicy(){return new BackgroundJobItemPolicy();}
}
