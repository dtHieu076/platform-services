import { InjectionToken } from '@angular/core';

export interface AppIcons {
    [key: string]: string; // Ánh xạ tên icon -> d-attribute của phần tử <path> trong SVG
}

export const APP_ICONS = new InjectionToken<AppIcons>('APP_ICONS');