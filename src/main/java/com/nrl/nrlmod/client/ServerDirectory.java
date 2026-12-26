package com.nrl.nrlmod.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.nrl.nrlmod.client.NRLRadioManager.ServerInfo;
import com.nrl.nrlmod.config.ConnectionProfile;
import com.nrl.nrlmod.config.NRLConfig;
import com.nrl.nrlmod.network.NRLHttpClient;
import com.nrl.nrlmod.network.NRLProtocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 服务器目录与 UDP 会话独立。刷新失败保留最后一份有效快照。 */
final class ServerDirectory {
    private volatile List<ServerInfo> servers = Collections.emptyList();
    private volatile boolean fetching;
    private volatile boolean failed;
    private long lastFetch;

    List<ServerInfo> entries() { return servers; }
    boolean isFetching() { return fetching; }
    boolean hasFailed() { return failed; }

    synchronized boolean refresh() {
        long now = System.currentTimeMillis();
        if (fetching || now - lastFetch < 30000) return false;
        fetching = true;
        failed = false;
        lastFetch = now;
        String platform = NRLConfig.PLATFORM_HOST.get();
        new NRLHttpClient(platform, 443, true).getPlatformServerList(platform)
                .thenApply(ServerDirectory::parse)
                .whenComplete((list, error) -> {
                    synchronized (this) {
                        if (error == null) {
                            servers = list;
                        } else {
                            failed = true;
                            lastFetch = System.currentTimeMillis() - 25000;
                        }
                        fetching = false;
                    }
                });
        return true;
    }

    static List<ServerInfo> parse(JsonObject response) {
        if (response == null || response.get("code").getAsInt() != NRLProtocol.API_CODE_SUCCESS) {
            throw new IllegalArgumentException("Invalid platform response");
        }
        List<ServerInfo> result = new ArrayList<>();
        for (JsonElement element : response.getAsJsonObject("data").getAsJsonArray("items")) {
            if (!element.isJsonObject()) continue;
            JsonObject entry = element.getAsJsonObject();
            String host = string(entry, "host", "").trim();
            String port = string(entry, "port", "60050").trim();
            if (host.isEmpty() || !ConnectionProfile.inRange(port, 1, 65535)) continue;
            String name = string(entry, "name", "").trim();
            result.add(new ServerInfo(name.isEmpty() ? host : name, host, port,
                    count(entry, "online"), count(entry, "total")));
        }
        return Collections.unmodifiableList(result);
    }

    private static int count(JsonObject object, String key) {
        try {
            return Math.max(0, Integer.parseInt(string(object, key, "0")));
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }
}
