package com.spells729.client;

import com.spells729.block.SpellTableBlock;
import com.spells729.registry.ModItems;
import com.spells729.table.SpellTableEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * 调试棒 HUD：主手或副手拿着调试棒、准星对准 8 格内的法术台时，
 * 在屏幕左上角显示法术台当前受到的环境影响（法术属性数值与概率、品质影响、倾向与来源明细）。
 * 数据直接用客户端方块状态按 {@link SpellTableEnvironment#scan} 计算，不修改任何方块。
 */
public final class DebugStickOverlay {
    private static final double REACH = 8.0D;
    private static final int LINE_HEIGHT = 10;
    private static final int BACKGROUND = 0x90000000;

    private DebugStickOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        if (!holdsDebugStick(player)) {
            return;
        }
        HitResult hit = player.pick(REACH, partialTick, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        if (!(minecraft.level.getBlockState(pos).getBlock() instanceof SpellTableBlock)) {
            return;
        }

        SpellTableEnvironment.Result environment = SpellTableEnvironment.scan(minecraft.level, pos);
        List<Component> lines = buildLines(environment, pos.getY());
        Font font = minecraft.font;
        int width = 0;
        for (Component line : lines) {
            width = Math.max(width, font.width(line));
        }
        int x = 6;
        int y = 6;
        graphics.fill(x - 3, y - 3, x + width + 4, y + lines.size() * LINE_HEIGHT + 2, BACKGROUND);
        for (Component line : lines) {
            graphics.drawString(font, line, x, y, 0xFFFFFF, true);
            y += LINE_HEIGHT;
        }
    }

    private static boolean holdsDebugStick(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        return mainHand.is(ModItems.DEBUG_STICK.get()) || offHand.is(ModItems.DEBUG_STICK.get());
    }

    private static List<Component> buildLines(SpellTableEnvironment.Result environment, int tableY) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.spells729.debug_stick.title").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.spells729.debug_stick.properties").withStyle(ChatFormatting.GRAY));
        int total = environment.propertyTotal();
        if (total <= 0) {
            lines.add(Component.translatable("gui.spells729.debug_stick.no_property")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            for (SpellTableEnvironment.Property property : SpellTableEnvironment.Property.values()) {
                int value = environment.property(property);
                if (value <= 0) {
                    continue;
                }
                int percent = (int) Math.round(environment.probability(property) * 100.0D);
                lines.add(Component.translatable("gui.spells729.debug_stick.property_line",
                        property.displayName(), value, percent + "%").withStyle(ChatFormatting.WHITE));
            }
        }
        lines.add(Component.translatable("gui.spells729.debug_stick.quality",
                signed(environment.quality())).withStyle(ChatFormatting.WHITE));
        Component tendencyTarget = Component.translatable(environment.leansToCore()
                ? "gui.spells729.debug_stick.tendency_core"
                : "gui.spells729.debug_stick.tendency_part");
        lines.add(Component.translatable("gui.spells729.debug_stick.tendency",
                signed(environment.tendency()), tendencyTarget).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("gui.spells729.debug_stick.sources").withStyle(ChatFormatting.GRAY));
        for (SpellTableEnvironment.Influence influence : environment.influences()) {
            if (influence.block() == null) {
                Component altitude = Component.translatable("gui.spells729.debug_stick.altitude", tableY);
                lines.add(Component.translatable("gui.spells729.debug_stick.altitude_line",
                        altitude, effectText(influence)).withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("gui.spells729.debug_stick.source_line",
                        influence.block().getName(), influence.count(), effectText(influence))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    private static Component effectText(SpellTableEnvironment.Influence influence) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (SpellTableEnvironment.Property property : SpellTableEnvironment.Property.values()) {
            int value = influence.property(property);
            if (value == 0) {
                continue;
            }
            Component part = Component.translatable("gui.spells729.debug_stick.effect_property",
                    signed(value), property.displayName());
            appendSeparated(result, part, first);
            first = false;
        }
        if (influence.quality() != 0) {
            appendSeparated(result, Component.translatable("gui.spells729.debug_stick.effect_quality",
                    signed(influence.quality())), first);
            first = false;
        }
        if (influence.tendency() != 0) {
            appendSeparated(result, Component.translatable("gui.spells729.debug_stick.effect_tendency",
                    signed(influence.tendency())), first);
        }
        return result;
    }

    private static void appendSeparated(MutableComponent target, Component part, boolean first) {
        if (!first) {
            target.append(Component.literal("、"));
        }
        target.append(part);
    }

    private static String signed(int value) {
        return String.format(Locale.ROOT, "%+d", value);
    }
}
