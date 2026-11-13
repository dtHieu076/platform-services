import { Pipe, PipeTransform, inject } from '@angular/core';
import { LanguageService } from '../../core/i18n/language.service';

const VI = {
  justNow: 'vừa xong',
  inMoment: 'trong chốc lát',
  ago: 'trước',
  in: 'trong',
  min: 'phút',
  hr: 'giờ',
  day: 'ngày',
  mo: 'tháng',
  yr: 'năm',
};

const EN = {
  justNow: 'just now',
  inMoment: 'in a moment',
  ago: 'ago',
  in: 'in',
  min: 'min',
  hr: 'h',
  day: 'd',
  mo: 'mo',
  yr: 'y',
};

@Pipe({ name: 'dateRelative', standalone: true })
export class DateRelativePipe implements PipeTransform {
  private readonly langService = inject(LanguageService);
  private readonly lang = this.langService.currentLang;

  transform(value: string | Date | null | undefined): string {
    if (!value) return '';
    const date = value instanceof Date ? value : new Date(value);
    if (isNaN(date.getTime())) return '';

    const diffSec = Math.floor((Date.now() - date.getTime()) / 1000);
    const dict = this.lang() === 'en' ? EN : VI;
    const abs = Math.abs(diffSec);
    const past = diffSec >= 0;

    if (abs < 60) return past ? dict.justNow : dict.inMoment;
    const min = Math.floor(abs / 60);
    if (min < 60) return past ? `${min} ${dict.min} ${dict.ago}` : `${dict.in} ${min} ${dict.min}`;
    const hr = Math.floor(min / 60);
    if (hr < 24) return past ? `${hr} ${dict.hr} ${dict.ago}` : `${dict.in} ${hr} ${dict.hr}`;
    const day = Math.floor(hr / 24);
    if (day < 30) return past ? `${day} ${dict.day} ${dict.ago}` : `${dict.in} ${day} ${dict.day}`;
    const mo = Math.floor(day / 30);
    if (mo < 12) return past ? `${mo} ${dict.mo} ${dict.ago}` : `${dict.in} ${mo} ${dict.mo}`;
    const yr = Math.floor(mo / 12);
    return past ? `${yr} ${dict.yr} ${dict.ago}` : `${dict.in} ${yr} ${dict.yr}`;
  }
}
