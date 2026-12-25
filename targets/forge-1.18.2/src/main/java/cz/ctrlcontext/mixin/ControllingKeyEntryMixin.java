package cz.ctrlcontext.mixin;

import cz.ctrlcontext.CtrlContext;
import cz.ctrlcontext.client.ContextInfo;
import cz.ctrlcontext.client.CtxConfig;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Controlling (old versions) colours a key button red/gold when KeyMapping.same() says another bind
 * is on the same key, computed while rendering the row. Same-key binds whose contexts can never be
 * active together are not a conflict, so that check answers false for them.
 */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList$KeyEntry", remap = false)
public abstract class ControllingKeyEntryMixin {

    private static boolean ctrlcontext$failed;

    // m_6311_ = Entry.render, m_90850_ = KeyMapping.same (SRG names of the shipped game).
    @Redirect(method = {"m_6311_", "render"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;m_90850_(Lnet/minecraft/client/KeyMapping;)Z", remap = false),
            remap = false, require = 0)
    private boolean ctrlcontext$same(KeyMapping self, KeyMapping other) {

        boolean same = self.same(other);
        if(!same || ctrlcontext$failed || !CtxConfig.hideHarmless()) {
            return same;
        }
        try {
            return ContextInfo.relation(self, other) != ContextInfo.Relation.HARMLESS;
        } catch(Throwable t) {
            ctrlcontext$failed = true;
            CtrlContext.LOG.warn("Controlling Context: conflict hook disabled after an error", t);
            return same;
        }
    }

}
