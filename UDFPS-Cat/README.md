# UDFPS Cat

A Magisk-flashable ZIP that installs the LSPosed companion APK systemlessly in `/system/app/UDFPSCat/`. The LSPosed hook targets only Transsion's `UdfpsLottieViewWrapper` and the `udfps_lockscreen_fp` resource.

The module does not hook the fingerprint HAL, Goodix, enrollment, calibration, or authentication.

Compatibility with Infinix HOT 50 Pro X6881 / XOS 16.3.0 is not yet device-tested. Build success only proves APK compilation and ZIP packaging, not runtime compatibility.
