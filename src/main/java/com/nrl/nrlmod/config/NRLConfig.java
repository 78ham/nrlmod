package com.nrl.nrlmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.nrl.nrlmod.NRLMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * NRL Mod 配置 (Fabric 版)。
 * <p>
 * 保存于 {@code config/nrlmod.json} (JSON 格式)。
 * 对外保持与原 Forge Config 相同的 {@code .get()} / {@code .set()} 用法,
 * 其余代码无需改动。
 */
public class NRLConfig {

    /**
     * 单个配置项包装, 提供 {@code get()} / {@code set()}。
     * set 后自动保存到磁盘。
     */
    public static final class ConfigValue<T> {
        private final String key;
        private final T defaultValue;
        private volatile T value;

        private ConfigValue(String key, T defaultValue) {
            this.key = key;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
            VALUES.put(key, this);
        }

        public T get() {
            return value;
        }

        public void set(T newValue) {
            synchronized (NRLConfig.class) {
                if (Objects.equals(value, newValue)) return;
                this.value = newValue;
                save();
            }
        }

        /** 仅供 load() 内部使用: 从 JSON 原始值设置 (避免泛型通配符捕获问题) */
        void setFromRaw(Object raw) {
            this.value = coerce(this.defaultValue, raw);
        }
    }

    // 注意: VALUES 必须在所有 ConfigValue 字段之前初始化
    private static final Map<String, ConfigValue<?>> VALUES = new LinkedHashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path configPath;

    // ====== 服务器配置 ======
    /** NRLLink 服务器地址 (IP 或域名) */
    public static final ConfigValue<String> SERVER_HOST = new ConfigValue<>("server.host", "m.nrlptt.com");
    /** NRLLink UDP 端口 */
    public static final ConfigValue<Integer> SERVER_UDP_PORT = new ConfigValue<>("server.udp_port", 60050);
    /** NRLLink HTTP API 端口 */
    public static final ConfigValue<Integer> SERVER_WEB_PORT = new ConfigValue<>("server.web_port", 8080);
    /** 是否使用 HTTPS 连接 HTTP API */
    public static final ConfigValue<Boolean> SERVER_USE_HTTPS = new ConfigValue<>("server.use_https", false);
    /** NRLLink 平台服务器地址 (用于获取平台列表, 默认 nrlptt.com) */
    public static final ConfigValue<String> PLATFORM_HOST = new ConfigValue<>("platform.host", "nrlptt.com");

    // ====== 设备配置 ======
    /** 设备呼号 (如 BH4RPN) */
    public static final ConfigValue<String> DEVICE_CALLSIGN = new ConfigValue<>("device.callsign", "N0CALL");
    /** 设备 SSID */
    public static final ConfigValue<Integer> DEVICE_SSID = new ConfigValue<>("device.ssid", 1);
    /** 设备 DMR ID */
    public static final ConfigValue<String> DEVICE_DMRID = new ConfigValue<>("device.dmrid", "123456");
    /** 设备密码 */
    public static final ConfigValue<String> DEVICE_PASSWORD = new ConfigValue<>("device.password", "");
    /** SSID 自动后缀递增: 当呼号-SSID 冲突时自动递增 (如 BH4RPN-1 → BH4RPN-2) */
    public static final ConfigValue<Boolean> DEVICE_SSID_AUTO_SUFFIX = new ConfigValue<>("device.ssid_auto_suffix", true);

    // ====== 用户认证 ======
    /** 用户名 (呼号或手机号) */
    public static final ConfigValue<String> AUTH_USERNAME = new ConfigValue<>("auth.username", "");
    /** 登录密码 */
    public static final ConfigValue<String> AUTH_PASSWORD = new ConfigValue<>("auth.password", "");
    /** 连接服务器后自动使用保存的账号密码登录 */
    public static final ConfigValue<Boolean> AUTH_AUTO_LOGIN = new ConfigValue<>("auth.auto_login", true);
    /** 保存账号密码到配置文件 (下次自动填充) */
    public static final ConfigValue<Boolean> AUTH_SAVE_CREDENTIALS = new ConfigValue<>("auth.save_credentials", true);

