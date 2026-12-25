package cz.ctrlcontext;

import com.mojang.logging.LogUtils;
import cz.ctrlcontext.client.CtxConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Client-side addon for the Controlling mod. All the real work happens in mixins
 * that target Controlling classes with {@code @Pseudo}, so the addon is inert when
 * Controlling is absent or has a different internal layout.
 */
@Mod(value = CtrlContext.MOD_ID, dist = Dist.CLIENT)
public class CtrlContext {

    public static final String MOD_ID = "ctrlcontext";
    public static final Logger LOG = LogUtils.getLogger();

    public CtrlContext(IEventBus bus, ModContainer container) {

        container.registerConfig(ModConfig.Type.CLIENT, CtxConfig.SPEC);
    }

}
