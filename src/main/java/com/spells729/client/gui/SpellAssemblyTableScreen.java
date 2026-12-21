package com.spells729.client.gui;

import com.spells729.Spells729Mod;
import com.spells729.block.entity.SpellAssemblyTableBlockEntity;
import com.spells729.menu.SpellAssemblyTableMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * 法术装配台 GUI（「中央核心 + 放射插槽」）。
 *
 * <p>初始态只有中央一个槽位和左上角标题；放入法术核心「火球」后，上/右/下/左出现四个槽位
 * （施法位置 / 发射方向 / 数量 / 排布方式）；放入「箭」后，除四个槽位外，
 * 右上斜向（NE）第五槽「初速」也会展开；放入「爆炸」后只展开上（施法位置）与左（强度）两槽；
 * 放入「药水」后展开环形排列的三个槽位：上（实体）、右下（强度）、左下（药水瓶）。
 * 放入「暴风雪」「障碍」后展开上（施法位置）与左（强度）两槽（与爆炸共用布局背景）；
 * 放入「治疗」「漂浮」后展开上（实体）与右下（强度）两槽；
 * 放入「飞行」后只展开右下（强度）一槽；
 * 放入「闪电」后只展开上（施法位置）一槽。
 * 标签用游戏默认字体实时绘制，标题与标签不烘焙进背景贴图。
 *
 * <p>背景来自美术稿脚本生成的 256×256 底板（左上 176×208 有效）：empty / fireball / arrow / explosion / potion /
 * lightning / entity_strength / strength，中英文共用；标签文本走本地化文件。
 */
public class SpellAssemblyTableScreen extends AbstractContainerScreen<SpellAssemblyTableMenu> {
    private static final ResourceLocation TEXTURE_EMPTY = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_empty.png");
    private static final ResourceLocation TEXTURE_FIREBALL = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_fireball.png");
    private static final ResourceLocation TEXTURE_ARROW = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_arrow.png");
    private static final ResourceLocation TEXTURE_EXPLOSION = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_explosion.png");
    private static final ResourceLocation TEXTURE_POTION = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_potion.png");
    private static final ResourceLocation TEXTURE_LIGHTNING = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_lightning.png");
    private static final ResourceLocation TEXTURE_ENTITY_STRENGTH = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_entity_strength.png");
    private static final ResourceLocation TEXTURE_STRENGTH = ResourceLocation.fromNamespaceAndPath(
            Spells729Mod.MOD_ID, "textures/gui/spell_assembly_table_strength.png");

    private static final int PANEL_W = 176;
    private static final int PANEL_H = 208;
    private static final int TEXTURE_SIZE = 256;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    // 深紫面板上的浅薰衣草标签 + 深紫投影（与美术设定 §4.3 一致）
    private static final int COLOR_LABEL = 0xFFE4D3F0;
    private static final int COLOR_LABEL_SHADOW = 0xFF190326;