    // ====== 音频配置 ======
    /** 进入游戏后自动连接服务器 */
    public static final ConfigValue<Boolean> AUDIO_AUTO_CONNECT = new ConfigValue<>("audio.auto_connect", false);
    /** 启动时静音 (收听) */
    public static final ConfigValue<Boolean> AUDIO_MUTED_ON_START = new ConfigValue<>("audio.muted_on_start", false);
    /** 麦克风设备名 (空 = 系统默认) */
    public static final ConfigValue<String> AUDIO_INPUT_DEVICE = new ConfigValue<>("audio.input_device", "");
    /** 扬声器设备名 (空 = 系统默认) */
    public static final ConfigValue<String> AUDIO_OUTPUT_DEVICE = new ConfigValue<>("audio.output_device", "");
    /** 麦克风增益 (1.0 = 正常, 2.0 = 放大两倍) */
    public static final ConfigValue<Double> AUDIO_INPUT_GAIN = new ConfigValue<>("audio.input_gain", 1.0);
    /** 输出音量 (1.0 = 正常, 2.0 = 放大两倍) */
    public static final ConfigValue<Double> AUDIO_OUTPUT_VOLUME = new ConfigValue<>("audio.output_volume", 1.0);

    // ====== 群组配置 ======
    /** 默认群组 ID (0 = 公共大厅) */
    public static final ConfigValue<Integer> DEFAULT_GROUP_ID = new ConfigValue<>("group.default_group_id", 0);

    // ====== HUD 配置 ======
    /** 是否显示 HUD 覆盖层 */
    public static final ConfigValue<Boolean> HUD_ENABLED = new ConfigValue<>("hud.enabled", true);
    /** 0 左上，1 右上，2 左下，3 右下。X/Y 均相对该角。 */
    public static final ConfigValue<Integer> HUD_CORNER = new ConfigValue<>("hud.corner", 0);
    /** HUD X 位置 */
    public static final ConfigValue<Integer> HUD_X = new ConfigValue<>("hud.x", 4);
    /** HUD Y 位置 */
    public static final ConfigValue<Integer> HUD_Y = new ConfigValue<>("hud.y", 4);

    private NRLConfig() {}

    /**
     * 从 config/nrlmod.json 加载配置。
     * 在客户端入口初始化时调用一次。
     */
    public static synchronized void load() {
        load(FabricLoader.getInstance().getConfigDir().resolve("nrlmod.json"));
    }

    static synchronized void load(Path path) {
        configPath = path;
        for (ConfigValue<?> setting : VALUES.values()) setting.setFromRaw(null);
        if (configPath == null) return;
        if (!Files.exists(configPath)) {
            NRLMod.LOGGER.info("[NRL] 未找到配置文件, 使用默认值: " + configPath);
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(configPath)) {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = GSON.fromJson(reader, Map.class);
            if (data != null) {
                for (Map.Entry<String, ConfigValue<?>> entry : VALUES.entrySet()) {
                    Object raw = data.get(entry.getKey());
                    if (raw != null) {
                        entry.getValue().setFromRaw(raw);
                    }
                }
            }
            NRLMod.LOGGER.info("[NRL] 配置已加载: " + configPath);
        } catch (Exception e) {
            NRLMod.LOGGER.warning("[NRL] 配置文件读取失败, 使用默认值: " + e.getMessage());
        }
    }

    /**
     * 保存全部配置到 config/nrlmod.json。
     */
    public static synchronized boolean save() {
        if (configPath == null) return false;
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            for (Map.Entry<String, ConfigValue<?>> entry : VALUES.entrySet()) {
                data.put(entry.getKey(), entry.getValue().value);
            }
            if (configPath.getParent() != null) {
                Files.createDirectories(configPath.getParent());
            }
            Path temp = Files.createTempFile(configPath.toAbsolutePath().getParent(), "nrlmod", ".tmp");
            try {
                Files.write(temp, GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
                try {
                    Files.move(temp, configPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
            return true;
        } catch (Exception e) {
            NRLMod.LOGGER.warning("[NRL] 配置保存失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 将 JSON 反序列化出的原始值转换为配置项的实际类型。
     */
    @SuppressWarnings("unchecked")
    private static <T> T coerce(T defaultValue, Object raw) {
        if (raw instanceof Number) {
            double n = ((Number) raw).doubleValue();
            if (!Double.isFinite(n)) return defaultValue;
            if (defaultValue instanceof Integer && n == (int) n) return (T) Integer.valueOf((int) n);
            if (defaultValue instanceof Double) return (T) Double.valueOf(Math.max(0.1, Math.min(5.0, n)));
        }
        return defaultValue.getClass().isInstance(raw) ? (T) raw : defaultValue;
    }

    /** 校验通过后一次性保存连接参数，避免输入框写出半套配置。 */
    public static synchronized boolean saveConnection(ConnectionProfile profile) {
        if (profile.error() != null) throw new IllegalArgumentException(profile.error());
        SERVER_HOST.value = profile.host;
        SERVER_UDP_PORT.value = Integer.parseInt(profile.port);
        DEVICE_CALLSIGN.value = profile.callSign;
        DEVICE_SSID.value = Integer.parseInt(profile.ssid);
        DEVICE_DMRID.value = profile.dmrId;
        DEVICE_PASSWORD.value = profile.password;
        return save();
    }
}
