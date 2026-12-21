package ru.sawa.udfpscat;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Locale;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MainHook implements IXposedHookLoadPackage {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String TAG = "[UDFPS Cat] ";
    private static final String[] TRANSSION_CLASSES = {
        "com.transsion.keyguard.biometricfunc.KeyguardFingerPrintOpticalHelper",
        "com.transsion.aod.dreams.controller.FingerprintUIStateController"
    };

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!SYSTEM_UI.equals(lp.packageName)) return;
        hookLottie(lp.classLoader);
        hookInflater();
        hookImageViews();
        hookTranssion(lp.classLoader);
        XposedBridge.log(TAG + "v0.5 Transsion tracing active in SystemUI");
    }

    private static boolean relevant(String value) {
        if (value == null) return false;
        String s = value.toLowerCase(Locale.ROOT);
        return s.contains("udfps") || s.contains("fingerprint") || s.contains("biometric");
    }

    private static String resourceName(Resources r, int id) {
        try { return r.getResourceTypeName(id) + "/" + r.getResourceEntryName(id); }
        catch (Throwable ignored) { return "0x" + Integer.toHexString(id); }
    }

    private static void hookLottie(ClassLoader loader) {
        try {
            Class<?> lottie = loader.loadClass("com.airbnb.lottie.LottieAnimationView");
            int count = XposedBridge.hookAllMethods(lottie, "setAnimation", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (!(p.thisObject instanceof View) || p.args == null) return;
                    View v = (View) p.thisObject;
                    for (Object arg : p.args) if (arg instanceof Integer) {
                        String name = resourceName(v.getResources(), (Integer) arg);
                        if (relevant(name)) XposedBridge.log(TAG + "LOTTIE RESOURCE " + name);
                    }
                }
            }).size();
            XposedBridge.log(TAG + "Lottie setAnimation overloads hooked=" + count);
        } catch (Throwable t) { XposedBridge.log(TAG + "Lottie hook unavailable: " + t); }
    }

    private static void hookInflater() {
        try {
            int count = XposedBridge.hookAllMethods(LayoutInflater.class, "inflate", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof Integer)) return;
                    LayoutInflater inflater = (LayoutInflater) p.thisObject;
                    String name = resourceName(inflater.getContext().getResources(), (Integer) p.args[0]);
                    if (!relevant(name)) return;
                    Object result = p.getResult();
                    XposedBridge.log(TAG + "INFLATED " + name + " -> " +
                        (result == null ? "null" : result.getClass().getName()));
                    if (result instanceof View) dumpTree((View) result, 0, new int[]{0});
                }
            }).size();
            XposedBridge.log(TAG + "LayoutInflater hooks=" + count);
        } catch (Throwable t) { XposedBridge.log(TAG + "Inflater hook failed: " + t); }
    }

    private static void dumpTree(View view, int depth, int[] count) {
        if (view == null || depth > 7 || count[0] >= 100) return;
        count[0]++;
        XposedBridge.log(TAG + "VIEW " + view.getClass().getName());
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) dumpTree(group.getChildAt(i), depth + 1, count);
        }
    }

    private static void hookImageViews() {
        try {
            int count = XposedBridge.hookAllMethods(ImageView.class, "setImageResource", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof Integer)) return;
                    ImageView view = (ImageView) p.thisObject;
                    String name = resourceName(view.getResources(), (Integer) p.args[0]);
                    if (relevant(name) || relevant(view.getClass().getName()))
                        XposedBridge.log(TAG + "IMAGE RESOURCE " + name + " view=" + view.getClass().getName());
                }
            }).size();
            XposedBridge.log(TAG + "ImageView hooks=" + count);
        } catch (Throwable t) { XposedBridge.log(TAG + "ImageView hook failed: " + t); }
    }

    private static void hookTranssion(ClassLoader loader) {
        for (String className : TRANSSION_CLASSES) {
            try {
                Class<?> target = loader.loadClass(className);
                int hooked = 0;
                for (Method method : target.getDeclaredMethods()) {
                    String name = method.getName().toLowerCase(Locale.ROOT);
                    if (!(name.contains("finger") || name.contains("optical") ||
                          name.contains("icon") || name.contains("view") ||
                          name.contains("show") || name.contains("update") ||
                          name.contains("visible") || name.contains("draw"))) continue;
                    try {
                        method.setAccessible(true);
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override protected void beforeHookedMethod(MethodHookParam p) {
                                StringBuilder args = new StringBuilder();
                                if (p.args != null) for (int i = 0; i < p.args.length; i++) {
                                    if (i > 0) args.append(",");
                                    Object a = p.args[i];
                                    args.append(a == null ? "null" : a.getClass().getName());
                                }
                                XposedBridge.log(TAG + "TRANSSION CALL " + p.method.toString() +
                                    " args=[" + args + "]");
                            }
                            @Override protected void afterHookedMethod(MethodHookParam p) {
                                Object result = p.getResult();
                                if (result instanceof View || result instanceof android.graphics.drawable.Drawable)
                                    XposedBridge.log(TAG + "TRANSSION RESULT " + p.method.toString() +
                                        " -> " + result.getClass().getName());
                            }
                        });
                        hooked++;
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "Transsion method hook skipped " + method.getName() + ": " + t);
                    }
                }
                for (Constructor<?> constructor : target.getDeclaredConstructors()) {
                    try {
                        constructor.setAccessible(true);
                        XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam p) {
                                XposedBridge.log(TAG + "TRANSSION CONSTRUCTED " + className);
                            }
                        });
                    } catch (Throwable ignored) { }
                }
                XposedBridge.log(TAG + "TRANSSION CLASS " + className + " methods hooked=" + hooked);
            } catch (Throwable t) {
                XposedBridge.log(TAG + "TRANSSION CLASS unavailable " + className + ": " + t);
            }
        }
    }
}
