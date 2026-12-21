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

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!SYSTEM_UI.equals(lp.packageName)) return;
        try {
            Class<?> lottie = XposedHelpers.findClass(LOTTIE, lp.classLoader);
            int animation = XposedBridge.hookAllMethods(lottie, "setAnimation", new AnimationHook()).size();
            int composition = XposedBridge.hookAllMethods(lottie, "setComposition", new TraceHook("setComposition")).size();
            int json = XposedBridge.hookAllMethods(lottie, "setAnimationFromJson", new TraceHook("setAnimationFromJson")).size();
            int attached = XposedBridge.hookAllMethods(lottie, "onAttachedToWindow", new TraceHook("onAttachedToWindow")).size();
            XposedBridge.hookAllMethods(lottie, "addValueCallback", new FilterHook(lp.classLoader));
            XposedBridge.log(TAG + "diagnostic hooks registered: setAnimation=" + animation
                + ", setComposition=" + composition + ", setAnimationFromJson=" + json
                + ", onAttachedToWindow=" + attached);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook registration failed: " + t);
        }
        try {
            Class<?> wrapper = XposedHelpers.findClass(WRAPPER, lp.classLoader);
            int constructors = XposedBridge.hookAllConstructors(wrapper, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    XposedBridge.log(TAG + "UDFPS wrapper constructed: " + p.thisObject.getClass().getName());
                }
            }).size();
            XposedBridge.log(TAG + "wrapper constructor hooks=" + constructors);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "wrapper class unavailable: " + t);
        }
    }

    private static boolean target(Object object) {
        for (Class<?> c = object == null ? null : object.getClass(); c != null; c = c.getSuperclass()) {
            String name = c.getName();
            if (WRAPPER.equals(name) || name.toLowerCase().contains("udfps") || name.toLowerCase().contains("fingerprint")) return true;
        }
        return false;
    }

    private static final class TraceHook extends XC_MethodHook {
        private final String method;
        TraceHook(String method) { this.method = method; }
        @Override protected void beforeHookedMethod(MethodHookParam p) {
            if (target(p.thisObject)) XposedBridge.log(TAG + method + " hit on " + p.thisObject.getClass().getName());
        }
    }

    private static final class AnimationHook extends XC_MethodHook {
        @Override protected void beforeHookedMethod(MethodHookParam p) {
            if (!(p.thisObject instanceof View) || p.args == null || !target(p.thisObject)) return;
            View v = (View) p.thisObject;
            XposedBridge.log(TAG + "setAnimation hit: class=" + v.getClass().getName()
                + " method=" + p.method + " args=" + java.util.Arrays.toString(p.args));
            try {
                int id = -1;
                for (Object arg : p.args) if (arg instanceof Integer) {
                    int candidate = (Integer) arg;
                    try {
                        String name = v.getResources().getResourceEntryName(candidate);
                        String type = v.getResources().getResourceTypeName(candidate);
                        XposedBridge.log(TAG + "resource argument: " + type + "/" + name);
                        if (RESOURCE.equals(name) && "raw".equals(type)) id = candidate;
                    } catch (Resources.NotFoundException ignored) { }
                }
                if (id == -1) return;
                String json = GeneratedLottie.json(v.getContext());
                XposedHelpers.callMethod(v, "setAnimationFromJson", json, "udfps_cat_custom");
                p.setResult(null);
                XposedBridge.log(TAG + "SUCCESS: custom lockscreen fingerprint image loaded");
            } catch (Throwable t) {
                XposedBridge.log(TAG + "replace failed; stock icon retained: " + t);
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
