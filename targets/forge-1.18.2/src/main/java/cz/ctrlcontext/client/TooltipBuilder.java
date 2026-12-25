package cz.ctrlcontext.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;

import java.util.ArrayList;
import java.util.List;

/** Builds the extra tooltip lines: own context, clashing binds with context, harmless same-key binds. */
public final class TooltipBuilder {

    private TooltipBuilder() {

    }

    /** Other binds on the same key, split by whether they can really fire together with it. */
    public record Analysis(List<KeyMapping> clashes, List<KeyMapping> harmless) {

    }

    public static Analysis analyze(KeyMapping key) {

        List<KeyMapping> clashes = new ArrayList<>();
        List<KeyMapping> harmless = new ArrayList<>();
        for(KeyMapping other : Minecraft.getInstance().options.keyMappings) {
            switch(ContextInfo.relation(key, other)) {
                case CLASH -> clashes.add(other);
                case HARMLESS -> harmless.add(other);
                default -> {
                }
            }
        }
        return new Analysis(clashes, harmless);
    }

    /** Tooltip lines: category, own context, then clashing and harmless same-key binds. */
    public static List<Component> lines(KeyMapping key, Analysis analysis) {

        List<Component> out = new ArrayList<>();
        out.add(new TranslatableComponent(key.getCategory()));
        if(CtxConfig.showContextInTooltip()) {
            out.add(new TranslatableComponent("ctrlcontext.tooltip.context", ContextInfo.label(ContextInfo.contextOf(key)))
                    .withStyle(ChatFormatting.AQUA));
        }
        section(out, "ctrlcontext.tooltip.clash", ChatFormatting.RED, analysis.clashes());
        if(CtxConfig.showHarmless()) {
            section(out, "ctrlcontext.tooltip.harmless", ChatFormatting.GRAY, analysis.harmless());
        }
        return out;
    }

    private static void section(List<Component> out, String titleKey, ChatFormatting color, List<KeyMapping> binds) {

        if(binds.isEmpty()) {
            return;
        }
        out.add(new TranslatableComponent(titleKey).withStyle(color));
        int max = CtxConfig.maxLines();
        for(int i = 0; i < binds.size() && i < max; i++) {
            KeyMapping other = binds.get(i);
            out.add(new TextComponent(" - ").withStyle(color)
                    .append(new TranslatableComponent(other.getName()).withStyle(ChatFormatting.WHITE))
                    .append(new TextComponent(" [" + ContextInfo.id(ContextInfo.contextOf(other)) + "]").withStyle(color)));
        }
        if(binds.size() > max) {
            out.add(new TranslatableComponent("ctrlcontext.tooltip.more", binds.size() - max).withStyle(color));
        }
    }

}
