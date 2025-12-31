package com.ipswitcher.app;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.ipswitcher.app.adapter.IPListAdapter;
import com.ipswitcher.app.model.ProxyConfig;
import com.ipswitcher.app.service.IPSwitcherService;
import com.ipswitcher.app.util.SharedPreferencesHelper;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String ACTION_UPDATE = "com.ipswitcher.app.UPDATE";

    private SharedPreferencesHelper prefsHelper;
    private IPListAdapter adapter;
    private List<ProxyConfig> ipList;

    private TextInputEditText etIPAddress;
    private TextInputEditText etPort;
    private AutoCompleteTextView actvProxyType;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private TextInputEditText etInterval;
    private TextView tvCurrentIP;
    private TextView tvSwitchCount;
    private TextView tvIPListTitle;

    private MaterialButton btnAddIP;
    private MaterialButton btnBatchImport;
    private MaterialButton btnAutoSwitch;
    private MaterialButton btnStopSwitch;
    private MaterialButton btnSwitchIP;
    private MaterialButton btnClearAll;

    private int switchCount = 0;
    private boolean isServiceRunning = false;

    private BroadcastReceiver updateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_UPDATE.equals(intent.getAction())) {
                String currentIP = intent.getStringExtra("current_ip");
                int currentPort = intent.getIntExtra("current_port", 0);
                switchCount = intent.getIntExtra("switch_count", 0);

                tvCurrentIP.setText(String.format("%s:%d", currentIP, currentPort));
                tvSwitchCount.setText(String.format(getString(R.string.switch_count), switchCount));
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefsHelper = new SharedPreferencesHelper(this);
        ipList = new ArrayList<>();

        initViews();
        setupRecyclerView();
        setupProxyTypeSpinner();
        loadSavedData();
        setupListeners();

        // Check if service is running
        isServiceRunning = prefsHelper.isRunning();
        updateServiceButtons();

        // Register broadcast receiver
        IntentFilter filter = new IntentFilter(ACTION_UPDATE);
        registerReceiver(updateReceiver, filter);
    }

    private void initViews() {
        etIPAddress = findViewById(R.id.etIPAddress);
        etPort = findViewById(R.id.etPort);
        actvProxyType = findViewById(R.id.actvProxyType);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etInterval = findViewById(R.id.etInterval);
        tvCurrentIP = findViewById(R.id.tvCurrentIP);
        tvSwitchCount = findViewById(R.id.tvSwitchCount);
        tvIPListTitle = findViewById(R.id.tvIPListTitle);

        btnAddIP = findViewById(R.id.btnAddIP);
        btnBatchImport = findViewById(R.id.btnBatchImport);
        btnAutoSwitch = findViewById(R.id.btnAutoSwitch);
        btnStopSwitch = findViewById(R.id.btnStopSwitch);
        btnSwitchIP = findViewById(R.id.btnSwitchIP);
        btnClearAll = findViewById(R.id.btnClearAll);
    }

    private void setupRecyclerView() {
        adapter = new IPListAdapter();
        adapter.setOnItemClickListener(new IPListAdapter.OnItemClickListener() {
            @Override
            public void onDeleteClick(ProxyConfig config, int position) {
                showDeleteDialog(config, position);
            }

            @Override
            public void onEnabledChanged(ProxyConfig config, boolean enabled) {
                config.setEnabled(enabled);
                prefsHelper.saveIPList(ipList);
            }
        });

        RecyclerView rvIPList = findViewById(R.id.rvIPList);
        rvIPList.setLayoutManager(new LinearLayoutManager(this));
        rvIPList.setAdapter(adapter);
    }

    private void setupProxyTypeSpinner() {
        String[] types = new String[]{
                ProxyConfig.ProxyType.HTTP.getDisplayName(),
                ProxyConfig.ProxyType.HTTPS.getDisplayName(),
                ProxyConfig.ProxyType.SOCKS5.getDisplayName()
        };

        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, types);
        actvProxyType.setAdapter(arrayAdapter);
        actvProxyType.setText(types[0], false);
    }

    private void loadSavedData() {
        ipList = prefsHelper.getIPList();
        adapter.setIPList(ipList);
        updateIPListTitle();

        long savedInterval = prefsHelper.getInterval();
        etInterval.setText(String.valueOf(savedInterval / 1000));
    }

    private void setupListeners() {
        btnAddIP.setOnClickListener(v -> addIP());
        btnBatchImport.setOnClickListener(v -> showBatchImportDialog());
        btnAutoSwitch.setOnClickListener(v -> startAutoSwitch());
        btnStopSwitch.setOnClickListener(v -> stopAutoSwitch());
        btnSwitchIP.setOnClickListener(v -> switchToNextIP());
        btnClearAll.setOnClickListener(v -> showClearAllDialog());
    }

    private void addIP() {
        String ipAddress = etIPAddress.getText().toString().trim();
        String portStr = etPort.getText().toString().trim();
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String typeStr = actvProxyType.getText().toString();

        if (TextUtils.isEmpty(ipAddress)) {
            Toast.makeText(this, R.string.please_enter_ip, Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(portStr)) {
            Toast.makeText(this, R.string.please_enter_port, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int port = Integer.parseInt(portStr);
            if (port <= 0 || port > 65535) {
                Toast.makeText(this, "端口号必须在1-65535之间", Toast.LENGTH_SHORT).show();
                return;
            }

            ProxyConfig config = new ProxyConfig(ipAddress, port);
            config.setType(ProxyConfig.ProxyType.fromString(typeStr));

            if (!TextUtils.isEmpty(username)) {
                config.setUsername(username);
            }
            if (!TextUtils.isEmpty(password)) {
                config.setPassword(password);
            }

            if (config.isValid()) {
                ipList.add(config);
                adapter.setIPList(ipList);
                prefsHelper.saveIPList(ipList);
                updateIPListTitle();
                clearInputFields();
                Toast.makeText(this, R.string.add_success, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "IP配置无效", Toast.LENGTH_SHORT).show();
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "端口号格式错误", Toast.LENGTH_SHORT).show();
        }
    }

    private void showBatchImportDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_batch_import, null);
        EditText etBatchText = dialogView.findViewById(R.id.etBatchText);

        new AlertDialog.Builder(this)
                .setTitle(R.string.batch_import)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String batchText = etBatchText.getText().toString().trim();
                    importBatchIPs(batchText);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void importBatchIPs(String batchText) {
        if (TextUtils.isEmpty(batchText)) {
            return;
        }

        String[] lines = batchText.split("\n");
        int importedCount = 0;

        for (String line : lines) {
            line = line.trim();
            if (TextUtils.isEmpty(line)) {
                continue;
            }

            // Support formats:
            // IP:Port
            // IP:Port:Username:Password
            String[] parts = line.split(":");
            if (parts.length < 2) {
                continue;
            }

            try {
                String ip = parts[0].trim();
                int port = Integer.parseInt(parts[1].trim());

                ProxyConfig config = new ProxyConfig(ip, port);

                if (parts.length >= 3 && !TextUtils.isEmpty(parts[2].trim())) {
                    config.setUsername(parts[2].trim());
                }
                if (parts.length >= 4 && !TextUtils.isEmpty(parts[3].trim())) {
                    config.setPassword(parts[3].trim());
                }

                if (config.isValid()) {
                    ipList.add(config);
                    importedCount++;
                }
            } catch (NumberFormatException e) {
                // Skip invalid lines
            }
        }

        if (importedCount > 0) {
            adapter.setIPList(ipList);
            prefsHelper.saveIPList(ipList);
            updateIPListTitle();
            Toast.makeText(this, String.format(getString(R.string.import_success), importedCount), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "未导入任何有效IP", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteDialog(ProxyConfig config, int position) {
        new AlertDialog.Builder(this)
                .setTitle("删除IP")
                .setMessage("确定要删除 " + config.getDisplayName() + " 吗?")
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    ipList.remove(position);
                    adapter.setIPList(ipList);
                    prefsHelper.saveIPList(ipList);
                    updateIPListTitle();
                    Toast.makeText(this, R.string.delete_success, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showClearAllDialog() {
        if (ipList.isEmpty()) {
            Toast.makeText(this, "列表为空", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("清空全部")
                .setMessage("确定要清空所有IP吗?")
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    ipList.clear();
                    adapter.setIPList(ipList);
                    prefsHelper.saveIPList(ipList);
                    updateIPListTitle();
                    Toast.makeText(this, "已清空全部", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void startAutoSwitch() {
        List<ProxyConfig> enabledIPs = adapter.getEnabledIPs();
        if (enabledIPs.isEmpty()) {
            Toast.makeText(this, "请先添加并启用至少一个IP", Toast.LENGTH_SHORT).show();
            return;
        }

        String intervalStr = etInterval.getText().toString().trim();
        if (TextUtils.isEmpty(intervalStr)) {
            Toast.makeText(this, "请设置切换间隔", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            long interval = Long.parseLong(intervalStr) * 1000;
            prefsHelper.saveInterval(interval);

            Intent serviceIntent = new Intent(this, IPSwitcherService.class);
            serviceIntent.putExtra("interval", interval);
            startForegroundService(serviceIntent);

            isServiceRunning = true;
            updateServiceButtons();
            Toast.makeText(this, "已启动自动切换", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "间隔时间格式错误", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAutoSwitch() {
        Intent serviceIntent = new Intent(this, IPSwitcherService.class);
        stopService(serviceIntent);

        isServiceRunning = false;
        prefsHelper.saveRunningState(false);
        updateServiceButtons();
        Toast.makeText(this, "已停止自动切换", Toast.LENGTH_SHORT).show();
    }

    private void switchToNextIP() {
        List<ProxyConfig> enabledIPs = adapter.getEnabledIPs();
        if (enabledIPs.isEmpty()) {
            Toast.makeText(this, "请先添加并启用至少一个IP", Toast.LENGTH_SHORT).show();
            return;
        }

        int currentIndex = prefsHelper.getCurrentIndex();
        int nextIndex = (currentIndex + 1) % enabledIPs.size();
        ProxyConfig nextIP = enabledIPs.get(nextIndex);

        tvCurrentIP.setText(nextIP.getDisplayName());
        switchCount++;
        tvSwitchCount.setText(String.format(getString(R.string.switch_count), switchCount));

        prefsHelper.saveCurrentIndex(nextIndex);
        Toast.makeText(this, "已切换到: " + nextIP.getDisplayName(), Toast.LENGTH_SHORT).show();
    }

    private void clearInputFields() {
        etIPAddress.setText("");
        etPort.setText("");
        etUsername.setText("");
        etPassword.setText("");
        actvProxyType.setText(ProxyConfig.ProxyType.HTTP.getDisplayName(), false);
    }

    private void updateIPListTitle() {
        tvIPListTitle.setText(String.format(getString(R.string.total_ips), ipList.size()));
    }

    private void updateServiceButtons() {
        btnAutoSwitch.setEnabled(!isServiceRunning);
        btnStopSwitch.setEnabled(isServiceRunning);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(updateReceiver);
    }
}
