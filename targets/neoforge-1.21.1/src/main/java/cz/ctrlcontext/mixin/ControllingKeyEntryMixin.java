package cz.ctrlcontext.mixin;

import cz.ctrlcontext.CtrlContext;
import cz.ctrlcontext.client.CtxConfig;
import cz.ctrlcontext.client.EntryAccess;
import cz.ctrlcontext.client.TooltipBuilder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Replaces the tooltip Controlling puts on a key button with one that also states the conflict
 * context. Targets the row class by name and is a no-op if the class or method is missing.
 */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList$KeyEntry", remap = false)
public abstract class ControllingKeyEntryMixin {

    private static boolean ctrlcontext$failed;

    // Controlling overrides a vanilla method, so in the shipped jar it carries the SRG name
    // (m_264257_); in a dev environment it is refreshEntry. Whichever exists gets the hook.
    @Inject(method = {"refreshEntry()V", "m_264257_()V"}, at = @At("RETURN"), remap = false, require = 0)
    private void ctrlcontext$tooltip(CallbackInfo ci) {

        if(ctrlcontext$failed) {
            return;
        }
        try {
            Object self = this;
            Optional<KeyMapping> key = EntryAccess.keyOf(self);
            Optional<Button> button = EntryAccess.changeButtonOf(self);
            if(key.isPresent() && button.isPresent()) {
                TooltipBuilder.Analysis analysis = TooltipBuilder.analyze(key.get());
                button.get().setTooltip(Tooltip.create(TooltipBuilder.build(key.get(), analysis)));
                if(CtxConfig.hideHarmless() && analysis.clashes().isEmpty()) {
                    // Controlling flagged the row from key equality alone; nothing can really fire together.
                    EntryAccess.clearCollision(self);
                    if(button.get().getMessage().getString().startsWith("[ ")) {
                        button.get().setMessage(key.get().getTranslatedKeyMessage());
                    }
                }
            }
        } catch(Throwable t) {
            ctrlcontext$failed = true;
            CtrlContext.LOG.warn("Controlling Context: tooltip hook disabled after an error", t);
        }
    }

}
