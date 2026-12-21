package ru.sawa.udfpscat;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Locale;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MainHook implements IXposedHookLoadPackage {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String MODULE_PACKAGE = "ru.sawa.udfpscat";
    private static final String TAG = "[UDFPS Cat] ";
    private static final String FINGERPRINT_GLYPH = "\uE930";
    private static final String[] TRANSSION_CLASSES = {
        "com.transsion.keyguard.biometricfunc.KeyguardFingerPrintOpticalHelper",
        "com.transsion.aod.dreams.controller.FingerprintUIStateController"
    };

    private static volatile Bitmap customBitmap;
    private static volatile boolean bitmapFailureLogged;
    private static volatile boolean textReplacementLogged;
    private static volatile boolean canvasReplacementLogged;

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!SYSTEM_UI.equals(lp.packageName)) return;
        hookFingerprintGlyphReplacement();
        hookLottie(lp.classLoader);
        hookInflater();
        hookImageViews();
        hookTranssion(lp.classLoader);
        XposedBridge.log(TAG + "v0.6.0 Transsion glyph replacement active in SystemUI");
    }

    private static Bitmap loadCustomBitmap(Context hostContext) {
        Bitmap cached = customBitmap;
        if (cached != null && !cached.isRecycled()) return cached;
        if (hostContext == null) return null;

        synchronized (MainHook.class) {
            cached = customBitmap;
            if (cached != null && !cached.isRecycled()) return cached;
            try {
                Context moduleContext = hostContext.createPackageContext(
                    MODULE_PACKAGE, Context.CONTEXT_IGNORE_SECURITY);
                try (InputStream stream = moduleContext.getAssets().open("fingerprint_custom.png")) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    cached = BitmapFactory.decodeStream(stream, null, options);
                }
                if (cached == null) throw new IllegalStateException("fingerprint_custom.png decoded to null");
                customBitmap = cached;
                XposedBridge.log(TAG + "custom artwork loaded " + cached.getWidth() + "x" + cached.getHeight());
                return cached;
            } catch (Throwable t) {
                if (!bitmapFailureLogged) {
                    bitmapFailureLogged = true;
                    XposedBridge.log(TAG + "custom artwork unavailable: " + t);
                }
                return null;
            }
        }
    }

    private static void hookFingerprintGlyphReplacement() {
        try {
            int count = XposedBridge.hookAllMethods(TextView.class, "setText", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        if (!(p.thisObject instanceof TextView)) return;
                        if (p.args == null || p.args.length == 0 || !(p.args[0] instanceof CharSequence)) return;
                        if (((CharSequence) p.args[0]).toString().indexOf(FINGERPRINT_GLYPH) < 0) return;
                        TextView view = (TextView) p.thisObject;
                        CharSequence current = view.getText();
                        if (current == null) return;

                        String plain = current.toString();
                        if (plain.indexOf(FINGERPRINT_GLYPH) < 0) return;

                        Bitmap bitmap = loadCustomBitmap(view.getContext());
                        if (bitmap == null) return;

                        SpannableStringBuilder replacement = new SpannableStringBuilder(current);
                        int cursor = 0;
                        int replaced = 0;
                        while (true) {
                            String value = replacement.toString();
                            int index = value.indexOf(FINGERPRINT_GLYPH, cursor);
                            if (index < 0) break;

                            float textSize = view.getTextSize();
                            if (textSize < 1f) textSize = 32f * view.getResources().getDisplayMetrics().density;
                            int height = Math.max(1, Math.round(textSize));
                            int width = Math.max(1, Math.round(
                                height * (bitmap.getWidth() / (float) bitmap.getHeight())));

                            BitmapDrawable drawable = new BitmapDrawable(view.getResources(), bitmap);
                            drawable.setBounds(0, 0, width, height);
                            replacement.replace(index, index + 1, "\uFFFC");
                            replacement.setSpan(
                                new ImageSpan(drawable, ImageSpan.ALIGN_BASELINE),
                                index, index + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            cursor = index + 1;
                            replaced++;
                        }

                        if (replaced > 0) {
                            view.setText(replacement);
                            if (!textReplacementLogged) {
                                textReplacementLogged = true;
                                XposedBridge.log(TAG + "REPLACED KeyguardTheme U+E930 glyph in "
                                    + view.getClass().getName() + " count=" + replaced);
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "TextView glyph replacement failed: " + t);
                    }
                }
            }).size();
            XposedBridge.log(TAG + "TextView.setText overloads hooked=" + count);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "TextView hook failed: " + t);
        }

        hookCanvasGlyph();
    }

    private static final class DrawTextCall {
        final String text;
        final float x;
        final float y;
        final Paint paint;

        DrawTextCall(String text, float x, float y, Paint paint) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.paint = paint;
        }
    }

    private static boolean isTargetGlyphDraw(Object[] args) {
        if (args == null || args.length == 0) return false;
        Object raw = args[0];

        if (args.length > 2 && args[1] instanceof Integer && args[2] instanceof Integer) {
            int start = (Integer) args[1];
            int second = (Integer) args[2];
            if (raw instanceof char[]) {
                char[] chars = (char[]) raw;
                return second == 1 && start >= 0 && start < chars.length
                    && chars[start] == FINGERPRINT_GLYPH.charAt(0);
            }
            if (raw instanceof CharSequence) {
                CharSequence chars = (CharSequence) raw;
                return second - start == 1 && start >= 0 && second <= chars.length()
                    && chars.charAt(start) == FINGERPRINT_GLYPH.charAt(0);
            }
            return false;
        }

        if (raw instanceof char[]) {
            char[] chars = (char[]) raw;
            return chars.length == 1 && chars[0] == FINGERPRINT_GLYPH.charAt(0);
        }
        if (raw instanceof CharSequence) {
            CharSequence chars = (CharSequence) raw;
            return chars.length() == 1 && chars.charAt(0) == FINGERPRINT_GLYPH.charAt(0);
        }
        return false;
    }

    private static DrawTextCall parseDrawText(Object[] args) {
        if (args == null || args.length < 4) return null;
        Object rawText = args[0];
        if (!(rawText instanceof String) && !(rawText instanceof CharSequence)
            && !(rawText instanceof char[])) return null;

        int start = 0;
        int end;
        int next = 1;
        if (args.length > 2 && args[1] instanceof Integer && args[2] instanceof Integer) {
            start = (Integer) args[1];
            int second = (Integer) args[2];
            end = rawText instanceof char[] ? start + second : second;
            next = 3;
        } else {
            end = rawText instanceof char[] ? ((char[]) rawText).length : rawText.toString().length();
        }

        String value;
        try {
            if (rawText instanceof char[]) {
                char[] chars = (char[]) rawText;
                if (start < 0 || end < start || end > chars.length) return null;
                value = new String(chars, start, end - start);
            } else {
                String source = rawText.toString();
                if (start < 0 || end < start || end > source.length()) return null;
                value = source.substring(start, end);
            }
        } catch (Throwable ignored) {
            return null;
        }

        Float x = null;
        Float y = null;
        Paint paint = null;
        for (int i = next; i < args.length; i++) {
            Object arg = args[i];
            if (arg instanceof Float) {
                if (x == null) x = (Float) arg;
                else if (y == null) y = (Float) arg;
            } else if (arg instanceof Paint) {
                paint = (Paint) arg;
            }
        }
        if (x == null || y == null || paint == null) return null;
        return new DrawTextCall(value, x, y, paint);
    }

    private static Context currentApplicationContext() {
        try {
            Object app = Class.forName("android.app.ActivityThread")
                .getMethod("currentApplication").invoke(null);
            return app instanceof Context ? (Context) app : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void hookCanvasGlyph() {
        int count = 0;
        try {
            for (Method method : Canvas.class.getDeclaredMethods()) {
                if (!"drawText".equals(method.getName())) continue;
                try {
                    XposedBridge.hookMethod(method, new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) {
                            try {
                                if (!isTargetGlyphDraw(p.args)) return;
                                DrawTextCall call = parseDrawText(p.args);
                                if (call == null || !FINGERPRINT_GLYPH.equals(call.text)) return;

                                Context context = currentApplicationContext();
                                Bitmap bitmap = loadCustomBitmap(context);
                                if (bitmap == null) return;

                                Paint textPaint = call.paint;
                                float top = call.y + textPaint.ascent();
                                float bottom = call.y + textPaint.descent();
                                float width = textPaint.measureText(call.text);
                                float height = bottom - top;
                                if (height <= 0f) height = textPaint.getTextSize();
                                if (width <= 0f) width = height * (bitmap.getWidth() / (float) bitmap.getHeight());

                                RectF target = new RectF(call.x, top, call.x + width, bottom);
                                Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                                bitmapPaint.setAlpha(textPaint.getAlpha());
                                ((Canvas) p.thisObject).drawBitmap(bitmap, null, target, bitmapPaint);
                                p.setResult(null);

                                if (!canvasReplacementLogged) {
                                    canvasReplacementLogged = true;
                                    XposedBridge.log(TAG + "REPLACED Canvas U+E930 drawText glyph");
                                }
                            } catch (Throwable t) {
                                XposedBridge.log(TAG + "Canvas glyph replacement failed: " + t);
                            }
                        }
                    });
                    count++;
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "Canvas.drawText hook skipped: " + t);
                }
            }
            XposedBridge.log(TAG + "Canvas.drawText overloads hooked=" + count);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Canvas hook failed: " + t);
        }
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
