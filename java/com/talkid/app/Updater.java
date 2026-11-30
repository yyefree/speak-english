package com.talkid.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;


import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * 在线升级：查 GitHub Release 最新版 → 带进度下载（可断点续传）→ 校验包名/签名/版本 → 拉起系统安装。
 * 服务端没有自建接口，Release 资产就是唯一来源；校验签名保证下载到的不是别人替换的包。
 */
public class Updater {

    private static final String API =
            "https://api.github.com/repos/yyefree/speak-english/releases/latest";
    private static final String PKG = "com.talkid.app";
    private static final long CHECK_INTERVAL_MS = 24L * 3600 * 1000;   // 自动检查一天最多一次

    /** 国内直连 GitHub 经常超时，检查更新依次尝试这几个清单地址（第一个是官方 API） */
    private static final String[] MANIFEST = {
            API,
            "https://ghfast.top/https://raw.githubusercontent.com/yyefree/speak-english/main/docs/version.json",
            "https://gh-proxy.com/https://raw.githubusercontent.com/yyefree/speak-english/main/docs/version.json",
            "https://raw.githubusercontent.com/yyefree/speak-english/main/docs/version.json"
    };
    /** 给 GitHub 资产套的加速前缀，按顺序试 */
    private static final String[] PROXIES = {
            "https://ghfast.top/",      // 实测下载最快
            "https://gh-proxy.com/",
            "https://ghproxy.net/"
    };

    public interface CheckCb {
        void onNewer(Release r);
        void onLatest();
        void onError(String msg);
    }

    public interface ProgressCb {
        /** 切换下载线路时回调（idx 从 1 开始）；host 是线路域名，用于界面提示 */
        default void onRoute(int idx, int routes, String host) { }
        void onProgress(long done, long total);
        void onDone(File apk);
        void onFail(String msg);
    }

    public static class Release {
        public int code;
        public String name;       // v1.4.0
        public String notes;
        public long size;
        public String url;                     // 主地址（GitHub release 资产）
        public java.util.List<String> urls = new java.util.ArrayList<>();   // 依次尝试的下载线路
        public String source = "GitHub";                                   // 清单来源，用于界面提示
    }

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final SharedPreferences sp;

    public Updater(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences("update", Context.MODE_PRIVATE);
        cleanupStale();
    }

    /** 装完后缓存里那份包就没用了；只有版本仍高于当前（还没装成功）才留着续传 */
    private void cleanupStale() {
        try {
            File f = new File(new File(ctx.getCacheDir(), "update"), "speak-english.apk");
            if (!f.exists()) return;
            PackageInfo pi = ctx.getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            int code = pi == null ? 0 : pi.versionCode;
            if (code <= currentCode(ctx)) f.delete();
        } catch (Throwable ignored) {
        }
    }

    // ---------------- 版本信息 ----------------

    public static int currentCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static String currentName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    /** 自动检查节流：一天一次，用户手动点不受限制 */
    public boolean shouldAutoCheck() {
        long last = sp.getLong("last_check", 0);
        return System.currentTimeMillis() - last > CHECK_INTERVAL_MS;
    }

    public void markChecked() {
        sp.edit().putLong("last_check", System.currentTimeMillis()).apply();
    }

    /** 用户点「以后再说」后，这个版本静默提示一次就够了 */
    public String skippedTag() { return sp.getString("skip_tag", ""); }
    public void skipTag(String tag) { sp.edit().putString("skip_tag", tag == null ? "" : tag).apply(); }

    // ---------------- 检查 ----------------

    public void check(CheckCb cb) {
        new Thread(() -> {
            final Release r;
            final String err;
            try {
                r = fetchLatest();
                err = null;
            } catch (Throwable e) {
                ui.post(() -> cb.onError(friendly(e)));
                return;
            }
            ui.post(() -> {
                if (r == null) { cb.onError("更新信息里没找到 apk 下载地址"); return; }
                if (r.code > currentKey(ctx)) cb.onNewer(r);
                else cb.onLatest();
            });
        }, "update-check").start();
    }

