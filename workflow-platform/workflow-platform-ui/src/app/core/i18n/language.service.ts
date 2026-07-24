import { Injectable, inject, signal, effect } from "@angular/core";
import { TranslateService } from "@ngx-translate/core";

const LANG_KEY = "app_lang";
export type SupportedLang = "vi" | "en";

@Injectable({ providedIn: "root" })
export class LanguageService {
  private readonly translate = inject(TranslateService);

  readonly supportedLangs: SupportedLang[] = ["vi", "en"];

  private readonly _currentLang = signal<SupportedLang>(this.readInitialLang());
  readonly currentLang = this._currentLang.asReadonly();

  constructor() {
    this.translate.addLangs(this.supportedLangs);
    this.translate.setFallbackLang("vi");
    this.translate.use(this._currentLang());

    effect(() => {
      const lang = this._currentLang();
      this.translate.use(lang);
      try { localStorage.setItem(LANG_KEY, lang); } catch {}
    });
  }

  setLang(lang: SupportedLang): void {
    if (this.supportedLangs.includes(lang)) {
      this._currentLang.set(lang);
    }
  }

  toggle(): void {
    this.setLang(this._currentLang() === "vi" ? "en" : "vi");
  }

  private readInitialLang(): SupportedLang {
    try {
      const stored = localStorage.getItem(LANG_KEY);
      if (stored === "vi" || stored === "en") return stored;
    } catch {}
    return "vi";
  }
}