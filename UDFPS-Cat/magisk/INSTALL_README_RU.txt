UDFPS CAT 0.6.0 — TRANSSION GLYPH BRIDGE

Это отдельный LSPosed-компаньон для Transsion/XOS. PixelInjector можно оставить установленным.

Что делает:
- находит специальный символ отпечатка U+E930 из ресурса KeyguardTheme `os_fingerprint`;
- заменяет его на встроенную прозрачную картинку `fingerprint_custom.png`;
- дополнительно перехватывает прямую отрисовку этого же символа через Canvas.

Модуль не меняет Goodix, fingerprint HAL, биометрические данные, регистрацию отпечатков или калибровку. Он работает только в процессе System UI (com.android.systemui).

Установка:
1. Magisk → Modules → Install from storage → выбери UDFPS-Cat-Magisk.zip.
2. Перезагрузи телефон.
3. Открой LSPosed → Modules → UDFPS Cat → включи модуль.
4. Проверь область действия: только System UI (com.android.systemui).
5. Перезагрузи телефон ещё раз.

ZIP устанавливает APK-компаньон systemlessly в /system/app/UDFPSCat/. Вручную APK устанавливать не нужно.

Важно: это первая реализация перехвата U+E930. Она рассчитана на найденный ресурс KeyguardTheme, но пока не проверена на самом X6881. Если твоя сборка XOS рисует иконку другим способом или в другом процессе, изображение не изменится; сканер при этом не затрагивается.

Откат: Magisk → Modules → Remove у UDFPS Cat → перезагрузка. Либо отключи UDFPS Cat в LSPosed.
