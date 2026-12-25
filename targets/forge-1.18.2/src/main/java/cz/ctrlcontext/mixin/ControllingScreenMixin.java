package cz.ctrlcontext.mixin;

import cz.ctrlcontext.CtrlContext;
import cz.ctrlcontext.client.CtxConfig;
import cz.ctrlcontext.client.GroupingHelper;
import cz.ctrlcontext.client.ScreenAccess;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Groups the filtered list by conflict context when Controlling's search type is "key". */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsScreen", remap = false)
public abstract class ControllingScreenMixin {

    private static boolean ctrlcontext$failed;

    @Inject(method = "filterKeys()V", at = @At("RETURN"), remap = false, require = 0)
    private void ctrlcontext$group(CallbackInfo ci) {

        if(ctrlcontext$failed || !CtxConfig.groupOnKeyFilter()) {
            return;
        }
        try {
            Object screen = this;
            KeyBindsList list = ScreenAccess.listOf(screen);
            if(list != null && ScreenAccess.isKeySearch(screen)) {
                GroupingHelper.regroup(list);
            }
        } catch(Throwable t) {
            ctrlcontext$failed = true;
            CtrlContext.LOG.warn("Controlling Context: screen hook disabled after an error", t);
        }
    }

}
