/*
 * 小蓝ADB (xiaolan.root) - modified version of Dirty2Adb 4.7
 * Original Dirty2Adb author: 青; original DFRoot author: @diabl0w
 * Modifications released under GNU GPL v2.0 (GPL-2.0). See LICENSE.
 */
package xiaolan.root;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements IReporter {
    private static final int BLUE_TOP = 0xFF3BA4FF;
    private static final int BLUE_BOTTOM = 0xFF0B63E5;
    private static final int GRAY_TOP = 0xFF9AA3B2;
    private static final int GRAY_BOTTOM = 0xFF5E6777;
    private static final int RING_BLUE = 0xFF3BA4FF;
    private static final int RING_GRAY = 0xFF9AA3B2;

    private static final int[] BLUE_BODY = {
            0xE6EAF7FF, 0xD466C2FF, 0xE01E88FF, 0xEB0A5AD0, 0xE6063FA8};
    private static final int[] GRAY_BODY = {
            0xE6F1F4F8, 0xD4C9D0DB, 0xE09AA3B2, 0xEB6E7786, 0xE65E6777};
    private static final int[] BLUE_SHADE = {0x00000000, 0x00000000, 0x3300102A};
    private static final int[] GRAY_SHADE = {0x00000000, 0x00000000, 0x33161C26};

    // 蒲公英自动更新所需的密钥请配置在 PrivateConfig.java（仓库中默认为空，不随源码公开）。
    private static final String PGYER_API_KEY = PrivateConfig.PGYER_API_KEY;
    private static final String PGYER_APP_KEY = PrivateConfig.PGYER_APP_KEY;
    private static final String UPDATE_ACTION = "xiaolan.root.action.INSTALL_RESULT";

    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final Executor mExec = Executors.newSingleThreadExecutor();
    private final ArgbEvaluator argb = new ArgbEvaluator();

    private Context mDeCtx;
    private Button btnToggle;
    private View ringView;
    private View pulseRing;
    private View pulseRing2;
    private TextView tvStatus;
    private TextView tvVersionCenter;
    private TextView tvAttribution;
    private ScrollView outputScroll;
    private TextView outputView;
    private Spinner spinnerSuManager;

    private LayerDrawable btnLayer;
    private GradientDrawable dropBody;
    private GradientDrawable dropShade;
    private GradientDrawable dropHighlight;
    private GradientDrawable dropGlint;
    private GradientDrawable dropRim;
    private GradientDrawable dropShadow1;
    private GradientDrawable dropShadow2;
    private GradientDrawable ringDrawable;
    private GradientDrawable pulseDrawable1;
    private GradientDrawable pulseDrawable2;
    private int ringStrokePx;

    private int[] bodyColors = BLUE_BODY.clone();
    private int[] shadeColors = BLUE_SHADE.clone();
    private int curRing = RING_BLUE;
    private boolean portOpen = false;
    private boolean busy = false;
    private ObjectAnimator ringAnim;

    private AlertDialog progressDialog;
    private ProgressBar progressBar;
    private boolean waitingInstallPermission = false;
    private String pendingDownloadUrl;
    private BroadcastReceiver installReceiver;

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }

    private GradientDrawable radialDrop(int[] colors, float radiusPx, float cx, float cy) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        d.setGradientRadius(radiusPx);
        d.setGradientCenter(cx, cy);
        d.setColors(colors);
        return d;
    }

    private void buildDropDrawable() {
        float r = dp(85);
        dropShadow2 = new GradientDrawable();
        dropShadow2.setShape(GradientDrawable.OVAL);
        dropShadow2.setColor(0x1205122E);
        dropShadow1 = new GradientDrawable();
        dropShadow1.setShape(GradientDrawable.OVAL);
        dropShadow1.setColor(0x2605122E);

        dropBody = radialDrop(BLUE_BODY, r * 1.12f, 0.38f, 0.28f);
        dropShade = radialDrop(BLUE_SHADE, r * 0.92f, 0.72f, 0.74f);
        dropHighlight = radialDrop(
                new int[]{0xF2FFFFFF, 0x80FFFFFF, 0x00FFFFFF}, r * 0.40f, 0.5f, 0.5f);
        dropGlint = radialDrop(
                new int[]{0x99FFFFFF, 0x00FFFFFF}, r * 0.32f, 0.5f, 0.5f);

        dropRim = new GradientDrawable();
        dropRim.setShape(GradientDrawable.OVAL);
        dropRim.setColor(0x00000000);
        dropRim.setStroke(Math.max(1, dpInt(1.8f)), 0xB3FFFFFF);

        btnLayer = new LayerDrawable(new Drawable[]{
                dropShadow2, dropShadow1, dropBody, dropShade,
                dropHighlight, dropGlint, dropRim});
        btnLayer.setLayerInset(0, dpInt(4), dpInt(9), dpInt(4), 0);
        btnLayer.setLayerInset(1, dpInt(9), dpInt(13), dpInt(9), 0);
        btnLayer.setLayerInset(2, dpInt(2), 0, dpInt(2), dpInt(8));
        btnLayer.setLayerInset(3, dpInt(2), 0, dpInt(2), dpInt(8));
        btnLayer.setLayerInset(4, dpInt(34), dpInt(20), dpInt(80), dpInt(106));
        btnLayer.setLayerInset(5, dpInt(102), dpInt(106), dpInt(34), dpInt(26));
        btnLayer.setLayerInset(6, dpInt(2), 0, dpInt(2), dpInt(8));
        btnToggle.setBackground(btnLayer);
        btnToggle.setPadding(0, 0, 0, dpInt(6));
    }

    private GradientDrawable makeRing(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0x00000000);
        d.setStroke(ringStrokePx, color);
        return d;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mDeCtx = createDeviceProtectedStorageContext();
        setContentView(R.layout.activity_main);
        if (getActionBar() != null) {
            getActionBar().hide();
        }
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        ringStrokePx = Math.max(2, Math.round(dp(2.5f)));

        btnToggle = (Button) findViewById(R.id.btnToggle);
        ringView = findViewById(R.id.ringView);
        pulseRing = findViewById(R.id.pulseRing);
        pulseRing2 = findViewById(R.id.pulseRing2);
        tvStatus = (TextView) findViewById(R.id.tvStatus);
        tvVersionCenter = (TextView) findViewById(R.id.tvVersionCenter);
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            tvVersionCenter.setText("v" + pi.versionName);
        } catch (Exception e) {
            tvVersionCenter.setText("");
        }
        tvAttribution = (TextView) findViewById(R.id.tvAttribution);
        tvAttribution.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLicenseDialog();
            }
        });
        outputScroll = (ScrollView) findViewById(R.id.outputScroll);
        outputView = (TextView) findViewById(R.id.outputView);
        spinnerSuManager = (Spinner) findViewById(R.id.spinnerSuManager);
        spinnerSuManager.setVisibility(View.GONE);

        buildDropDrawable();
        ringDrawable = makeRing(RING_BLUE);
        pulseDrawable1 = makeRing(RING_BLUE);
        pulseDrawable2 = makeRing(RING_BLUE);
        setRingColors(RING_BLUE);
        ringView.setBackground(ringDrawable);
        pulseRing.setBackground(pulseDrawable1);
        pulseRing2.setBackground(pulseDrawable2);
        ringView.setAlpha(0.45f);

        btnToggle.setTextColor(Color.BLACK);
        btnToggle.setText("开启 5555");
        tvStatus.setText("端口已关闭");
        tvStatus.setTextColor(Color.BLACK);

        btnToggle.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    v.animate().cancel();
                    v.animate().scaleX(0.93f).scaleY(0.93f)
                            .setDuration(90)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    if (!busy) {
                        v.animate().scaleX(1f).scaleY(1f)
                                .setDuration(200)
                                .setInterpolator(new OvershootInterpolator(2.0f))
                                .start();
                    }
                }
                return false;
            }
        });
        btnToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onToggleClicked();
            }
        });

        registerInstallReceiver();
        refreshPortState();
        checkForUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!busy) {
            refreshPortState();
        }
        if (waitingInstallPermission && canRequestPackageInstalls()) {
            waitingInstallPermission = false;
            if (pendingDownloadUrl != null) {
                startDownload(pendingDownloadUrl);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (installReceiver != null) {
            try {
                unregisterReceiver(installReceiver);
            } catch (Exception ignored) {
            }
        }
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    private void showLicenseDialog() {
        String license;
        try {
            InputStream is = getAssets().open("LICENSE");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            is.close();
            license = bos.toString("UTF-8");
        } catch (Exception e) {
            license = "GNU General Public License v2.0\n" + e;
        }
        String header = "小蓝ADB（xiaolan.root）是 Dirty2Adb 4.7 的修改版。\n"
                + "原作者：青（Dirty2Adb）；原 DFRoot 作者：@diabl0w。\n"
                + "本修改版依据 GNU General Public License v2.0（GPL-2.0）开源发布，不提供任何担保。\n"
                + "完整许可文本如下：\n\n";
        new AlertDialog.Builder(this)
                .setTitle("开源许可 · GPL-2.0")
                .setMessage(header + license)
                .setPositiveButton("关闭", null)
                .show();
    }

    /* ------------------------- port toggle ------------------------- */

    private void refreshPortState() {
        mExec.execute(new Runnable() {
            @Override
            public void run() {
                final boolean open = ExploitRunner.isAdbPortOpen();
                mMain.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!busy) {
                            applyState(open, false);
                        }
                    }
                });
            }
        });
    }

    private void onToggleClicked() {
        if (busy) {
            return;
        }
        final boolean closing = portOpen;
        busy = true;
        btnToggle.setEnabled(false);
        btnToggle.setText(closing ? "正在关闭…" : "正在开启…");
        startBusyAnimation();
        outputView.setText("");
        outputScroll.setVisibility(View.GONE);

        mExec.execute(new Runnable() {
            @Override
            public void run() {
                int rc;
                try {
                    if (closing) {
                        rc = ExploitRunner.closePort(mDeCtx, MainActivity.this);
                        if (ExploitRunner.isAdbPortOpen()) {
                            ExploitRunner.reportCloseFailure(MainActivity.this, rc);
                        }
                    } else {
                        rc = ExploitRunner.run(mDeCtx, MainActivity.this);
                        if (!ExploitRunner.isAdbPortOpen()) {
                            ExploitRunner.reportOpenFailure(MainActivity.this, rc);
                            report("[自动修复] 正在清理残留守卫文件（/dev/xo）并重试开启…\n");
                            try {
                                rc = ExploitRunner.cleanupGuards(mDeCtx, MainActivity.this);
                            } catch (Exception ce) {
                                report("[自动修复] 清理步骤异常：" + ce + "\n");
                            }
                            try {
                                Thread.sleep(2500);
                            } catch (InterruptedException ignored) {
                            }
                            try {
                                rc = ExploitRunner.run(mDeCtx, MainActivity.this);
                            } catch (Exception re) {
                                report("[自动修复] 重试开启异常：" + re + "\n");
                                rc = -1;
                            }
                            if (ExploitRunner.isAdbPortOpen()) {
                                report("\n✅ 自动修复成功：已清理守卫并开启 ADB 5555\n");
                            } else {
                                ExploitRunner.reportOpenFailure(MainActivity.this, rc);
                                String p = ExploitRunner.readProp("service.adb.tcp.port");
                                String a = ExploitRunner.readProp("init.svc.adbd");
                                report("❌ 自动修复仍失败：5555 未监听（service.adb.tcp.port="
                                        + p + "，adbd=" + a + "）。请重启手机后重试，或查看 logcat 的 dfroot 日志。\n");
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e("dfroot", "toggle exception", e);
                    report("\nexception: " + e + "\n");
                    rc = -1;
                }
                final boolean nowOpen = ExploitRunner.isAdbPortOpen();
                final int finalRc = rc;
                mMain.post(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        btnToggle.setEnabled(true);
                        applyState(nowOpen, true);
                        String msg;
                        if (!closing) {
                            msg = nowOpen ? "ADB TCP 5555 已开启" : "开启失败：请查看日志输出";
                        } else {
                            msg = !nowOpen ? "ADB TCP 5555 已关闭" : "关闭失败：请查看日志输出";
                        }
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                        if (!closing && nowOpen && finalRc == 0) {
                            openShizukuIfExists();
                        }
                    }
                });
            }
        });
    }

    private void openShizukuIfExists() {
        try {
            Intent intent = getPackageManager()
                    .getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (intent != null) {
                startActivity(intent);
            }
        } catch (Exception e) {
            // ignore
        }
    }

    private void setRingColors(int color) {
        int ringColor = (color & 0x00FFFFFF) | 0x99000000;
        int pulseColor = (color & 0x00FFFFFF) | 0x80000000;
        ringDrawable.setStroke(ringStrokePx, ringColor);
        pulseDrawable1.setStroke(ringStrokePx, pulseColor);
        pulseDrawable2.setStroke(ringStrokePx, pulseColor);
    }

    private int[] blendColors(int[] from, int[] to, float f) {
        int[] out = new int[from.length];
        for (int i = 0; i < from.length; i++) {
            out[i] = blend(from[i], to[i], f);
        }
        return out;
    }

    private int blend(int from, int to, float f) {
        return (Integer) argb.evaluate(f, from, to);
    }

    private void applyState(boolean open, boolean animate) {
        portOpen = open;
        btnToggle.setText(open ? "关闭 5555" : "开启 5555");
        tvStatus.setText(open ? "端口已开启" : "端口已关闭");
        final int[] targetBody = open ? GRAY_BODY : BLUE_BODY;
        final int[] targetShade = open ? GRAY_SHADE : BLUE_SHADE;
        final int targetRing = open ? RING_GRAY : RING_BLUE;

        if (!animate) {
            bodyColors = targetBody.clone();
            shadeColors = targetShade.clone();
            curRing = targetRing;
            dropBody.setColors(bodyColors);
            dropShade.setColors(shadeColors);
            setRingColors(curRing);
            tvStatus.setTextColor(Color.BLACK);
            tvStatus.setAlpha(1f);
            tvStatus.setTranslationY(0f);
            btnToggle.setScaleX(1f);
            btnToggle.setScaleY(1f);
            btnToggle.setAlpha(1f);
            if (open) {
                startBreathing();
            } else {
                stopBreathing();
            }
            return;
        }

        final int[] fromBody = bodyColors.clone();
        final int[] fromShade = shadeColors.clone();
        final int fromRing = curRing;
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(480);
        va.setInterpolator(new AccelerateDecelerateInterpolator());
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float f = (Float) animation.getAnimatedValue();
                bodyColors = blendColors(fromBody, targetBody, f);
                shadeColors = blendColors(fromShade, targetShade, f);
                curRing = blend(fromRing, targetRing, f);
                dropBody.setColors(bodyColors);
                dropShade.setColors(shadeColors);
                setRingColors(curRing);
            }
        });
        va.start();

        btnToggle.animate().cancel();
        btnToggle.setScaleX(0.80f);
        btnToggle.setScaleY(0.80f);
        btnToggle.setAlpha(1f);
        btnToggle.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(560)
                .setInterpolator(new OvershootInterpolator(3.2f))
                .start();

        tvStatus.animate().cancel();
        tvStatus.setTextColor(Color.BLACK);
        tvStatus.setAlpha(0f);
        tvStatus.setTranslationY(dp(8));
        tvStatus.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(90)
                .setDuration(300)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        playWave(pulseRing, 0, targetRing);
        playWave(pulseRing2, 140, targetRing);

        if (open) {
            startBreathing();
        } else {
            stopBreathing();
        }
    }

    private void playWave(final View v, long delay, int color) {
        v.animate().cancel();
        v.setVisibility(View.VISIBLE);
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setAlpha(0.70f);
        v.animate()
                .scaleX(1.42f)
                .scaleY(1.42f)
                .alpha(0f)
                .setStartDelay(delay)
                .setDuration(650)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.setVisibility(View.INVISIBLE);
                    }
                })
                .start();
    }

    private void startBreathing() {
        if (ringAnim != null) {
            ringAnim.cancel();
        }
        ringView.setAlpha(1f);
        ringView.setScaleX(1f);
        ringView.setScaleY(1f);
        ringAnim = ObjectAnimator.ofPropertyValuesHolder(ringView,
                PropertyValuesHolder.ofFloat("alpha", 1f, 0.28f),
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.07f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.07f));
        ringAnim.setStartDelay(420);
        ringAnim.setDuration(1100);
        ringAnim.setRepeatCount(ValueAnimator.INFINITE);
        ringAnim.setRepeatMode(ValueAnimator.REVERSE);
        ringAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        ringAnim.start();
    }

    private void stopBreathing() {
        if (ringAnim != null) {
            ringAnim.cancel();
            ringAnim = null;
        }
        ringView.setAlpha(0.45f);
        ringView.setScaleX(1f);
        ringView.setScaleY(1f);
    }

    private void startBusyAnimation() {
        btnToggle.animate().cancel();
        btnToggle.animate()
                .scaleX(0.92f)
                .scaleY(0.92f)
                .alpha(0.66f)
                .setDuration(160)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    @Override
    public void report(String s) {
        Log.i("dfroot", s.trim());
        mMain.post(new Runnable() {
            @Override
            public void run() {
                if (outputScroll.getVisibility() != View.VISIBLE) {
                    outputScroll.setVisibility(View.VISIBLE);
                    outputScroll.setAlpha(0f);
                    outputScroll.animate().alpha(1f).setDuration(220).start();
                }
                outputView.append(s);
                outputScroll.post(new Runnable() {
                    @Override
                    public void run() {
                        outputScroll.fullScroll(View.FOCUS_DOWN);
                    }
                });
            }
        });
    }

    /* ------------------------- in-app update ------------------------- */

    private void registerInstallReceiver() {
        installReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                        PackageInstaller.STATUS_FAILURE);
                if (status == -1) {
                    Intent confirm = intent.getParcelableExtra("android.content.pm.extra.INTENT");
                    if (confirm != null) {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        tvStatus.setText("等待系统安装确认…");
                        startActivity(confirm);
                    } else {
                        tvStatus.setText("缺少系统安装确认界面");
                    }
                    return;
                }
                if (status == PackageInstaller.STATUS_SUCCESS) {
                    tvStatus.setText("更新安装成功");
                    Toast.makeText(MainActivity.this, "更新安装成功", Toast.LENGTH_LONG).show();
                } else {
                    String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                    if (msg == null || msg.isEmpty()) {
                        msg = "status=" + status;
                    }
                    tvStatus.setText("安装未完成：" + msg);
                    Toast.makeText(MainActivity.this, "安装未完成：" + msg, Toast.LENGTH_LONG).show();
                }
            }
        };
        IntentFilter filter = new IntentFilter(UPDATE_ACTION);
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                Context.class.getMethod("registerReceiver", BroadcastReceiver.class,
                        IntentFilter.class, int.class).invoke(this, installReceiver, filter, 4);
            } catch (Exception e) {
                registerReceiver(installReceiver, filter);
            }
        } else {
            registerReceiver(installReceiver, filter);
        }
    }

    private boolean canRequestPackageInstalls() {
        try {
            return getPackageManager().canRequestPackageInstalls();
        } catch (Exception e) {
            return false;
        }
    }

    private void checkForUpdate() {
        if (PGYER_API_KEY.isEmpty() || PGYER_APP_KEY.isEmpty()) {
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    long versionCode = 0;
                    try {
                        PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                        versionCode = pi.getLongVersionCode();
                    } catch (Exception ignored) {
                    }
                    URL url = new URL("https://www.pgyer.com/apiv2/app/check");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                    String body = "_api_key=" + URLEncoder.encode(PGYER_API_KEY, "UTF-8")
                            + "&appKey=" + URLEncoder.encode(PGYER_APP_KEY, "UTF-8")
                            + "&buildVersion=" + versionCode;
                    OutputStream os = conn.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.close();
                    if (conn.getResponseCode() != 200) {
                        return;
                    }
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    br.close();
                    JSONObject root = new JSONObject(sb.toString());
                    if (root.optInt("code", -1) != 0) {
                        return;
                    }
                    JSONObject data = root.optJSONObject("data");
                    if (data == null || !data.optBoolean("buildHaveNewVersion", false)) {
                        return;
                    }
                    final String version = data.optString("buildVersion", "");
                    final String desc = data.optString("buildUpdateDescription", "");
                    final String downloadUrl = data.optString("downloadURL", "");
                    if (downloadUrl.isEmpty()) {
                        return;
                    }
                    mMain.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing() && !isDestroyed()) {
                                showUpdateDialog(version, desc, downloadUrl);
                            }
                        }
                    });
                } catch (Exception e) {
                    Log.w("dfroot", "update check failed: " + e);
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }, "update-check").start();
    }

    private void showUpdateDialog(String version, String desc, final String downloadUrl) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        String message = (desc == null || desc.trim().isEmpty())
                ? "正在自动下载并安装更新…"
                : desc.trim() + "\n\n正在自动下载并安装更新…";
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(dp(20));
        container.setPadding(pad, pad, pad, pad);
        TextView tv = new TextView(this);
        tv.setText(message);
        tv.setTextColor(0xFF222222);
        tv.setTextSize(14);
        container.addView(tv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(dp(14));
        container.addView(progressBar, lp);
        progressDialog = new AlertDialog.Builder(this)
                .setTitle("发现新版本 " + version)
                .setView(container)
                .setCancelable(false)
                .create();
        progressDialog.show();
        startUpdate(downloadUrl);
    }

    private void startUpdate(String downloadUrl) {
        pendingDownloadUrl = downloadUrl;
        if (!canRequestPackageInstalls()) {
            waitingInstallPermission = true;
            Toast.makeText(this, "请允许本应用安装未知应用，返回后自动继续", Toast.LENGTH_LONG).show();
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                Toast.makeText(this, "无法打开安装权限设置", Toast.LENGTH_LONG).show();
            }
            return;
        }
        startDownload(downloadUrl);
    }

    private void showProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            return;
        }
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        FrameLayout container = new FrameLayout(this);
        int pad = Math.round(dp(20));
        container.setPadding(pad, pad, pad, pad);
        container.addView(progressBar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        progressDialog = new AlertDialog.Builder(this)
                .setTitle("正在下载更新…")
                .setView(container)
                .setCancelable(false)
                .create();
        progressDialog.show();
    }

    private void dismissProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    private void startDownload(final String downloadUrl) {
        showProgressDialog();
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                FileOutputStream fos = null;
                InputStream in = null;
                try {
                    File outFile = new File(getCacheDir(), "update.apk");
                    if (outFile.exists()) {
                        outFile.delete();
                    }
                    conn = (HttpURLConnection) new URL(downloadUrl).openConnection();
                    conn.setInstanceFollowRedirects(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    int code = conn.getResponseCode();
                    if (code != 200) {
                        throw new Exception("HTTP " + code);
                    }
                    long total = conn.getContentLengthLong();
                    in = conn.getInputStream();
                    fos = new FileOutputStream(outFile);
                    byte[] buf = new byte[16384];
                    long sum = 0;
                    int lastPct = -1;
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                        sum += n;
                        if (total > 0) {
                            int pct = (int) (sum * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                final int showPct = pct;
                                mMain.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (progressBar != null) {
                                            progressBar.setProgress(showPct);
                                        }
                                    }
                                });
                            }
                        }
                    }
                    fos.flush();
                    fos.close();
                    fos = null;
                    in.close();
                    in = null;
                    conn.disconnect();
                    conn = null;
                    final File apk = outFile;
                    mMain.post(new Runnable() {
                        @Override
                        public void run() {
                            dismissProgressDialog();
                            tvStatus.setText("下载完成，正在安装…");
                            installApk(apk);
                        }
                    });
                } catch (final Exception e) {
                    Log.w("dfroot", "update download failed: " + e);
                    if (fos != null) {
                        try { fos.close(); } catch (Exception ignored) {}
                    }
                    if (in != null) {
                        try { in.close(); } catch (Exception ignored) {}
                    }
                    if (conn != null) {
                        conn.disconnect();
                    }
                    mMain.post(new Runnable() {
                        @Override
                        public void run() {
                            dismissProgressDialog();
                            tvStatus.setText("下载失败：" + e.getMessage());
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("更新下载失败")
                                    .setMessage(String.valueOf(e))
                                    .setPositiveButton("确定", null)
                                    .show();
                        }
                    });
                }
            }
        }, "update-download").start();
    }

    private void installApk(File apk) {
        try {
            if (!canRequestPackageInstalls()) {
                startUpdate(pendingDownloadUrl);
                return;
            }
            tvStatus.setText("正在打开安装器…");
            Uri uri = Uri.parse("content://xiaolan.root.updateprovider/update.apk");
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            tvStatus.setText("等待系统安装确认…");
        } catch (Exception e) {
            Log.e("dfroot", "install update failed", e);
            tvStatus.setText("安装失败：" + e);
            try {
                new AlertDialog.Builder(this)
                        .setTitle("启动安装失败")
                        .setMessage(String.valueOf(e))
                        .setPositiveButton("确定", null)
                        .show();
            } catch (Exception ignored) {
            }
        }
    }
}