    public SpellAssemblyTableScreen(SpellAssemblyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        SpellAssemblyTableBlockEntity table = this.menu.getTable();
        boolean fireball = table != null && table.isFireballActive();
        boolean arrow = table != null && table.isArrowActive();
        boolean explosion = table != null && table.isExplosionActive();
        boolean potion = table != null && table.isPotionActive();
        boolean blizzard = table != null && table.isBlizzardActive();
        boolean barrier = table != null && table.isBarrierActive();
        boolean heal = table != null && table.isHealActive();
        boolean lightning = table != null && table.isLightningActive();
        boolean flight = table != null && table.isFlightActive();
        boolean levitation = table != null && table.isLevitationActive();
        boolean positionStrength = explosion || blizzard || barrier;
        boolean entityStrength = heal || levitation;
        ResourceLocation texture;
        if (potion) {
            texture = TEXTURE_POTION;
        } else if (lightning) {
            texture = TEXTURE_LIGHTNING;
        } else if (flight) {
            texture = TEXTURE_STRENGTH;
        } else if (entityStrength) {
            texture = TEXTURE_ENTITY_STRENGTH;
        } else if (fireball) {
            texture = TEXTURE_FIREBALL;
        } else if (arrow) {
            texture = TEXTURE_ARROW;
        } else if (positionStrength) {
            // 爆炸 / 暴风雪 / 障碍均为 N 施法位置 + W 强度，共用同一布局背景。
            texture = TEXTURE_EXPLOSION;
        } else {
            texture = TEXTURE_EMPTY;
        }
        // Both textures are 256x256 sheets; be explicit about the real texture size (176x208 is drawn).
        graphics.blit(texture, this.leftPos, this.topPos, 0, 0.0F, 0.0F,
                PANEL_W, PANEL_H, TEXTURE_SIZE, TEXTURE_SIZE);
        if (potion || lightning || flight || entityStrength || fireball || arrow || positionStrength) {
            this.renderSocketLabels(graphics);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // 容器标题：左上角 (8,6)，默认字体白色带投影；不另画 "Inventory"。
        graphics.drawString(this.font, this.title, 8, 6, COLOR_TITLE, true);
    }

    /**
     * 周边槽的可见标签。坐标来自美术设定 §4.3：
     * N「施法位置」单行 (104,16)；S「数量」单行 (104,96)；
     * E「发射」/「方向」两行 (143,49)/(143,63)；
     * W「排布」/「方式」两行，右对齐到 x=32，y=49/63；
     * NE「初速」单行 (134,30)，仅箭展开；
     * 爆炸核心只画 N「施法位置」(104,16) 与 W「强度」（右对齐到 x=32，y=57）；
     * 药水核心画 N「实体」(104,16)、SE「强度」(132,84)、SW「药水瓶」（右对齐到 x=44，y=84）。
     */
    private void renderSocketLabels(GuiGraphics graphics) {
        Font font = this.font;
        SpellAssemblyTableBlockEntity table = this.menu.getTable();
        if (table == null) {
            return;
        }
        if (table.isPotionActive()) {
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.entity"), 104, 16);
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.strength"), 132, 84);
            String bottle = tr("gui.spells729.assembly.slot.potion_bottle");
            this.drawLabel(graphics, font, bottle, 44 - font.width(bottle), 84);
            return;
        }
        if (table.isFlightActive()) {
            // 飞行已移除实体槽，仅保留右下 SE 强度槽。
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.strength"), 132, 84);
            return;
        }
        if (table.isHealActive() || table.isLevitationActive()) {
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.entity"), 104, 16);
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.strength"), 132, 84);
            return;
        }
        this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.position"), 104, 16);
        if (table.isLightningActive()) {
            return;
        }
        if (table.isExplosionActive() || table.isBlizzardActive() || table.isBarrierActive()) {
            String strength = tr("gui.spells729.assembly.slot.strength");
            this.drawLabel(graphics, font, strength, 32 - font.width(strength), 57);
            return;
        }
        boolean arrow = table.isArrowActive();
        this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.count"), 104, 96);
        this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.direction.line1"), 143, 49);
        this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.direction.line2"), 143, 63);

        String patternLine1 = tr("gui.spells729.assembly.slot.pattern.line1");
        String patternLine2 = tr("gui.spells729.assembly.slot.pattern.line2");
        this.drawLabel(graphics, font, patternLine1, 32 - font.width(patternLine1), 49);
        this.drawLabel(graphics, font, patternLine2, 32 - font.width(patternLine2), 63);

        if (arrow) {
            this.drawLabel(graphics, font, tr("gui.spells729.assembly.slot.speed"), 134, 30);
        }
    }

    private void drawLabel(GuiGraphics graphics, Font font, String text, int x, int y) {
        if (text.isEmpty()) {
            return;
        }
        graphics.drawString(font, text, x + 1, y + 1, COLOR_LABEL_SHADOW, false);
        graphics.drawString(font, text, x, y, COLOR_LABEL, false);
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }
}
