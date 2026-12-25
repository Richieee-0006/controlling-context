package cz.ctrlcontext.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import cz.ctrlcontext.CtrlContext;
import cz.ctrlcontext.client.EntryAccess;
import cz.ctrlcontext.client.TooltipBuilder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Replaces Controlling's category-only tooltip (renderDecorations) with the context tooltip. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList", remap = false)
public abstract class ControllingListMixin {

    private static boolean ctrlcontext$failed;

    // m_7415_ = AbstractSelectionList.renderDecorations (SRG name of the shipped game).
    @Inject(method = {"m_7415_", "renderDecorations"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void ctrlcontext$tooltip(PoseStack stack, int mouseX, int mouseY, CallbackInfo ci) {

        if(ctrlcontext$failed) {
            return;
        }
        try {
            Object self = this;
            Object entry = self.getClass().getMethod("getEntryAtPos", double.class).invoke(self, (double) mouseY);
            Screen screen = Minecraft.getInstance().screen;
            if(entry == null || screen == null) {
                return;
            }
            Optional<KeyMapping> key = EntryAccess.keyOf(entry);
            if(key.isPresent()) {
                screen.renderComponentTooltip(stack, TooltipBuilder.lines(key.get(), TooltipBuilder.analyze(key.get())), mouseX, mouseY);
                ci.cancel();
            }
        } catch(Throwable t) {
            ctrlcontext$failed = true;
            CtrlContext.LOG.warn("Controlling Context: tooltip hook disabled after an error", t);
        }
    }

}
