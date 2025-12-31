package com.ipswitcher.app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ipswitcher.app.R;
import com.ipswitcher.app.model.ProxyConfig;

import java.util.ArrayList;
import java.util.List;

public class IPListAdapter extends RecyclerView.Adapter<IPListAdapter.ViewHolder> {
    private List<ProxyConfig> ipList;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onDeleteClick(ProxyConfig config, int position);
        void onEnabledChanged(ProxyConfig config, boolean enabled);
    }

    public IPListAdapter() {
        this.ipList = new ArrayList<>();
    }

    public void setIPList(List<ProxyConfig> list) {
        this.ipList = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void addItem(ProxyConfig config) {
        ipList.add(config);
        notifyItemInserted(ipList.size() - 1);
    }

    public void removeItem(int position) {
        if (position >= 0 && position < ipList.size()) {
            ipList.remove(position);
            notifyItemRemoved(position);
        }
    }

    public void updateItem(int position, ProxyConfig config) {
        if (position >= 0 && position < ipList.size()) {
            ipList.set(position, config);
            notifyItemChanged(position);
        }
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public List<ProxyConfig> getIPList() {
        return new ArrayList<>(ipList);
    }

    public List<ProxyConfig> getEnabledIPs() {
        List<ProxyConfig> enabled = new ArrayList<>();
        for (ProxyConfig config : ipList) {
            if (config.isEnabled()) {
                enabled.add(config);
            }
        }
        return enabled;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ip_list, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ProxyConfig config = ipList.get(position);
        holder.bind(config, position);
    }

    @Override
    public int getItemCount() {
        return ipList.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private TextView tvIP;
        private TextView tvType;
        private TextView tvAuth;
        private CheckBox chkEnabled;
        private ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            tvIP = itemView.findViewById(R.id.tvIP);
            tvType = itemView.findViewById(R.id.tvType);
            tvAuth = itemView.findViewById(R.id.tvAuth);
            chkEnabled = itemView.findViewById(R.id.chkEnabled);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }

        void bind(ProxyConfig config, int position) {
            tvIP.setText(String.format("%s:%d", config.getIpAddress(), config.getPort()));
            tvType.setText(config.getType().getDisplayName());

            boolean hasAuth = config.getUsername() != null && !config.getUsername().isEmpty();
            tvAuth.setText(hasAuth ? "已认证" : "无需认证");
            tvAuth.setTextColor(hasAuth ? 0xFF4CAF50 : 0xFF757575);

            chkEnabled.setChecked(config.isEnabled());
            chkEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    config.setEnabled(isChecked);
                    if (listener != null) {
                        listener.onEnabledChanged(config, isChecked);
                    }
                }
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(config, getAdapterPosition());
                }
            });
        }
    }
}
