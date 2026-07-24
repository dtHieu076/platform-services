**Orchestration** **diagram**

**JobWorker** **(Phần** **3)**
                          **│**
                          **│** **owns**
                          **v**
    **┌──────────────────────────────────────────────┐**
    **│**  **ThreadPoolManager**                            **│**
    **│**  **────────────────**                             **│**
    **│**  **•** **activeJobs** **counter** **(AtomicInteger)**         **│**
    **│**  **•** **availableCapacity()** **←** **FetchLoop** **reads**      **│**
    **│**  **•** **submit(task)** **←** **JobDispatcher** **calls**         **│**
    **│**  **•** **jobFinished()** **←** **JobDispatcher** **calls**        **│**
    **└──────────────────────────────────────────────┘**
                          **▲**
                          **│** **uses**
                          **│**
    **┌────────────────────┴────────────────────┐**
    **│**                                          **│**
    **│**  **JobDispatcher**                            **│**
    **│**  **─────────────**                            **│**
    **│**  **•** **dispatch(Job)** **←** **FetchLoop** **calls**        **│**
    **│**  **•** **processOne()** **→** **handler.handle()**        **│**
    **│**  **•** **activeJobKeys** **(ConcurrentHashMap.KeySet)│**
    **│**  **•** **reportResult()** **→** **JobOperations**         **│**
    **└──────────────────────────────────────────┘**
                **▲**                    **▲**
                **│** **dispatch**           **│** **getActiveJobKeys**
                **│**                    **│**
    **┌───────────────────┐**  **┌────────────────────┐**
    **│**  **FetchLoop**         **│**  **│**  **HeartbeatLoop**     **│**
    **│**  **─────────**         **│**  **│**  **──────────────**    **│**
    **│**  **•** **Backpressure**    **│**  **│**  **•** **Scheduled** **30s**   **│**
    **│**  **•** **CircuitBreaker**  **│**  **│**  **•** **Extend** **deadlines│**
    **│**  **•** **ReconnectStrategy│**  **│**  **•** **Circuit** **feedback│**
    **│**  **•** **Long-poll** **fetch** **│**  **│**                    **│**
    **└───────────────────┘**  **└────────────────────┘**
                **│**                    **│**
                **└────────┬───────────┘**
                         **│**
                         **v**
              **┌───────────────────────┐**
              **│**  **GracefulShutdown**      **│**
              **│**  **──────────────────**    **│**
              **│**  **1.** **fetchLoop.stop()**   **│**
              **│**  **2.** **pool.await(25s)**    **│**
              **│**  **3.** **force-fail** **(3s)**    **│**
              **│**  **4.** **heartbeatLoop.stop** **│**
              **└───────────────────────┘**

**Data** **flow** **một** **job** **từ** **đầu** **đến** **cuối**


1. FetchLoop.oneIteration()
   ├─ pool.availableCapacity() → 7
   ├─ circuit.beforeAttempt() → OK
   ├─ jobOps.fetch(...) → List<ActivatedJob></activatedjob>
   └─ for each: dispatcher.dispatch(toJob(activated))
   │
   ├─ activeJobKeys.add(jobKey)
   └─ pool.submit(() -> processOne(job))
   │
   │ (on worker thread)
   │
   ├─ CorrelationContext.set(correlationId)
   │
   ├─ handler.handle(job) → JobResult
   │    (BpmnErrorException, HandlerMappingException,
   │     RuntimeException all mapped to JobResult)
   │
   ├─ reportResult(job, result)
   │    ├─ CompleteResult → jobOps.complete(...)
   │    ├─ FailResult → jobOps.fail(...)
   │    └─ BpmnErrorResult → jobOps.throwBpmnError(...)
   │
   └─ finally:
   activeJobKeys.remove(jobKey)
   pool.jobFinished()
2. HeartbeatLoop.tick() (every 30s)
   ├─ dispatcher.getActiveJobKeys() → Set<Long></long>
   ├─ heartbeatOps.send(request)
   └─ circuit.recordSuccess/Failure
3. GracefulShutdown.execute() (on SIGTERM)
   Phase 1 → fetchLoop.stop()
   Phase 2 → pool.awaitTermination(25s)
   Phase 3 → force-fail remaining
   Phase 4 → heartbeatLoop.stop() + pool.forceShutdown()
