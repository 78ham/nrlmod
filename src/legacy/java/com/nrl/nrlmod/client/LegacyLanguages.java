package com.nrl.nrlmod.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.nrl.nrlmod.NRLMod;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 旧版单独安装 Loader 时不会挂载模组资源包。只补缺失的翻译，保留玩家资源包。 */
public final class LegacyLanguages {
    private LegacyLanguages() {}

    public static void append(Map<String, String> translations, String language) {
        String name = "zh_cn".equals(language) ? "zh_cn" : "en_us";
        String path = "/assets/nrlmod/lang/" + name + ".json";
        try (InputStream input = LegacyLanguages.class.getResourceAsStream(path)) {
            if (input == null) return;
            JsonObject json = new Gson().fromJson(new InputStreamReader(input, StandardCharsets.UTF_8), JsonElement.class)
                    .getAsJsonObject();
            json.entrySet().forEach(e -> translations.putIfAbsent(e.getKey(), e.getValue().getAsString()));
        } catch (IOException | RuntimeException e) {
            NRLMod.LOGGER.log(java.util.logging.Level.WARNING, "[NRL] 无法读取语言文件 " + path, e);
        }
    }
}
