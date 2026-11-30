package com.talkid.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/** 接收系统安装器（PackageInstaller 会话）的安装结果 */
public class InstallReceiver extends BroadcastReceiver {

    public static final String ACTION_RESULT = "com.talkid.app.INSTALL_RESULT";

    @Override public void onReceive(Context ctx, Intent intent) {
        if (intent == null || !ACTION_RESULT.equals(intent.getAction())) return;
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { ctx.startActivity(confirm); } catch (Exception ignored) { }
            }
            return;
        }
        if (status == PackageInstaller.STATUS_SUCCESS) {
            Toast.makeText(ctx, "更新完成，重新打开就是新版本了", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(ctx, "没装上：" + (msg == null ? "错误码 " + status : msg),
                Toast.LENGTH_LONG).show();
    }
}
