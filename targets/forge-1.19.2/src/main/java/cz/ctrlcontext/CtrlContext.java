package cz.ctrlcontext;

import com.mojang.logging.LogUtils;
import cz.ctrlcontext.client.CtxConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Client-side addon for the Controlling mod. All the real work happens in mixins
 * that target Controlling classes with {@code @Pseudo}, so the addon is inert when
 * Controlling is absent or has a different internal layout.
 */
@Mod(CtrlContext.MOD_ID)
public class CtrlContext {

    public static final String MOD_ID = "ctrlcontext";
    public static final Logger LOG = LogUtils.getLogger();

    public CtrlContext() {

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CtxConfig.SPEC);
    }

}
