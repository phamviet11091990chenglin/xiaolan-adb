/*
 * 小蓝ADB (xiaolan.root) - modified version of Dirty2Adb 4.7
 * Original Dirty2Adb author: 青; original DFRoot author: @diabl0w
 * Modifications released under GNU GPL v2.0 (GPL-2.0). See LICENSE.
 */
package xiaolan.root;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.util.Log;

import java.io.File;

public class BootReceiver extends BroadcastReceiver implements IReporter {
    @Override
    public void onReceive(final Context context, Intent intent) {
        if (new File("/dev/df").exists()) {
            Log.i("dfroot", "boot: already hooked, skipping");
            return;
        }
        Log.i("dfroot", "boot: " + intent.getAction());
        final Context de = context.createDeviceProtectedStorageContext();
        PowerManager pm = (PowerManager) context.getSystemService("power");
        final PowerManager.WakeLock wakeLock =
                pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dfroot:boot");
        wakeLock.acquire();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    int rc = ExploitRunner.run(de, BootReceiver.this);
                    Log.i("dfroot", "boot: exploit rc=" + rc);
                } catch (Exception e) {
                    Log.e("dfroot", "boot: exploit exception", e);
                } finally {
                    wakeLock.release();
                }
            }
        }, "dfroot-boot").start();
    }

    @Override
    public void report(String s) {
        Log.i("dfroot", s.trim());
    }
}
