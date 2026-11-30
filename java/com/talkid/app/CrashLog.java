package com.talkid.app;

import android.content.Context;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.FileOutputStream;

/** 捕获未处理异常，写到 files/crash_last.txt，自检面板可读，便于真机排查 */
public class CrashLog {

    private static boolean installed = false;

    public static synchronized void install(Context ctx) {
        if (installed) return;             // 只在进程内装一次，避免 Handler 链无限嵌套 + Activity 泄漏
        installed = true;
        final Context app = ctx.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    PrintWriter pw = new PrintWriter(sw);
                    pw.print("thread=" + t.getName() + "\n");
                    e.printStackTrace(pw);
                    pw.flush();
                    File f = new File(app.getFilesDir(), "crash_last.txt");
                    FileOutputStream out = new FileOutputStream(f);
                    out.write(sw.toString().getBytes("UTF-8"));
                    out.close();
                } catch (Throwable ignored) { }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    public static String read(Context ctx) {
        try {
            File f = new File(ctx.getFilesDir(), "crash_last.txt");
            if (!f.exists()) return "";
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) Math.min(f.length(), 8192)];
            int n = in.read(b);
            in.close();
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable e) {
            return "";
        }
    }
}
