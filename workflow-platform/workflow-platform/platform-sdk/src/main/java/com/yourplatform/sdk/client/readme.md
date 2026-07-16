
### Kiểm **tra** **dependency** **graph**

```
                    WorkflowPlatformClient (public)
                              |
              ┌───────────────┼───────────────┐
              │                                │
              v                                v
        PlatformConfig                    HttpClient
              │                                │
              └──────────> 6 Factories <───────┘
                                │
                                v
                        6 Impl classes (package-private)
                                │
                                v
                        6 Operations interfaces (public)
```