    /** 依次尝试官方 API 和备用清单，第一个成功解析的就用 */
    private Release fetchLatest() throws Exception {
        Throwable last = null;
        for (int i = 0; i < MANIFEST.length; i++) {
            try {
                Release r = MANIFEST[i].contains("api.github.com")
                        ? parseGithubRelease(MANIFEST[i])
                        : parseManifestJson(MANIFEST[i]);
                if (r != null) {
                    r.source = i == 0 ? "GitHub" : "备用线路";
                    return r;
                }
            } catch (Throwable e) {
                last = e;
            }
        }
        if (last == null) throw new IOException("所有线路都没拿到更新信息");
        throw new IOException("所有线路都不通：" + last.getMessage());
    }

    /** docs/version.json（jsDelivr / ghproxy 上的副本）：体积小，国内可直连 */
    private Release parseManifestJson(String url) throws Exception {
        HttpURLConnection c = open(url);
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("清单返回 " + code);
            JSONObject o = new JSONObject(readAll(c.getInputStream()));
            String tag = o.optString("versionName", "");
            int vc = o.optInt("versionCode", 0);
            if (parseCode(tag) <= 0) return null;
            Release r = new Release();
            r.name = tag.startsWith("v") ? tag : "v" + tag;
            r.code = parseCode(tag);
            r.size = o.optLong("size", 0);
            r.notes = o.optString("notes", "");
            JSONArray us = o.optJSONArray("urls");
            if (us != null) for (int i = 0; i < us.length(); i++) {
                String u = us.optString(i, "");
                if (u != null && !u.isEmpty()) r.urls.add(u);
            }
            String primary = o.optString("url", "");
            if (r.urls.isEmpty() && !primary.isEmpty()) r.urls.add(primary);
            if (r.urls.isEmpty()) return null;
            r.url = r.urls.get(0);
            return r;
        } finally {
            c.disconnect();
        }
    }

    private Release parseGithubRelease(String api) throws Exception {
        HttpURLConnection c = open(api);
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("GitHub 返回 " + code);
            String body = readAll(c.getInputStream());
            JSONObject o = new JSONObject(body);
            Release r = new Release();
            String tag = o.optString("tag_name", "");
            r.name = tag;
            r.notes = o.optString("body", "");
            r.code = parseCode(tag);
            JSONArray assets = o.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    String n = a.optString("name", "");
                    if (n.endsWith(".apk")) {
                        r.url = a.optString("browser_download_url", "");
                        r.size = a.optLong("size", 0);
                        break;
                    }
                }
            }
            if (r.url == null || r.url.isEmpty()) return null;
            if (r.code <= 0) throw new IOException("解析版本号失败：" + tag);
            r.urls.add(r.url);
            for (String p : PROXIES) r.urls.add(p + r.url);   // 直连不通时套加速前缀
            return r;
        } finally {
            c.disconnect();
        }
    }

    /** v1.4.0 → 10400；v1.3.10 → 10310 */
    static int parseCode(String tag) {
        String t = tag == null ? "" : tag.trim();
        if (t.startsWith("v") || t.startsWith("V")) t = t.substring(1);
        t = t.replaceAll("^(\\d+\\.\\d+\\.\\d+).*$", "$1");   // 去掉 -dev、-beta 之类后缀
        String[] p = t.split("\\.");
        try {
            int major = Integer.parseInt(p[0]);
            int minor = p.length > 1 ? Integer.parseInt(p[1]) : 0;
            int patch = p.length > 2 ? Integer.parseInt(p[2]) : 0;
            return major * 10000 + minor * 100 + patch;
        } catch (Exception e) {
            return 0;
        }
    }

    /** 当前安装版本按版本名算出的可比键，与 parseCode(tag_name) 同一个量纲 */
    static int currentKey(Context c) {
        return parseCode(currentName(c));
    }

    private static String friendly(Throwable e) {
        String m = e == null ? "" : String.valueOf(e.getMessage());
        if (e instanceof java.net.UnknownHostException) return "连不上 GitHub，检查一下网络再试";
        if (m.contains("403")) return "GitHub 限流了，过几分钟再试";
        if (m.contains("timeout") || m.contains("Timeout")) return "请求超时，换个网络再试";
        return "检查更新失败：" + m;
    }

    // ---------------- 下载 ----------------

    /** 更新包落在私有缓存目录，安装时通过 FileProvider 授权给系统安装器 */
    public File apkFile() {
        File dir = new File(ctx.getCacheDir(), "update");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "speak-english.apk");
    }

    public void download(Release r, ProgressCb cb) {
        final File f = apkFile();
        new Thread(() -> {
            try {
                fetchTo(r, f, cb);
                ui.post(() -> {
                    String why = verify(f);
                    if (why == null) cb.onDone(f);
                    else { f.delete(); cb.onFail(why); }
                });
            } catch (Throwable e) {
                ui.post(() -> cb.onFail(friendly(e)));
            }
        }, "update-download").start();
    }

    /** 依次尝试每条线路；某条太慢或报错就换下一条，已下载部分保留用于续传 */
    private void fetchTo(Release r, File f, ProgressCb cb) throws Exception {
        Throwable last = null;
        int total = r.urls.isEmpty() ? 1 : r.urls.size();
        for (int i = 0; i < total; i++) {
            String u = r.urls.isEmpty() ? r.url : r.urls.get(i);
            try {
                fetchFrom(u, r, f, cb, i, total);
                return;
            } catch (Throwable e) {
                last = e;
                // 太慢导致的更换不算失败，继续试下一条
            }
        }
        if (last == null) throw new IOException("所有下载线路都不通");
        throw new IOException("所有下载线路都不通：" + last.getMessage());
    }

    private void fetchFrom(String url, Release r, File f, ProgressCb cb, int idx, int routes) throws Exception {
        cb.onRoute(idx, routes, hostOf(url));
        long have = f.exists() ? f.length() : 0;
        if (r.size > 0 && have == r.size) { cb.onProgress(have, r.size); return; }   // 上次下完了
        if (r.size > 0 && have > r.size) { f.delete(); have = 0; }
        HttpURLConnection c = open(url);
        try {
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int code = c.getResponseCode();
            if (code == 416) { f.delete(); have = 0; c.disconnect(); fetchTo(r, f, cb); return; }
            if (code != 200 && code != 206) throw new IOException("下载失败 HTTP " + code);
            long total = r.size;
            long cl = c.getContentLength();
            if (total <= 0 && cl > 0) total = have + cl;
            boolean append = code == 206 && have > 0;
            InputStream in = c.getInputStream();
            FileOutputStream out = new FileOutputStream(f, append);
            byte[] buf = new byte[64 * 1024];
            long done = append ? have : 0;
            long startAt = System.currentTimeMillis();
            long baseDone = done;
            long lastByteAt = startAt;
            long lastUi = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                done += n;
                long now = System.currentTimeMillis();
                lastByteAt = now;
                // 8 秒还没跑到 250KB，说明这条线路基本不通，换下一条
                if (now - lastByteAt > 8000 || (now - startAt > 8000 && done - baseDone < 250 * 1024)) {
                    out.flush(); out.close(); in.close();
                    throw new IOException("这条线路卡住了（8 秒没进展），换源");
                }
                if (now - lastUi > 300 || done == total) {
                    lastUi = now;
                    final long d = done, t = total;
                    ui.post(() -> cb.onProgress(d, t));
                }
                if (total > 0 && done > total + 1024) throw new IOException("下载体积异常，重试一次");
            }
            out.flush();
            out.close();
            in.close();
            if (total > 0 && f.length() != total) throw new IOException("文件不完整，已下载 " + f.length() + "/" + total);
        } finally {
            c.disconnect();
        }
    }

    /** 从下载地址里取域名，给界面显示用的 */
    private static String hostOf(String url) {
        try {
            String h = new java.net.URI(url).getHost();
            return h == null ? "线路" : h;
        } catch (Exception e) {
            return "线路";
        }
    }

    /** 校验包名、版本、签名（必须是自己这把 key 签的，否则不装） */
    public String verify(File f) {
        try {
            PackageManager pm = ctx.getPackageManager();
            PackageInfo pi = pm.getPackageArchiveInfo(f.getAbsolutePath(), PackageManager.GET_SIGNATURES);
            if (pi == null) return "下载的包损坏，识别不了";
            if (!PKG.equals(pi.packageName)) return "包名不对，拒绝安装";
            if (parseCode(pi.versionName) <= currentKey(ctx) || pi.versionCode <= currentCode(ctx))
                return "版本比当前还旧，拒绝安装";
            Signature[] mine = pm.getPackageInfo(ctx.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            Signature[] theirs = pi.signatures;
            if (mine == null || theirs == null || mine.length == 0 || theirs.length == 0)
                return "读不到签名，拒绝安装";
            String a = sha256(mine[0].toByteArray()), b = sha256(theirs[0].toByteArray());
            if (!a.equals(b)) return "签名和当前版本不一致，已丢弃下载";
            return null;
        } catch (Throwable e) {
            return "校验失败：" + e.getMessage();
        }
    }

    private static String sha256(byte[] d) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] r = md.digest(d);
        StringBuilder sb = new StringBuilder();
        for (byte x : r) sb.append(String.format(Locale.US, "%02x", x));
        return sb.toString();
    }

    // ---------------- 安装 ----------------

    public void install(Activity act, File apk) {
        // 自己给自己升级：走 PackageInstaller 会话，系统会弹「更新」确认，
        // 结果通过 InstallReceiver 回来；比 ACTION_VIEW 更可靠，也不依赖「未知来源」开关。
        try {
            android.content.pm.PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
            android.content.pm.PackageInstaller.SessionParams params =
                    new android.content.pm.PackageInstaller.SessionParams(
                            android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(ctx.getPackageName());
            int id = pi.createSession(params);
            android.content.pm.PackageInstaller.Session session = pi.openSession(id);
            java.io.FileInputStream in = new java.io.FileInputStream(apk);
            java.io.OutputStream out = session.openWrite("base.apk", 0, apk.length());
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            session.fsync(out);
            out.close();
            in.close();
            android.app.PendingIntent done = android.app.PendingIntent.getBroadcast(
                    ctx, id, new Intent(ctx, InstallReceiver.class).setAction(InstallReceiver.ACTION_RESULT),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
            session.commit(done.getIntentSender());
            session.close();
            Toast.makeText(act, "已在系统里排队安装，按提示点「更新」即可", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            // 老设备兜底：走系统安装器
            try {
                Uri uri = Uri.parse("content://" + PKG + ".fileprovider/" + apk.getName());
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(uri, "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception e2) {
                Toast.makeText(act, "安装失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    /** 带进度条的下载对话框；失败可重试（断点续传会接着下） */
    public void downloadWithDialog(Activity act, Release r) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(act, 24), dp(act, 18), dp(act, 24), dp(act, 6));

        TextView status = new TextView(act);
        status.setTextSize(14);
        status.setTextColor(0xFF3D4B60);
        status.setText("准备下载 " + mb(r.size) + " …");
        status.setLineSpacing(dp(act, 3), 1f);
        box.addView(status);

        ProgressBar bar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgress(0);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(act, 8));
        bp.topMargin = dp(act, 14);
        box.addView(bar, bp);

        AlertDialog dlg = new AlertDialog.Builder(act)
                .setTitle("正在下载 " + r.name)
                .setView(box)
                .setNegativeButton("取消", (d, w) -> d.dismiss())
                .setCancelable(false)
                .create();

        final boolean[] cancelled = {false};
        final String[] route = {"", ""};
        final long[] lastDone = {0, 0};
        final long[] lastTime = {System.currentTimeMillis(), 0};
        final long[] speed = {0};
        dlg.setOnDismissListener(d -> cancelled[0] = true);
        dlg.show();

        download(r, new ProgressCb() {
            @Override public void onRoute(int idx, int routes, String host) {
                if (cancelled[0]) return;
                route[0] = host;
                route[1] = routes > 1 ? String.format(Locale.US, "（线路 %d/%d）", idx, routes) : "";
            }

            @Override public void onProgress(long done, long total) {
                if (cancelled[0]) return;
                int p = total > 0 ? (int) (done * 1000 / total) : 0;
                bar.setProgress(p);
                long now = System.currentTimeMillis();
                long ddone = done - lastDone[0];
                if (now - lastTime[0] >= 1000) {
                    speed[0] = ddone * 1000 / Math.max(1, now - lastTime[0]);
                    lastDone[0] = done;
                    lastTime[0] = now;
                }
                String sp = speed[0] > 0 ? String.format(Locale.US, " · %s/s", kb(speed[0])) : "";
                status.setText(String.format(Locale.US, "已下载 %s / %s（%d%%）%s%s\n来源：%s",
                        mb(done), mb(total), p / 10, sp, route[1],
                        route[0].isEmpty() ? "GitHub" : route[0]));
            }

            @Override public void onDone(File apk) {
                if (cancelled[0]) return;
                dlg.dismiss();
                new AlertDialog.Builder(act)
                        .setTitle("下载完成，包已验签")
                        .setMessage("版本 " + r.name + " · " + mb(apk.length()) + "\n安装时选「更新」，进度和收藏都会保留。")
                        .setPositiveButton("立即安装", (d, w) -> install(act, apk))
                        .setNegativeButton("稍后", null)
                        .show();
            }

            @Override public void onFail(String msg) {
                if (cancelled[0]) return;
                dlg.dismiss();
                new AlertDialog.Builder(act)
                        .setTitle("下载没成功")
                        .setMessage(msg + "\n\n再点一次会从断点继续下。")
                        .setPositiveButton("重试", (d, w) -> downloadWithDialog(act, r))
                        .setNegativeButton("算了", null)
                        .show();
            }
        });
    }

    /** 发现新版本的确认框：说明体积和更新内容，别一上来就偷偷下载 185MB */
    public void promptNewVersion(Activity act, Release r) {
        String notes = r.notes == null ? "" : r.notes.trim();
        if (notes.length() > 420) notes = notes.substring(0, 420) + "…";
        String msg = "当前 v" + currentName(act) + " → " + r.name
                + "\n安装包 " + mb(r.size) + "，下载走 Wi-Fi 更省流量。\n\n" + notes;
        new AlertDialog.Builder(act)
                .setTitle("发现新版本")
                .setMessage(msg)
                .setPositiveButton("下载并安装", (d, w) -> downloadWithDialog(act, r))
                .setNegativeButton("以后再说", (d, w) -> skipTag(r.name))
                .show();
    }

    // ---------------- 小工具 ----------------

    /** 速度显示：KB/s 或 MB/s */
    static String kb(long bytesPerSec) {
        if (bytesPerSec >= 1048576) return String.format(Locale.US, "%.1f MB", bytesPerSec / 1048576.0);
        return String.format(Locale.US, "%.0f KB", bytesPerSec / 1024.0);
    }

    static String mb(long bytes) {
        if (bytes <= 0) return "未知大小";
        return String.format(Locale.US, "%.0f MB", bytes / 1048576.0);
    }

    private static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) "
                        + "Chrome/120.0 Mobile Safari/537.36 TalkId/1.0");
        c.setRequestProperty("Accept", "*/*");
        c.setRequestProperty("Accept-Encoding", "identity");
        return c;
    }

    private static String readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }
}
