package com.ipswitcher.app.model;

public class ProxyConfig {
    private String id;
    private String ipAddress;
    private int port;
    private String username;
    private String password;
    private ProxyType type;
    private boolean enabled;
    private long timestamp;

    public enum ProxyType {
        HTTP("HTTP"),
        HTTPS("HTTPS"),
        SOCKS5("SOCKS5");

        private final String displayName;

        ProxyType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static ProxyType fromString(String value) {
            for (ProxyType type : ProxyType.values()) {
                if (type.name().equalsIgnoreCase(value)) {
                    return type;
                }
            }
            return HTTP;
        }
    }

    public ProxyConfig() {
        this.id = String.valueOf(System.currentTimeMillis());
        this.type = ProxyType.HTTP;
        this.enabled = true;
        this.timestamp = System.currentTimeMillis();
    }

    public ProxyConfig(String ipAddress, int port) {
        this();
        this.ipAddress = ipAddress;
        this.port = port;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public ProxyType getType() {
        return type;
    }

    public void setType(ProxyType type) {
        this.type = type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getDisplayName() {
        return String.format("%s:%d", ipAddress, port);
    }

    public boolean isValid() {
        return ipAddress != null && !ipAddress.isEmpty() && port > 0 && port <= 65535;
    }

    @Override
    public String toString() {
        return "ProxyConfig{" +
                "id='" + id + '\'' +
                ", ipAddress='" + ipAddress + '\'' +
                ", port=" + port +
                ", type=" + type +
                ", enabled=" + enabled +
                '}';
    }
}
