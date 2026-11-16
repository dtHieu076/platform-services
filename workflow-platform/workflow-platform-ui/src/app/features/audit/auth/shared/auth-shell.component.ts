import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
@Component({
  selector: 'app-auth-shell',
  standalone: true,
  imports: [CommonModule, RouterModule],
  template: `
    <main class="auth-page">
      <div class="auth-layout">
        <div class="auth-shell">
          <aside class="brand-panel" aria-label="Nexura">
            <div class="brand-wordmark" role="img" aria-label="NEXURA">
              <svg xmlns="http://www.w3.org/2000/svg" viewBox="52 82 170 38">
                <g stroke="#1E293B" stroke-width="3.1" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M59.200 89.600 H67.000 C71.750 89.600 71.850 97.000 77.550 101.500" />
                  <path d="M95.900 89.600 H88.100 C83.350 89.600 83.250 97.000 77.550 101.500" />
                  <path d="M59.200 113.250 H67.000 C71.750 113.250 71.850 106.000 77.550 101.500" />
                  <path d="M95.900 113.250 H88.100 C83.350 113.250 83.250 106.000 77.550 101.500" />
                  <path d="M59.200 101.500 H77.550" />
                  <path d="M95.900 101.500 H77.550" />
                </g>
                <circle cx="77.550" cy="101.500" r="4.950" fill="#F97316" />
                <g fill="#0F172A">
                  <path
                    d="M113.78 109.6H116.21V101.22C116.21 100.41 116.13 98.79 116.03 96.82C117.17 98.93 117.77 100.01 118.54 101.24L123.84 109.6H126.62V93.9H124.19V102.84C124.19 103.74 124.23 105.21 124.35 106.72C123.65 105.22 122.94 104.03 122.46 103.25L116.55 93.9H113.78Z" />
                  <path d="M132.73 109.6H142.67V107.53H135.13V102.7H142.08V100.64H135.13V95.97H142.61V93.9H132.73Z" />
                  <path
                    d="M146.92 109.6H149.68L152.27 105.85C153.06 104.7 153.43 104.1 153.91 103.19C154.39 104.12 154.74 104.71 155.52 105.85L158.08 109.6H160.88L155.32 101.49L160.53 93.9H157.8L155.69 97C154.82 98.27 154.43 98.98 153.93 99.97C153.42 98.97 153.05 98.28 152.19 97L150.11 93.9H147.32L152.55 101.56Z" />
                  <path
                    d="M171.91 109.84C175.66 109.84 178.15 107.5 178.15 104.21V93.9H175.74V104C175.74 106.12 174.27 107.66 171.91 107.66C169.54 107.66 168.05 106.12 168.05 104V93.9H165.65V104.21C165.65 107.5 168.13 109.84 171.91 109.84Z" />
                  <path
                    d="M184.57 109.6H186.98V103.67H190.18C190.22 103.67 190.27 103.67 190.32 103.67L193.5 109.6H196.23L192.77 103.26C194.68 102.54 195.64 100.94 195.64 98.83C195.64 95.93 193.84 93.9 190.2 93.9H184.57ZM186.98 101.61V95.95H189.93C192.24 95.95 193.2 97.06 193.2 98.83C193.2 100.59 192.24 101.61 189.95 101.61Z" />
                  <path
                    d="M200.59 109.6H203.19L204.59 105.46H210.77L212.21 109.6H214.81L209.12 93.9H206.17ZM205.28 103.46 206.15 100.86C206.54 99.66 207.03 98.03 207.64 95.79C208.26 98.01 208.73 99.61 209.15 100.86L210.06 103.46Z" />
                </g>
              </svg>
            </div>
            <div class="brand-message">
              <span class="brand-message__accent" aria-hidden="true"></span>
              <h2>
                @for (line of brandLines; track $index) {
                  {{ line }}
                  @if (!$last) {
                    <br />
                  }
                }
              </h2>
            </div>
            <p class="brand-panel__edition">NỀN TẢNG QUẢN TRỊ</p>
          </aside>
          <section class="form-panel" aria-labelledby="page-title">
            <div class="auth-card">
              <header class="auth-card__header">
                <h1 id="page-title">{{ pageTitle }}</h1>
                @if (pageSubtitle) {
                  <p>{{ pageSubtitle }}</p>
                }
              </header>
              <ng-content />
            </div>
          </section>
        </div>
        <footer class="page-footer">
          <span>&copy; {{ currentYear }} Nexura</span>
          <span>Cần hỗ trợ? Liên hệ quản trị viên</span>
        </footer>
      </div>
    </main>
  `,
  styles: [
    `
      :host {
        --ink: #15243b;
        --muted: #637083;
        --line: #dce2e9;
        --accent: #f97316;
        --accent-ink: #b6430e;
        --danger: #b91c1c;
        --success: #16a34a;
        --font-sans: 'Be Vietnam Pro', sans-serif;
        --font-display: 'Playfair Display', Georgia, serif;
        display: block;
      }
      *,
      *::before,
      *::after {
        box-sizing: border-box;
      }
      .auth-page {
        display: grid;
        place-items: center;
        min-height: 100vh;
        min-height: 100dvh;
        padding: 48px 32px;
        background: #f3f5f8;
        color: var(--ink);
        font-family: var(--font-sans);
        -webkit-font-smoothing: antialiased;
      }
      .auth-layout {
        width: 100%;
        max-width: 920px;
      }
      .auth-shell {
        display: grid;
        grid-template-columns: 400px minmax(0, 1fr);
        min-height: 620px;
        overflow: hidden;
        background: #fff;
        border: 1px solid var(--line);
        border-radius: 16px;
        box-shadow: 0 12px 40px rgba(21, 36, 59, 0.05);
      }
      .brand-panel {
        display: flex;
        flex-direction: column;
        justify-content: space-between;
        min-width: 0;
        padding: 40px;
        background: #f8fafc;
        border-right: 1px solid #e5e9ef;
      }
      .brand-wordmark svg {
        display: block;
        width: 170px;
        height: 38px;
      }
      .brand-message {
        padding: 48px 0;
      }
      .brand-message__accent {
        display: block;
        width: 28px;
        height: 3px;
        margin-bottom: 40px;
        border-radius: 2px;
        background: var(--accent);
      }
      .brand-message h2 {
        margin: 0;
        font-family: var(--font-display);
        font-size: 38px;
        font-weight: 400;
        line-height: 1.3;
      }
      .brand-panel__edition {
        margin: 0;
        font-size: 10px;
        font-weight: 500;
        line-height: 1.7;
        letter-spacing: 0.12em;
        color: var(--muted);
      }
      .form-panel {
        display: flex;
        align-items: flex-start;
        min-width: 0;
        padding: 52px 56px;
      }
      .auth-card {
        width: 100%;
      }
      .auth-card__header {
        margin-bottom: 32px;
      }
      .auth-card__header h1 {
        margin: 0 0 10px;
        font-family: var(--font-display);
        font-size: 34px;
        font-weight: 500;
        line-height: 1.3;
      }
      .auth-card__header p {
        margin: 0;
        color: var(--muted);
        font-size: 13px;
        line-height: 1.7;
        text-wrap: pretty;
      }
      .page-footer {
        display: flex;
        justify-content: space-between;
        flex-wrap: wrap;
        gap: 12px 24px;
        padding: 0 4px;
        margin-top: 24px;
        color: var(--muted);
        font-size: 10px;
        font-weight: 500;
        line-height: 1.7;
      }
      @media (max-width: 1000px) {
        .auth-page {
          padding: 64px 32px;
        }
        .auth-shell {
          grid-template-columns: minmax(0, 0.9fr) minmax(0, 1.1fr);
        }
        .brand-panel {
          padding: 32px;
        }
        .brand-message h2 {
          font-size: 32px;
        }
        .form-panel {
          padding: 48px 36px;
        }
      }
      @media (max-width: 720px) {
        .auth-page {
          padding: 40px 24px;
        }
        .auth-layout {
          max-width: 460px;
        }
        .auth-shell {
          grid-template-columns: minmax(0, 1fr);
          min-height: 0;
        }
        .brand-panel {
          padding: 24px 32px;
          border-right: 0;
          border-bottom: 1px solid #e5e9ef;
        }
        .brand-message,
        .brand-panel__edition {
          display: none;
        }
        .form-panel {
          padding: 36px 32px 40px;
        }
        .auth-card__header h1 {
          font-size: 30px;
        }
        .page-footer {
          justify-content: center;
          text-align: center;
          gap: 8px;
        }
        .page-footer span {
          width: 100%;
        }
      }
      @media (max-width: 380px) {
        .auth-page {
          padding: 24px 16px;
        }
        .brand-panel {
          padding: 24px;
        }
        .form-panel {
          padding: 32px 24px;
        }
      }
      @media (prefers-reduced-motion: reduce) {
        *,
        *::before,
        *::after {
          transition: none !important;
          animation: none !important;
        }
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AuthShellComponent {
  @Input() pageTitle = '';
  @Input() pageSubtitle = '';
  @Input() brandLines: string[] = ['Mọi vận hành.', 'Một không gian.'];
  readonly currentYear = new Date().getFullYear();
}
