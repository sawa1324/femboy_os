package ru.sawa.udfpscat;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MainHook implements IXposedHookLoadPackage {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String TAG = "[UDFPS Cat] ";

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!SYSTEM_UI.equals(lp.packageName)) return;
        hookLottie(lp.classLoader);
        hookInflater();
        hookImageViews();
        XposedBridge.log(TAG + "v0.4 diagnostic hooks active in SystemUI");
    }

    private static boolean relevant(String value) {
        if (value == null) return false;
        String s = value.toLowerCase();
        return s.contains("udfps") || s.contains("fingerprint") || s.contains("biometric");
    }

    private static String resourceName(Resources r, int id) {
        try {
            return r.getResourceTypeName(id) + "/" + r.getResourceEntryName(id);
        } catch (Throwable ignored) {
            return "0x" + Integer.toHexString(id);
        }
    }

    private static void hookLottie(ClassLoader loader) {
        try {
            Class<?> lottie = XposedHelpers.findClass("com.airbnb.lottie.LottieAnimationView", loader);
            int count = XposedBridge.hookAllMethods(lottie, "setAnimation", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (!(p.thisObject instanceof View) || p.args == null) return;
                    View v = (View) p.thisObject;
                    for (Object arg : p.args) {
                        if (arg instanceof Integer) {
                            String name = resourceName(v.getResources(), (Integer) arg);
                            if (relevant(name)) XposedBridge.log(TAG + "LOTTIE RESOURCE " + name + " view=" + v.getClass().getName());
                        }
                    }
                    if (relevant(v.getClass().getName())) {
                        XposedBridge.log(TAG + "LOTTIE setAnimation view=" + v.getClass().getName()
                            + " args=" + java.util.Arrays.toString(p.args));
                    }
                }
            }).size();
            XposedBridge.log(TAG + "Lottie setAnimation overloads hooked=" + count);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Lottie hook unavailable: " + t);
        }
    }

    private static void hookInflater() {
        try {
            int count = XposedBridge.hookAllMethods(LayoutInflater.class, "inflate", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof Integer)) return;
                    LayoutInflater inflater = (LayoutInflater) p.thisObject;
                    int id = (Integer) p.args[0];
                    String name = resourceName(inflater.getContext().getResources(), id);
                    if (!relevant(name)) return;
                    Object result = p.getResult();
                    XposedBridge.log(TAG + "INFLATED LAYOUT " + name + " result="
                        + (result == null ? "null" : result.getClass().getName()));
                    if (result instanceof View) dumpTree((View) result, 0, new int[]{0});
                }
            }).size();
            XposedBridge.log(TAG + "LayoutInflater.inflate overloads hooked=" + count);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "LayoutInflater hook failed: " + t);
        }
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
                    if (relevant(name) || relevant(view.getClass().getName())) {
                        XposedBridge.log(TAG + "IMAGE RESOURCE " + name + " view=" + view.getClass().getName());
                    }
                }
            }).size();
            XposedBridge.log(TAG + "ImageView.setImageResource overloads hooked=" + count);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "ImageView hook failed: " + t);
        }
    }
}
