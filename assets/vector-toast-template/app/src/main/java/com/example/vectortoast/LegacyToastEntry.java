package com.example.vectortoast;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class LegacyToastEntry implements IXposedHookLoadPackage {
    private static final String TAG = "VectorToastModule";
    private static final AtomicBoolean NOTIFIED = new AtomicBoolean(false);

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        Log.i(TAG, "legacy package loaded package=" + lpparam.packageName
                + " process=" + lpparam.processName);

        XposedHelpers.findAndHookMethod(
                Application.class,
                "attach",
                Context.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (!NOTIFIED.compareAndSet(false, true)) {
                            return;
                        }
                        Context context = (Context) param.args[0];
                        Context appContext = context.getApplicationContext();
                        Context toastContext = appContext != null ? appContext : context;
                        String packageName = toastContext.getPackageName();
                        String processName = Application.getProcessName();
                        String message = "Vector 注入成功: " + packageName;

                        Log.i(TAG, "legacy injected package=" + packageName
                                + " process=" + processName
                                + " classLoader=" + context.getClassLoader());

                        showToast(toastContext, message);
                    }
                });
    }

    private void showToast(Context context, String message) {
        String display = message.length() > 200 ? message.substring(0, 200) + "..." : message;
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                Toast.makeText(context, display, Toast.LENGTH_LONG).show();
            } catch (Throwable t) {
                Log.e(TAG, "failed to show toast", t);
            }
        });
    }
}
