#!/system/bin/sh
ui_print "- UDFPS Cat installer"
[ -s "$MODPATH/system/app/UDFPSCat/UDFPSCat.apk" ] || abort "UDFPS Cat companion APK is missing."
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/system/app/UDFPSCat/UDFPSCat.apk" 0 0 0644
ui_print "- Installed systemlessly."
ui_print "- Reboot, enable UDFPS Cat in LSPosed, scope: com.android.systemui only."
