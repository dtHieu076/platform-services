export const API_CONFIG = {
  /** Proxy → fraud-service (port 8082). */
  fraudServiceBaseUrl: '/api',

  /** Gọi trực tiếp notification-service (SSE, không qua proxy). */
  notificationServiceBaseUrl: 'http://localhost:8085',
} as const;