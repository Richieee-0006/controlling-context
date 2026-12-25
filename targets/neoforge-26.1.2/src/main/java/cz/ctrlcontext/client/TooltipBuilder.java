package cz.ctrlcontext.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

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

    public static MutableComponent build(KeyMapping key, Analysis analysis) {

        MutableComponent out = Component.empty().append(key.getCategory().label());
        if(CtxConfig.showContextInTooltip()) {
            out.append(CommonComponents.NEW_LINE)
                    .append(Component.translatable("ctrlcontext.tooltip.context", ContextInfo.label(ContextInfo.contextOf(key)))
                            .withStyle(ChatFormatting.AQUA));
        }

        section(out, "ctrlcontext.tooltip.clash", ChatFormatting.RED, analysis.clashes());
        if(CtxConfig.showHarmless()) {
            section(out, "ctrlcontext.tooltip.harmless", ChatFormatting.GRAY, analysis.harmless());
        }
        return out;
    }

    private static void section(MutableComponent out, String titleKey, ChatFormatting color, List<KeyMapping> binds) {

        if(binds.isEmpty()) {
            return;
        }
        out.append(CommonComponents.NEW_LINE).append(Component.translatable(titleKey).withStyle(color));
        int max = CtxConfig.maxLines();
        for(int i = 0; i < binds.size() && i < max; i++) {
            KeyMapping other = binds.get(i);
            out.append(CommonComponents.NEW_LINE)
                    .append(Component.literal(" - ").withStyle(color))
                    .append(Component.translatable(other.getName()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" [" + ContextInfo.id(ContextInfo.contextOf(other)) + "]").withStyle(color));
        }
        if(binds.size() > max) {
            out.append(CommonComponents.NEW_LINE)
                    .append(Component.translatable("ctrlcontext.tooltip.more", binds.size() - max).withStyle(color));
        }
    }

}
