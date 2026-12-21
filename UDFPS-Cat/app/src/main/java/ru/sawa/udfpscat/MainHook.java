package ru.sawa.udfpscat;

import android.content.res.Resources;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MainHook implements IXposedHookLoadPackage {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String LOTTIE = "com.airbnb.lottie.LottieAnimationView";
    private static final String WRAPPER = "com.android.systemui.keyguard.ui.view.UdfpsLottieViewWrapper";
    private static final String RESOURCE = "udfps_lockscreen_fp";
    private static final String TAG = "[UDFPS Cat] ";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!SYSTEM_UI.equals(lp.packageName)) return;
        try {
            Class<?> viewClass = XposedHelpers.findClass(LOTTIE, lp.classLoader);
            XposedBridge.hookAllMethods(viewClass, "setAnimation", new AnimationHook());
            XposedBridge.hookAllMethods(viewClass, "addValueCallback", new FilterHook(lp.classLoader));
            XposedBridge.log(TAG + "SystemUI hooks registered");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook registration failed: " + t);
        }
    }

    private static boolean target(Object object) {
        for (Class<?> c = object == null ? null : object.getClass(); c != null; c = c.getSuperclass()) {
            if (WRAPPER.equals(c.getName())) return true;
        }
        return false;
    }

    private static final class AnimationHook extends XC_MethodHook {
        @Override protected void beforeHookedMethod(MethodHookParam p) {
            if (!target(p.thisObject) || p.args == null || p.args.length != 1 || !(p.args[0] instanceof Integer)) return;
            try {
                View v = (View) p.thisObject;
                int id = (Integer) p.args[0];
                Resources r = v.getResources();
                if (!RESOURCE.equals(r.getResourceEntryName(id)) || !"raw".equals(r.getResourceTypeName(id))) return;
                String json = GeneratedLottie.json(v.getContext());
                XposedHelpers.callMethod(v, "setAnimationFromJson", json, "udfps_cat_custom");
                p.setResult(null);
                XposedBridge.log(TAG + "custom lockscreen fingerprint image loaded");
            } catch (Throwable t) {
                // Fail open: stock XOS icon remains if any replacement step fails.
                XposedBridge.log(TAG + "replace failed; using stock icon: " + t);
            }
        }
    }

    private static final class FilterHook extends XC_MethodHook {
        private final ClassLoader loader;
        private Object colorFilter;
        private boolean resolved;

        FilterHook(ClassLoader loader) { this.loader = loader; }

        @Override protected void beforeHookedMethod(MethodHookParam p) {
            if (!target(p.thisObject) || p.args == null || p.args.length < 2) return;
            try {
                if (!resolved) {
                    Class<?> property = XposedHelpers.findClass("com.airbnb.lottie.LottieProperty", loader);
                    colorFilter = XposedHelpers.getStaticObjectField(property, "COLOR_FILTER");
                    resolved = true;
                }
                if (p.args[1] == colorFilter) p.setResult(null);
            } catch (Throwable t) {
                XposedBridge.log(TAG + "color filter bypass skipped: " + t);
            }
        }
    }
}
