package com.nrl.nrlmod;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NRL Radio Communicator 常量与日志。
 * <p>
 * 这是一个纯客户端模组 (Fabric), 入口见 {@code fabric.mod.json} 中的 client entrypoint
 * ({@link com.nrl.nrlmod.client.NRLClient})。
 */
public final class NRLMod {

    public static final String MOD_ID = "nrlmod";
    public static final Logger LOGGER = LoggerFactory.getLogger("NRLMod");

    private NRLMod() {}
}
