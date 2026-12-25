package cz.ctrlcontext.mixin;

import cz.ctrlcontext.CtrlContext;
import cz.ctrlcontext.client.CtxConfig;
import cz.ctrlcontext.client.GroupingHelper;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After Controlling filters the list, regroup it by conflict context when the search has a
 * {@code key:} term. Targets the screen by name and is a no-op if it is missing or changed.
 */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsScreen", remap = false)
public abstract class ControllingScreenMixin {

    private static boolean ctrlcontext$failed;

    @Inject(method = "filterKeys(Ljava/lang/String;)V", at = @At("RETURN"), remap = false, require = 0)
    private void ctrlcontext$group(String filter, CallbackInfo ci) {

        if(ctrlcontext$failed) {
            return;
        }
        try {
            Object self = this;
            KeyBindsList list = ((KeyBindsScreenAccess) self).ctrlcontext$getKeyBindsList();
            if(CtxConfig.hideHarmless() && GroupingHelper.isConflictMode(self)) {
                GroupingHelper.dropHarmless(list);
            }
            if(CtxConfig.groupOnKeyFilter() && GroupingHelper.isKeyFilter(filter)) {
                GroupingHelper.regroup(list);
            }
        } catch(Throwable t) {
            ctrlcontext$failed = true;
            CtrlContext.LOG.warn("Controlling Context: screen hook disabled after an error", t);
        }
    }

}
