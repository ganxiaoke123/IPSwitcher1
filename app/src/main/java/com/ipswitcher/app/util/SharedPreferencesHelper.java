package com.ipswitcher.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.ipswitcher.app.model.ProxyConfig;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class SharedPreferencesHelper {
    private static final String PREFS_NAME = "ip_switcher_prefs";
    private static final String KEY_IP_LIST = "ip_list";
    private static final String KEY_INTERVAL = "switch_interval";
    private static final String KEY_CURRENT_INDEX = "current_index";
    private static final String KEY_IS_RUNNING = "is_running";

    private final SharedPreferences prefs;
    private final Gson gson;

    public SharedPreferencesHelper(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    public void saveIPList(List<ProxyConfig> list) {
        String json = gson.toJson(list);
        prefs.edit().putString(KEY_IP_LIST, json).apply();
    }

    public List<ProxyConfig> getIPList() {
        String json = prefs.getString(KEY_IP_LIST, null);
        if (json != null) {
            Type type = new TypeToken<List<ProxyConfig>>() {}.getType();
            List<ProxyConfig> list = gson.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        }
        return new ArrayList<>();
    }

    public void saveInterval(long interval) {
        prefs.edit().putLong(KEY_INTERVAL, interval).apply();
    }

    public long getInterval() {
        return prefs.getLong(KEY_INTERVAL, 30);
    }

    public void saveCurrentIndex(int index) {
        prefs.edit().putInt(KEY_CURRENT_INDEX, index).apply();
    }

    public int getCurrentIndex() {
        return prefs.getInt(KEY_CURRENT_INDEX, 0);
    }

    public void saveRunningState(boolean isRunning) {
        prefs.edit().putBoolean(KEY_IS_RUNNING, isRunning).apply();
    }

    public boolean isRunning() {
        return prefs.getBoolean(KEY_IS_RUNNING, false);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
