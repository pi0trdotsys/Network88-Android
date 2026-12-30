package com.example.network88;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.DhcpInfo;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.network88.data.HistoryRepository;
import com.example.network88.data.Measurement;
import com.example.network88.databinding.ActivityMainBinding;
import com.example.network88.speedtest.SpeedTestManager;
import com.example.network88.update.AppUpdater;
import com.example.network88.update.UpdateDialogs;
import com.example.network88.update.UpdateTexts;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.DateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "speed_test_results";
    private static final int NOTIFICATION_ID = 1001;
    private static final String PING_HOST = "google.com";

    private ActivityMainBinding binding;
    private SpeedTestManager speedTestManager;
    private HistoryRepository historyRepository;
    private UpdateDialogs updates;
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AppLanguage.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppSplash.show(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        speedTestManager = new SpeedTestManager();
        historyRepository = new HistoryRepository(this);
        createNotificationChannel();

        binding.runButton.setOnClickListener(v -> startTest());
        binding.historyButton.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            updates = new UpdateDialogs(this, new UpdateTexts(AppLanguage.isPolish(this)));
            binding.updatesButton.setOnClickListener(v -> updates.open());
        } else {
            // Older versions do not trust the server that GitHub sends the APK from (Let's Encrypt, ISRG Root X1).
            binding.updatesButton.setVisibility(View.GONE);
        }

        binding.languageButton.setOnClickListener(v -> chooseLanguage());

        restoreLastResult();

        if (!isOnline()) {
            Toast.makeText(this, R.string.error_offline, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // History may have been cleared while we were away; keep the screen in sync.
        restoreLastResult();
    }

    /** Shows the most recent stored measurement so the screen isn't empty on launch. */
    private void restoreLastResult() {
        List<Measurement> history = historyRepository.load();
        if (history.isEmpty()) {
            return;
        }
        Measurement last = history.get(0);
        binding.textDownloadValue.setText(formatSpeed(last.getDownloadMbps()));
        binding.textUploadValue.setText(formatSpeed(last.getUploadMbps()));
        binding.textPingValue.setText(last.getPingMs() >= 0
                ? getString(R.string.ping_time, AppLanguage.whole(this, last.getPingMs()))
                : getString(R.string.value_placeholder));
        binding.textIpValue.setText(last.getIpAddress().isEmpty()
                ? getString(R.string.value_placeholder) : last.getIpAddress());
        binding.textMaskValue.setText(last.getSubnetMask().isEmpty()
                ? getString(R.string.value_placeholder) : last.getSubnetMask());
        binding.textStatus.setText(getString(R.string.status_last_result,
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT,
                                getResources().getConfiguration().locale)
                        .format(new Date(last.getTimestamp()))));
        binding.runButton.setText(R.string.run_test_again);
        updateGauge(last.getDownloadMbps(), SpeedTestManager.Phase.DOWNLOAD);
    }

    private void startTest() {
        if (!isOnline()) {
            Toast.makeText(this, R.string.error_offline, Toast.LENGTH_LONG).show();
            return;
        }
        if (updateInProgress()) {
            updates.open(); // Its download would spoil the result, and the installation would end the test.
            return;
        }
        askForNotifications();
        setTestingUi(true);
        binding.textStatus.setText(R.string.status_download);
        binding.textDownloadValue.setText(R.string.value_placeholder);
        binding.textUploadValue.setText(R.string.value_placeholder);
        updateGauge(0, SpeedTestManager.Phase.DOWNLOAD);

        speedTestManager.start(new SpeedTestManager.Listener() {
            @Override
            public void onProgress(SpeedTestManager.Phase phase, float percent, double mbps) {
                updateGauge(mbps, phase);
                if (phase == SpeedTestManager.Phase.DOWNLOAD) {
                    binding.textStatus.setText(R.string.status_download);
                    binding.textDownloadValue.setText(formatSpeed(mbps));
                } else {
                    binding.textStatus.setText(R.string.status_upload);
                    binding.textUploadValue.setText(formatSpeed(mbps));
                }
            }

            @Override
            public void onFinished(double downloadMbps, double uploadMbps) {
                binding.textDownloadValue.setText(formatSpeed(downloadMbps));
                binding.textUploadValue.setText(formatSpeed(uploadMbps));
                updateGauge(downloadMbps, SpeedTestManager.Phase.DOWNLOAD);
                finishTest(downloadMbps, uploadMbps);
            }

            @Override
            public void onError(SpeedTestManager.Phase phase, SpeedTestManager.Problem problem) {
                setTestingUi(false);
                binding.textStatus.setText(R.string.status_idle);
                Toast.makeText(MainActivity.this, problem == SpeedTestManager.Problem.INTERRUPTED
                        ? R.string.error_interrupted : R.string.error_unreachable, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Gathers ping / IP / mask off the UI thread, then updates UI, saves history and notifies. */
    private void finishTest(double downloadMbps, double uploadMbps) {
        final String ip = getIpAddress();
        final String mask = getSubnetMask();
        backgroundExecutor.execute(() -> {
            final double pingMs = ping(PING_HOST);
            final long timestamp = System.currentTimeMillis();
            final Measurement measurement = new Measurement(
                    timestamp, downloadMbps, uploadMbps, pingMs, ip, mask);
            historyRepository.add(measurement);

            runOnUiThread(() -> {
                if (binding == null) {
                    return; // The screen was closed during the ping; the result is already in the history.
                }
                binding.textPingValue.setText(pingMs >= 0
                        ? getString(R.string.ping_time, AppLanguage.whole(this, pingMs))
                        : getString(R.string.value_placeholder));
                binding.textIpValue.setText(ip.isEmpty() ? getString(R.string.value_placeholder) : ip);
                binding.textMaskValue.setText(mask.isEmpty() ? getString(R.string.value_placeholder) : mask);
                binding.textStatus.setText(R.string.status_done);
                binding.runButton.setText(R.string.run_test_again);
                setTestingUi(false);
                sendNotification(downloadMbps, uploadMbps, pingMs);
            });
        });
    }

    private void setTestingUi(boolean testing) {
        binding.runButton.setEnabled(!testing);
        binding.runButton.setAlpha(testing ? 0.55f : 1f);
        binding.updatesButton.setEnabled(!testing);
        binding.updatesButton.setAlpha(testing ? 0.55f : 1f);
        binding.languageButton.setEnabled(!testing); // A new language opens the screen again, which would end the test.
        binding.languageButton.setAlpha(testing ? 0.55f : 1f);
        AppUpdater.setBusy(testing); // A download would spoil the result, and installing would end the test.
    }

    private void chooseLanguage() {
        String[] choices = {AppLanguage.SYSTEM, AppLanguage.POLISH, AppLanguage.ENGLISH};
        String[] names = {getString(R.string.language_system),
                getString(R.string.language_polish), getString(R.string.language_english)};
        int current = Arrays.asList(choices).indexOf(AppLanguage.choice(this));
        new AlertDialog.Builder(this)
                .setTitle(R.string.language)
                .setSingleChoiceItems(names, current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != current) {
                        AppLanguage.choose(this, choices[which]);
                        recreate();
                    }
                })
                .show();
    }

    private static boolean updateInProgress() {
        AppUpdater.Phase phase = AppUpdater.state().phase;
        return phase == AppUpdater.Phase.DOWNLOADING || phase == AppUpdater.Phase.INSTALLING;
    }

    /** Pushes a value into the hero gauge, mapping the rate onto the arc (log scale). */
    private void updateGauge(double mbps, SpeedTestManager.Phase phase) {
        int start = ContextCompat.getColor(this, R.color.accent_download);
        int end = ContextCompat.getColor(this, R.color.accent_upload);
        String label = getString(phase == SpeedTestManager.Phase.DOWNLOAD
                ? R.string.label_download : R.string.label_upload);
        binding.speedGauge.setData(formatSpeed(mbps), fractionOf(mbps), label, start, end);
    }

    /** Maps Mbit/s to a 0..1 arc fill on a log scale (1000 Mbps ≈ full). */
    private float fractionOf(double mbps) {
        if (mbps <= 0) {
            return 0f;
        }
        return (float) Math.min(1.0, Math.log10(mbps + 1) / Math.log10(1001.0));
    }

    private String formatSpeed(double mbps) {
        return AppLanguage.decimal(this, mbps);
    }

    public boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        NetworkInfo networkInfo = cm.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }

    public String getIpAddress() {
        WifiManager wifiMgr = (WifiManager)
                getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiMgr == null || wifiMgr.getConnectionInfo() == null) {
            return "";
        }
        int ip = wifiMgr.getConnectionInfo().getIpAddress();
        return ip == 0 ? "" : Formatter.formatIpAddress(ip);
    }

    public String getSubnetMask() {
        WifiManager wifiMgr = (WifiManager)
                getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiMgr == null) {
            return "";
        }
        DhcpInfo dhcp = wifiMgr.getDhcpInfo();
        if (dhcp == null || dhcp.netmask == 0) {
            return "";
        }
        return intToIp(dhcp.netmask);
    }

    /**
     * Pings {@code host} once and returns the round-trip time in milliseconds,
     * or -1 if it could not be determined. Parses the {@code time=<x> ms} token
     * from the ping output instead of relying on fixed buffer offsets.
     */
    public double ping(String host) {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec("/system/bin/ping -c 1 -W 5 " + host);
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }
            process.waitFor();
            Matcher matcher = Pattern.compile("time[=<]([0-9.]+)").matcher(output);
            if (matcher.find()) {
                double ms = Double.parseDouble(matcher.group(1));
                // Guard against bogus values (e.g. the emulator's broken clock
                // reports absurd RTTs); anything out of a sane range is "unknown".
                if (ms >= 0 && ms < 60_000) {
                    return ms;
                }
            }
        } catch (IOException | InterruptedException | NumberFormatException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
        return -1;
    }

    private static String intToIp(int address) {
        // Bitwise mask each octet; DHCP stores the address little-endian.
        return String.format(Locale.US, "%d.%d.%d.%d",
                (address & 0xff),
                (address >> 8 & 0xff),
                (address >> 16 & 0xff),
                (address >> 24 & 0xff));
    }

    /**
     * Android 13 and newer shows notifications only with the user's consent. Without it the test works as usual,
     * and after a refusal the app does not ask again.
     */
    private void askForNotifications() {
        String permission = Manifest.permission.POST_NOTIFICATIONS;
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
                && !ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, 0);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return; // Channels do not exist before Android 8.0.
        }
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(getString(R.string.notif_channel_desc));
        manager.createNotificationChannel(channel);
    }

    private void sendNotification(double downloadMbps, double uploadMbps, double pingMs) {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        String line = pingMs >= 0
                ? getString(R.string.notif_result_ping, formatSpeed(downloadMbps),
                        formatSpeed(uploadMbps), AppLanguage.whole(this, pingMs))
                : getString(R.string.notif_result, formatSpeed(downloadMbps), formatSpeed(uploadMbps));
        String verdict = getString(verdictFor(downloadMbps));

        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0,
                new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(this, R.color.accent_download))
                .setContentTitle(verdict)
                .setContentText(line)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .setBigContentTitle(verdict)
                        .bigText(line + "\n" + getString(R.string.notif_open)))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        manager.notify(NOTIFICATION_ID, builder.build());
    }

    /** A short human verdict on the connection, keyed off download speed. */
    @StringRes
    static int verdictFor(double downloadMbps) {
        if (downloadMbps >= 150) return R.string.verdict_blazing;
        if (downloadMbps >= 50) return R.string.verdict_fast;
        if (downloadMbps >= 15) return R.string.verdict_solid;
        if (downloadMbps >= 5) return R.string.verdict_slow;
        return R.string.verdict_very_slow;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (updates != null) {
            updates.detach();
        }
        AppUpdater.setBusy(false);
        if (speedTestManager != null) {
            speedTestManager.shutdown();
        }
        backgroundExecutor.shutdownNow();
        binding = null;
    }
}
