package com.nrl.nrlmod.network;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * NRLLink HTTP API 客户端。
 * <p>
 * 使用 JDK 内置 HTTP 接口调用 NRLLink Server 的 REST API,
 * 支持用户登录、群组管理、设备查询等操作。
 */
public class NRLHttpClient {

    private final Gson gson = new Gson();
    private final String baseUrl;
    private volatile String token;

    public NRLHttpClient(String host, int webPort, boolean useHttps) {
        String scheme = useHttps ? "https" : "http";
        this.baseUrl = scheme + "://" + host + ":" + webPort;
    }

    /** Gson 2.2.2 不会自动为 JsonObject 选择树解析器，必须从 JsonElement 读取。 */
    private JsonObject parseJson(String json) {
        return gson.fromJson(json, JsonElement.class).getAsJsonObject();
    }

    private JsonObject readJson(String response) {
        try {
            return parseJson(response);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    private JsonObject readData(String response) {
        try {
            JsonObject json = parseJson(response);
            if (json.get("code").getAsInt() == NRLProtocol.API_CODE_SUCCESS) return json.getAsJsonObject("data");
        } catch (RuntimeException invalid) {
            return null;
        }
        return null;
    }

    // ========== 认证 ==========

    /**
     * 用户登录, 获取 JWT Token。
     * POST /user/login
     */
    public CompletableFuture<LoginResult> login(String username, String password) {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", password);

        return request(baseUrl + "/user/login", body.toString(), null)
                .thenApply(this::parseLoginResponse);
    }

    private LoginResult parseLoginResponse(String response) {
        try {
            JsonObject json = parseJson(response);
            int code = json.get("code").getAsInt();
            if (code == NRLProtocol.API_CODE_SUCCESS) {
                this.token = json.getAsJsonObject("data").get("token").getAsString();
                return new LoginResult(true, token, json.get("message").getAsString());
            } else {
                String msg = json.has("message") ? json.get("message").getAsString() : "登录失败";
                return new LoginResult(false, null, msg);
            }
        } catch (Exception e) {
            return new LoginResult(false, null, "解析响应失败: " + e.getMessage());
        }
    }

    // ========== 用户信息 ==========

    /**
     * 获取当前用户信息。
     * GET /user/info
     */
    public CompletableFuture<JsonObject> getUserInfo() {
        return sendGetWithAuth("/user/info")
                .thenApply(this::readJson);
    }

    /**
     * 退出登录。
     * POST /user/logout
     */
    public CompletableFuture<Boolean> logout() {
        JsonObject body = new JsonObject();
        body.addProperty("ssid", 103); // Windows客户端

        return sendPostWithAuth("/user/logout", body.toString())
                .thenApply(resp -> {
                    this.token = null;
                    return true;
                });
    }

    // ========== 群组管理 ==========

    /**
     * 获取群组列表 (精简版)。
     * POST /group/list/mini
     */
    public CompletableFuture<JsonObject> getGroupListMini() {
        return sendPostWithAuth("/group/list/mini", "")
                .thenApply(this::readData);
    }

    /**
     * 获取群组列表 (完整版)。
     * POST /group/list
     */
    public CompletableFuture<JsonObject> getGroupList() {
        return sendPostWithAuth("/group/list", "{}")
                .thenApply(this::readData);
    }

    /**
     * 获取群组详情。
     * POST /group/get
     */
    public CompletableFuture<JsonObject> getGroupDetail(int groupId) {
        JsonObject body = new JsonObject();
        body.addProperty("group_id", String.valueOf(groupId));

        return sendPostWithAuth("/group/get", body.toString())
                .thenApply(this::readData);
    }

    // ========== 设备管理 ==========

    /**
     * 获取在线设备列表。
     * POST /device/list
     */
    public CompletableFuture<JsonObject> getOnlineDevices() {
        return sendPostWithAuth("/device/list", "{}")
                .thenApply(this::readData);
    }

    /**
     * 获取本人设备列表。
     * GET /device/mydevlist
     */
    public CompletableFuture<JsonObject> getMyDevices() {
        return sendGetWithAuth("/device/mydevlist")
                .thenApply(this::readJson);
    }

    /**
     * 获取设备QTH位置。
     * GET /device/qths
     */
    public CompletableFuture<JsonObject> getDeviceQTHs() {
        return sendGetWithAuth("/device/qths")
                .thenApply(this::readJson);
    }

    // ========== 平台信息 & 服务器列表 ==========

    /**
     * 自动拉取平台服务器列表 (公开接口, 无需登录)。
     * GET /platform/list
     *
     * 返回所有可用的 NRLLink 平台服务器, 含 host/port/在线人数等。
     * 用户可从中选择目标服务器, 而非手动输入地址。
     * <p>
     * 注意: 该接口通常位于中心平台服务器 (如 nrlptt.com)，而不是每个NRLLink实例。
     * 若需查询本地服务器信息, 请使用 getLocalServerInfo()。
     */
    public CompletableFuture<JsonObject> getPlatformServerList() {
        return getPlatformServerList(System.getProperty("nrl.platform.host", "nrlptt.com"));
    }

    /**
     * 从指定的平台主机获取服务器列表。返回完整 API 响应，调用方可以统一检查
     * {@code code} 和 {@code data}，不会再把 data 当作完整响应而解析失败。
     */
    public CompletableFuture<JsonObject> getPlatformServerList(String platformHost) {
        String normalizedHost = platformHost == null ? "" : platformHost.trim();
        if (normalizedHost.isEmpty()) normalizedHost = "nrlptt.com";
        String fixedUrl = normalizedHost.startsWith("http://") || normalizedHost.startsWith("https://")
                ? normalizedHost.replaceAll("/+$", "") + "/platform/list"
                : "https://" + normalizedHost + "/platform/list";

        return request(fixedUrl, null, null)
                .thenApply(resp -> {
                    try {
                        JsonObject json = parseJson(resp);
                        if (json.get("code").getAsInt() == NRLProtocol.API_CODE_SUCCESS) {
                            return json;
                        }
                    } catch (Exception e) {
                        // ignore
                    }
                    return null;
                });
    }

    /**
     * 查询本地 NRLLink 服务器的平台信息 (公开接口)。
     * GET /platform/info
     *
     * @return 本地服务器的平台信息 JSON
     */
    public CompletableFuture<JsonObject> getLocalServerInfo() {
        return sendGetWithAuth("/platform/info")
                .thenApply(this::readJson);
    }

    /**
     * 获取平台统计信息。
     * GET /platform/totalstats
     */
    public CompletableFuture<JsonObject> getPlatformStats() {
        return sendGetWithAuth("/platform/totalstats")
                .thenApply(this::readJson);
    }

    /**
     * 获取平台信息。
     * GET /platform/info
     */
    public CompletableFuture<JsonObject> getPlatformInfo() {
        return sendGetWithAuth("/platform/info")
                .thenApply(this::readJson);
    }

    // ========== 服务器管理 ==========

    /**
     * 获取服务器列表 (已配置的互联服务器)。
     * POST /server/list
     */
    public CompletableFuture<JsonObject> getServerList() {
        return sendPostWithAuth("/server/list", "{}")
                .thenApply(this::readJson);
    }

    // ========== 房间/群组管理 (CRUD) ==========

    /**
     * 创建群组 (需 admin 权限)。
     * POST /group/create
     *
     * @param name              群组名称
     * @param type              群组类型 (0=公共 1=中继互联 2=设备互联 4=数模互联
     *                          5=俱乐部 6=车友会 7=会议组 8=私人房间 100=其他)
     * @param password          群组密码 (空字符串=无密码)
     * @param allowCallsignSsid 允许加入的呼号-SSID列表 (null=不限制)
     * @param note              备注
     */
    public CompletableFuture<JsonObject> createGroup(String name, int type, String password,
                                                     String[] allowCallsignSsid, String note) {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        body.addProperty("type", type);
        body.addProperty("password", password == null ? "" : password);
        if (note != null) body.addProperty("note", note);
        if (allowCallsignSsid != null && allowCallsignSsid.length > 0) {
            JsonArray arr = new JsonArray();
            for (String s : allowCallsignSsid) arr.add(new JsonPrimitive(s));
            body.add("allow_callsign_ssid", arr);
        }

        return sendPostWithAuth("/group/create", body.toString())
                .thenApply(this::readJson);
    }

    /**
     * 更新群组 (需 admin 权限)。
     * POST /group/update
     */
    public CompletableFuture<JsonObject> updateGroup(int groupId, String name, int type,
                                                      String password, String note) {
        JsonObject body = new JsonObject();
        body.addProperty("id", groupId);
        if (name != null) body.addProperty("name", name);
        body.addProperty("type", type);
        if (password != null) body.addProperty("password", password);
        if (note != null) body.addProperty("note", note);

        return sendPostWithAuth("/group/update", body.toString())
                .thenApply(this::readJson);
    }

    /**
     * 删除群组 (需 admin 权限)。
     * POST /group/delete
     */
    public CompletableFuture<JsonObject> deleteGroup(int groupId) {
        JsonObject body = new JsonObject();
        body.addProperty("id", groupId);

        return sendPostWithAuth("/group/delete", body.toString())
                .thenApply(this::readJson);
    }

    // ========== 用户资料 ==========

    /**
     * 更新个人资料 (含密码修改)。
     * POST /user/profile/update
     *
     * @param userId   用户 ID
     * @param dmrid    DMR ID
     * @param mdcid    MDC ID
     * @param avatar   头像 URL
     * @param password 新密码 (空字符串=不修改)
     */
    public CompletableFuture<JsonObject> updateProfile(int userId, String dmrid,
                                                        String mdcid, String avatar,
                                                        String password) {
        JsonObject body = new JsonObject();
        body.addProperty("id", userId);
        if (dmrid != null) body.addProperty("dmrid", dmrid);
        if (mdcid != null) body.addProperty("mdcid", mdcid);
        if (avatar != null) body.addProperty("avatar", avatar);
        if (password != null) body.addProperty("password", password);

        return sendPostWithAuth("/user/profile/update", body.toString())
                .thenApply(this::readJson);
    }

    /**
     * 修改密码。
     * POST /user/password
     */
    public CompletableFuture<JsonObject> changePassword(int userId, String oldPassword,
                                                        String newPassword) {
        JsonObject body = new JsonObject();
        body.addProperty("id", userId);
        body.addProperty("old_password", oldPassword);
        body.addProperty("password", newPassword);

        return sendPostWithAuth("/user/password", body.toString())
                .thenApply(this::readJson);
    }

    /**
     * MDC ID 查呼号。
     * GET /user/mdcid?mdcid=1A2B
     */
    public CompletableFuture<JsonObject> lookupByMdcid(String mdcid) {
        return sendGetWithAuth("/user/mdcid?mdcid=" + mdcid)
                .thenApply(this::readJson);
    }

    /**
     * DMR ID 查呼号。
     * GET /user/dmrid?dmrid=123456
     */
    public CompletableFuture<JsonObject> lookupByDmrid(String dmrid) {
        return sendGetWithAuth("/user/dmrid?dmrid=" + dmrid)
                .thenApply(this::readJson);
    }

    // ========== 内部 HTTP 工具方法 ==========

    private CompletableFuture<String> sendGetWithAuth(String path) {
        return request(baseUrl + path, null, token);
    }

    private CompletableFuture<String> sendPostWithAuth(String path, String body) {
        return request(baseUrl + path, body, token);
    }

    /** 使用 Java 8 起可用的 HTTP 接口，在工作线程中完成请求和 UTF-8 读取。 */
    private static CompletableFuture<String> request(String url, String body, String auth) {
        return CompletableFuture.supplyAsync(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                if (auth != null) connection.setRequestProperty("x-token", auth);
                if (body != null) {
                    connection.setRequestMethod("POST");
                    connection.setRequestProperty("Content-Type", "application/json");
                    connection.setDoOutput(true);
                    try (OutputStream stream = connection.getOutputStream()) {
                        stream.write(body.getBytes(StandardCharsets.UTF_8));
                    }
                }
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
                try (InputStream stream = connection.getInputStream()) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int length;
                    while ((length = stream.read(chunk)) != -1) {
                        if (bytes.size() + length > 4 * 1024 * 1024) throw new IOException("Response too large");
                        bytes.write(chunk, 0, length);
                    }
                    return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
                }
            } catch (IOException ex) {
                throw new CompletionException(ex);
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    // ========== Getter ==========

    public String getToken() {
        return token;
    }

    public boolean isLoggedIn() {
        return token != null;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    // ========== 内部类 ==========

    public static class LoginResult {
        public final boolean success;
        public final String token;
        public final String message;

        public LoginResult(boolean success, String token, String message) {
            this.success = success;
            this.token = token;
            this.message = message;
        }
    }
}
