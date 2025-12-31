package com.ipswitcher.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import com.ipswitcher.app.MainActivity;
import com.ipswitcher.app.R;
import com.ipswitcher.app.model.ProxyConfig;
import com.ipswitcher.app.util.SharedPreferencesHelper;

import java.util.ArrayList;
import java.util.List;

public class IPSwitcherService extends Service {
    private static final String CHANNEL_ID = "IPSwitcherChannel";
    private static final int NOTIFICATION_ID = 1001;
    private static final String ACTION_STOP = "com.ipswitcher.app.STOP";
    private static final String ACTION_UPDATE = "com.ipswitcher.app.UPDATE";

    private Handler handler;
    private Runnable runnable;
    private SharedPreferencesHelper prefsHelper;
    private int currentIndex = 0;
    private long interval = 30000; // 30 seconds
    private int switchCount = 0;
    private List<ProxyConfig> enabledIPs;
    private boolean isRunning = false;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        prefsHelper = new SharedPreferencesHelper(this);
        createNotificationChannel();
        enabledIPs = new ArrayList<>();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.hasExtra("interval")) {
            interval = intent.getLongExtra("interval", 30000);
        }

        loadIPs();
        startSwitching();

        return START_STICKY;
    }

    private void loadIPs() {
        List<ProxyConfig> allIPs = prefsHelper.getIPList();
        enabledIPs.clear();
        for (ProxyConfig config : allIPs) {
            if (config.isEnabled()) {
                enabledIPs.add(config);
            }
        }
    }

    private void startSwitching() {
        if (enabledIPs.isEmpty()) {
            stopSelf();
            return;
        }

        isRunning = true;
        prefsHelper.saveRunningState(true);
        startForeground(NOTIFICATION_ID, createNotification());

        runnable = new Runnable() {
            @Override
            public void run() {
                if (!isRunning) {
                    return;
                }

                switchToNextIP();
                handler.postDelayed(this, interval);
            }
        };

        // Initial switch
        switchToNextIP();

        // Start periodic switching
        handler.postDelayed(runnable, interval);
    }

    private void switchToNextIP() {
        if (enabledIPs.isEmpty()) {
            return;
        }

        currentIndex = (currentIndex + 1) % enabledIPs.size();
        ProxyConfig currentIP = enabledIPs.get(currentIndex);
        switchCount++;

        // Apply proxy settings (this would need root or VPN Service)
        applyProxySettings(currentIP);

        updateNotification();
        prefsHelper.saveCurrentIndex(currentIndex);

        // Broadcast update
        Intent broadcast = new Intent(ACTION_UPDATE);
        broadcast.putExtra("current_ip", currentIP.getIpAddress());
        broadcast.putExtra("current_port", currentIP.getPort());
        broadcast.putExtra("switch_count", switchCount);
        sendBroadcast(broadcast);
    }

    private void applyProxySettings(ProxyConfig config) {
        // Note: Real proxy switching requires:
        // 1. Root access to modify system settings
        // 2. Or VPN Service to route traffic
        // This is a simulation for demonstration
        
        // In a real implementation, you would:
        // - Use VPNService to create a VPN tunnel
        // - Route traffic through the proxy
        // - Or use root to set proxy via Settings.Global
        
        android.util.Log.d("IPSwitcher", "Switching to proxy: " + config.getIpAddress() + ":" + config.getPort());
    }

    private Notification createNotification() {
        Intent stopIntent = new Intent(this, IPSwitcherService.class);
        stopIntent.setAction(ACTION_STOP);

        PendingIntent stopPendingIntent = PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.switching_service_running))
                .setContentText(getString(R.string.switching))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(contentPendingIntent)
                .addAction(R.drawable.ic_stop, getString(R.string.stop_switch), stopPendingIntent)
                .setOngoing(true);

        return builder.build();
    }

    private void updateNotification() {
        if (enabledIPs.isEmpty()) {
            return;
        }

        ProxyConfig currentIP = enabledIPs.get(currentIndex);

        Intent stopIntent = new Intent(this, IPSwitcherService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent contentPendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.switching_service_running))
                .setContentText(String.format("%s: %s:%d (%s: %d)",
                        getString(R.string.current_ip),
                        currentIP.getIpAddress(),
                        currentIP.getPort(),
                        getString(R.string.switch_count),
                        switchCount))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(contentPendingIntent)
                .addAction(R.drawable.ic_stop, getString(R.string.stop_switch), stopPendingIntent)
                .setOngoing(true)
                .build();

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.notify(NOTIFICATION_ID, notification);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "IP Switcher Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("IP自动切换服务通知");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopSwitching();
    }

    private void stopSwitching() {
        isRunning = false;
        prefsHelper.saveRunningState(false);

        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.cancel(NOTIFICATION_ID);
    }
}
