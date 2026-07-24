**Dependency** **Graph**


    **HttpClient** **(public)**
                    **/**       **|**         **\**
              **GET**  **|**    **POST** **|**    **DELETE** **|**
                    **\**       **|**         **/**
                     **dispatch()**
                         **|**
                         **v**
              **RetryExecutor** **(package)**
                    **/**            **\**
                   **/**              **\**
                  **v**                **v**
    **HttpResponseParser**    **RetryPolicy** **(public)**
       **(package)**                **|**
              **|**                 **|**
              **v**                 **v**
        **JsonMapper**       **(used** **by** **parser**
       **(public)**          **for** **JSON** **parsing)**

**HttpRequestBuilder** **(package)** **—** **dùng** **bởi** **HttpClient** **để** **build** **URI**
**LongPollingSupport** **(public)** **—** **dùng** **bởi** **client/job** **để** **tính** **timeout**



**Flow request end-to-end (ví dụ)**

1. client/job/JobOperationsImpl.fetch(request)
   ↓
2. HttpClient.get("/sdk/jobs/fetch", queryParams, FetchJobsResponse.class, longPollTimeout)
   ↓
3. HttpRequestBuilder.buildUri(baseUrl, "v1", "/sdk/jobs/fetch", params)
   → https://api.example.com/api/v1/sdk/jobs/fetch?workerId=...&topicNames=A&topicNames=B
   ↓
4. baseRequest(uri, timeout) — attach headers
   X-Api-Key, X-Environment, X-Correlation-Id, Content-Type
   ↓
5. RetryExecutor.execute(() -> sendOnce(...))
   ↓
6. sendOnce:
   delegate.send() → HttpResponse<String></string>
   HttpResponseParser.parse(response, FetchJobsResponse.class)
   → success=true: return unwrapped FetchJobsResponse
   → success=false, 503: throw PlatformException (retryable)
   → success=false, 401: throw PlatformAuthException (not retryable)
   ↓
7. Retry logic:
   - Auth exception → throw immediately
   - Retryable exception + attempt < max → sleep backoff + retry
   - Non-retryable OR last attempt → throw
     ↓
8. Return typed FetchJobsResponse to client/job/JobOperationsImpl
