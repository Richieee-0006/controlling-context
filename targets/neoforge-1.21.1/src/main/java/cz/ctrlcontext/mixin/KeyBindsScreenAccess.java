package cz.ctrlcontext.mixin;

import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla accessor: the list lives in a private field of the vanilla screen Controlling extends. */
@Mixin(KeyBindsScreen.class)
public interface KeyBindsScreenAccess {

    @Accessor("keyBindsList")
    KeyBindsList ctrlcontext$getKeyBindsList();

}
