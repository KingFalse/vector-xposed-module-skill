package com.example.vectortoast;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class VectorToastEntry extends XposedModule {
    private static final String TAG = "VectorToastModule";
    private static final AtomicBoolean ATTACH_HOOKED = new AtomicBoolean(false);
    private static final AtomicBoolean NOTIFIED = new AtomicBoolean(false);

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        logInfo("module loaded in process=" + safeProcessName(param));
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        if (!param.isFirstPackage()) {
            return;
        }

        String packageName = param.getPackageName();
        logInfo("package loaded package=" + packageName + " loader=" + param.getDefaultClassLoader());

        if (!ATTACH_HOOKED.compareAndSet(false, true)) {
            return;
        }

        try {
            Method attach = Application.class.getDeclaredMethod("attach", Context.class);
            attach.setAccessible(true);
            hook(attach)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Object arg = chain.getArg(0);
                        if (arg instanceof Context) {
                            notifyInjected((Context) arg, packageName);
                        }
                        return result;
                    });
            logInfo("hooked Application.attach for package=" + packageName);
        } catch (Throwable t) {
            logError("hook Application.attach failed for package=" + packageName, t);
        }
    }

    private void notifyInjected(Context context, String loadedPackageName) {
        if (!NOTIFIED.compareAndSet(false, true)) {
            return;
        }

        Context appContext = context.getApplicationContext();
        Context toastContext = appContext != null ? appContext : context;
        String actualPackageName = safePackageName(toastContext, loadedPackageName);
        String processName = currentProcessName();
        String message = "Vector 注入成功: " + actualPackageName;

        logInfo("injected package=" + actualPackageName
                + " process=" + processName
                + " classLoader=" + context.getClassLoader());

        showToast(toastContext, message);
    }

    private void showToast(Context context, String message) {
        String display = message.length() > 200 ? message.substring(0, 200) + "..." : message;
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                Toast.makeText(context, display, Toast.LENGTH_LONG).show();
            } catch (Throwable t) {
                logError("failed to show toast", t);
            }
        });
    }

    private void logInfo(String message) {
        Log.i(TAG, message);
        try {
            log(Log.INFO, TAG, message);
        } catch (Throwable ignored) {
            // Android logcat is enough if framework logging is unavailable during early startup.
        }
    }

    private void logError(String message, Throwable throwable) {
        Log.e(TAG, message, throwable);
        try {
            log(Log.ERROR, TAG, message, throwable);
        } catch (Throwable ignored) {
            // Keep the target app alive even if framework logging is not attached.
        }
    }

    private static String safeProcessName(XposedModuleInterface.ModuleLoadedParam param) {
        try {
            return param.getProcessName();
        } catch (Throwable ignored) {
            return "<unknown>";
        }
    }

    private static String safePackageName(Context context, String fallback) {
        try {
            String packageName = context.getPackageName();
            return packageName != null ? packageName : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static String currentProcessName() {
        try {
            return Application.getProcessName();
        } catch (Throwable ignored) {
            return "<unknown>";
        }
    }
}
