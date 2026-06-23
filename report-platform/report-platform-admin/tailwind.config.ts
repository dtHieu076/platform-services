import type { Config } from 'tailwindcss';

export default {
  content: [
    "./src/**/*.{html,ts,scss}",
  ],
  theme: {
    extend: {
      colors: {
        brand: {
          primary: 'var(--color-brand-primary)',
          secondary: 'var(--color-brand-secondary)'
        },
        status: {
          success: 'var(--color-status-success)',
          error: 'var(--color-status-error)',
          pending: 'var(--color-status-pending)',
          info: 'var(--color-status-info)',
          neutral: 'var(--color-status-neutral)',
          accent: 'var(--color-status-accent)'
        }
      },
      borderRadius: {
        card: 'var(--radius-card)'
      }
    },
  },
  plugins: [],
} satisfies Config;
