UDFPS CAT — MAGISK ZIP

1. Magisk → Modules → Install from storage → выбери UDFPS-Cat-Magisk.zip.
2. Перезагрузи телефон.
3. Открой LSPosed → Modules → UDFPS Cat → включи модуль.
4. Область действия: только System UI (com.android.systemui).
5. Перезагрузи телефон ещё раз.

ZIP устанавливает APK-компаньон LSPosed systemlessly в /system/app/UDFPSCat/. Вручную устанавливать APK не нужно.

Хук меняет только raw-ресурс udfps_lockscreen_fp в Transsion UdfpsLottieViewWrapper. Он не вмешивается в Goodix, fingerprint HAL, регистрацию отпечатков, калибровку или аутентификацию.

Откат: удалить модуль в Magisk → Modules → Remove и перезагрузить; отключить UDFPS Cat в LSPosed.

Совместимость с Infinix HOT 50 Pro X6881 / XOS 16.3.0 не проверена на устройстве. Если System UI начнёт сбоить, отключи модуль в LSPosed либо удали Magisk-модуль из recovery.
