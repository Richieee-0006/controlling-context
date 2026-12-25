package cz.ctrlcontext.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Non-interactive heading row that starts a group of keybinds sharing one conflict context. */
public class ContextHeaderEntry extends KeyBindsList.Entry {

    private final Component title;

    public ContextHeaderEntry(Component title) {

        this.title = title;
    }

    @Override
    public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick) {

        Minecraft mc = Minecraft.getInstance();
        int centerX = mc.screen != null ? mc.screen.width / 2 : left + width / 2;
        int textWidth = mc.font.width(title);
        int y = top + height - 9 - 1;
        graphics.drawString(mc.font, title, centerX - textWidth / 2, y, ChatFormatting.GOLD.getColor() | 0xFF000000);
        int lineY = y + 4;
        int gap = 6;
        int half = Math.min(width / 2, 140);
        graphics.fill(centerX - textWidth / 2 - gap - half + 40, lineY, centerX - textWidth / 2 - gap, lineY + 1, 0x66FFAA00);
        graphics.fill(centerX + textWidth / 2 + gap, lineY, centerX + textWidth / 2 + gap + half - 40, lineY + 1, 0x66FFAA00);
    }

    @Override
    public List<? extends GuiEventListener> children() {

        return List.of();
    }

    @Override
    public List<? extends NarratableEntry> narratables() {

        return List.of();
    }

    @Override
    protected void refreshEntry() {

    }

}
