package com.spells729.client.gui;

import com.spells729.Spells729Mod;
import com.spells729.block.entity.SpellTableBlockEntity;
import com.spells729.block.entity.SpellTableBlockEntity.TableState;
import com.spells729.menu.SpellTableMenu;
import com.spells729.table.SpellTableOffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 法术台 GUI：以原版附魔台的 176×166 容器界面为基底修改。
 *
 * <p>背景贴图来自 {@code textures/gui/spell_table.png}：沿用原版附魔台的布局、凹凸槽位、
 * 三行符文条与玩家物品栏；中性灰面板被重新映射为 #4a0769 紫水晶色，明暗层次保留；
 * 原版青金石槽已抹去，只留下一个模板/成品槽。标题、候补文字与提示框都由 Minecraft
 * 自己的字体/提示框实时绘制，候补图标是真正的 ItemStack。
 *
 * <p>右侧三行对应原版附魔台的三个候选位置，由服务端按法术台周围环境生成并同步（真实候补）。
 * 三行分别消耗 1 / 2 / 3 级经验：经验等级不足的行会压暗，点击无效；创造模式不扣经验。
 */
public class SpellTableScreen extends AbstractContainerScreen<SpellTableMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Spells729Mod.MOD_ID, "textures/gui/spell_table.png");

    private static final int PANEL_W = 176;
    private static final int PANEL_H = 166;
    private static final int TEXTURE_SIZE = 256;

    // 原版附魔台三个可选行的位置（与 1.20.1 EnchantmentScreen 的命中范围一致）
    private static final int ROW_X = 60;
    private static final int ROW_W = 108;
    private static final int ROW_TOP_0 = 14;
    private static final int ROW_H = 19;
    private static final int ROW_STEP = 19;

    // 原版每行左侧的深色符文格正好可以放一个 16×16 图标
    private static final int ROW_ICON_X = 61;
    private static final int ROW_ICON_DY = 1;

    // 右侧米色行内的紧凑单行信息：名称（左） / 品质（右中） / 代价（最右）
    private static final int ROW_TEXT_X = 82;
    private static final int ROW_TEXT_DY = 5;
    private static final int ROW_RIGHT = 164;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_ROW_NAME = 0xFF2A132E;
    private static final int COLOR_ROW_QUALITY = 0xFF482149;
    private static final int COLOR_ROW_COST = 0xFF54163F;
    // 半透明：不可用/空置的候选行压暗；悬停可用行时轻微提亮
    private static final int OVERLAY_ROW_DIM = 0x8C160420;
    private static final int OVERLAY_ROW_HOVER = 0x22FFFFFF;

    public SpellTableScreen(SpellTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        SpellTableBlockEntity table = this.menu.getTable();
        int hovered = this.rowIndexAt(mouseX - this.leftPos, mouseY - this.topPos);
        if (table != null && table.getTableState() == TableState.READY) {
            List<SpellTableOffer> offers = table.getOffers();
            if (hovered >= 0 && hovered < offers.size()) {
                graphics.renderComponentTooltip(this.font, this.buildTooltip(offers.get(hovered)), mouseX, mouseY);
                return;
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // 贴图是 256×256 的原版同款图集；只画左上 176×166 的容器面板。
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, PANEL_W, PANEL_H);

        SpellTableBlockEntity table = this.menu.getTable();
        TableState state = table != null ? table.getTableState() : TableState.EMPTY;
        List<SpellTableOffer> offers = state == TableState.READY && table != null ? table.getOffers() : List.of();
        int hovered = this.rowIndexAt(mouseX - this.leftPos, mouseY - this.topPos);

        for (int i = 0; i < 3; i++) {
            int top = ROW_TOP_0 + i * ROW_STEP;
            int x1 = this.leftPos + ROW_X - 1; // include the vanilla row's left bevel
            int y1 = this.topPos + top;
            int x2 = this.leftPos + ROW_X + ROW_W;
            int y2 = y1 + ROW_H;
            if (i < offers.size()) {
                if (i == hovered) {
                    graphics.fill(x1, y1, x2, y2, OVERLAY_ROW_HOVER);
                }
                this.renderOfferRow(graphics, offers.get(i), i);
                if (!isAffordable(offers.get(i))) {
                    graphics.fill(x1, y1, x2, y2, OVERLAY_ROW_DIM);
                }
            } else {
                graphics.fill(x1, y1, x2, y2, OVERLAY_ROW_DIM);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // 容器标题沿用原版左上角 (8,6)；紫色底上改用白色带投影，背包不另画 "Inventory"。
        graphics.drawString(this.font, this.title, 8, 6, COLOR_TITLE, true);
    }

    /** 把一条候补画进原版附魔台的符文行：图标占左侧深色格，文字写在右侧米色条上。 */
    private void renderOfferRow(GuiGraphics graphics, SpellTableOffer offer, int index) {
        Font font = this.font;
        int ox = this.leftPos;
        int oy = this.topPos;
        int rowTop = ROW_TOP_0 + index * ROW_STEP;
        int textY = oy + rowTop + ROW_TEXT_DY;

        String cost = Component.translatable("gui.spells729.row.cost", offer.cost()).getString();
        int costX = ox + ROW_RIGHT - font.width(cost);
        graphics.drawString(font, cost, costX, textY, COLOR_ROW_COST, false);

        String quality = Component.translatable("gui.spells729.row.quality", offer.quality()).getString();
        int qualityX = costX - 6 - font.width(quality);
        graphics.drawString(font, quality, qualityX, textY, COLOR_ROW_QUALITY, false);

        int nameX = ox + ROW_TEXT_X;
        String name = fitText(font, offer.name().getString(), Math.max(0, qualityX - 4 - nameX));
        graphics.drawString(font, name, nameX, textY, COLOR_ROW_NAME, false);

        ItemStack icon = offer.result();
        if (!icon.isEmpty()) {
            graphics.renderItem(icon, ox + ROW_ICON_X, oy + rowTop + ROW_ICON_DY);
        }
    }

    /** 悬停详情使用原版自带的提示框（暗紫底、默认配色），不另画自制框。 */
    private List<Component> buildTooltip(SpellTableOffer offer) {
        List<Component> lines = new ArrayList<>();
        lines.add(offer.name().copy().withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("gui.spells729.tooltip.quality", offer.quality())
                .withStyle(ChatFormatting.GRAY));
        MutableComponent type;
        if (offer.hasSpellProperty()) {
            type = Component.empty().append(offer.spellProperty()).append(" · ").append(offer.category());
        } else {
            // 法术部件没有法术属性，只显示部件类别。
            type = Component.empty().append(offer.category());
        }
        type.withStyle(ChatFormatting.GRAY);
        lines.add(type);
        lines.add(Component.empty());
        if (!offer.parameterLines().isEmpty()) {
            lines.add(Component.translatable("gui.spells729.tooltip.params").withStyle(ChatFormatting.GRAY));
            for (Component param : offer.parameterLines()) {
                lines.add(param.copy().withStyle(ChatFormatting.WHITE));
            }
        }
        lines.add(Component.translatable("gui.spells729.tooltip.cost", offer.cost()).withStyle(ChatFormatting.GOLD));
        if (!isAffordable(offer)) {
            int currentLevel = this.minecraft != null && this.minecraft.player != null
                    ? this.minecraft.player.experienceLevel : 0;
            lines.add(Component.translatable("gui.spells729.tooltip.cost_insufficient", offer.cost(), currentLevel)
                    .withStyle(ChatFormatting.RED));
        }
        lines.add(Component.translatable("gui.spells729.tooltip.select").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("gui.spells729.tooltip.consume").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    /** 当前玩家是否能负担该行经验消耗；创造模式、或拿不到玩家数据（仅客户端显示用）时视为可用。 */
    private boolean isAffordable(SpellTableOffer offer) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return true;
        }
        if (this.minecraft.player.getAbilities().instabuild) {
            return true;
        }
        return this.minecraft.player.experienceLevel >= offer.cost();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            SpellTableBlockEntity table = this.menu.getTable();
            if (table != null && table.getTableState() == TableState.READY) {
                int index = this.rowIndexAt((int) Math.floor(mouseX - this.leftPos),
                        (int) Math.floor(mouseY - this.topPos));
                // 只有真实存在且经验足够的候补行可以点击；空行（index >= offers.size()）无效。
                if (index >= 0 && index < table.getOffers().size()) {
                    SpellTableOffer offer = table.getOffers().get(index);
                    if (isAffordable(offer) && this.minecraft != null && this.minecraft.gameMode != null) {
                        // 与原版附魔台三行相同的按钮通道：按钮 id → Menu#clickMenuButton。
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, index);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** @return 0..2 if the GUI-relative point is inside one of the three vanilla-style rows, else -1. */
    private int rowIndexAt(int relX, int relY) {
        if (relX < ROW_X || relX >= ROW_X + ROW_W) {
            return -1;
        }
        for (int i = 0; i < 3; i++) {
            int top = ROW_TOP_0 + i * ROW_STEP;
            if (relY >= top && relY < top + ROW_H) {
                return i;
            }
        }
        return -1;
    }

    /** Cuts plain text to maxWidth pixels, appending an ellipsis when needed. */
    private static String fitText(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        if (font.width(ellipsis) > maxWidth) {
            return "";
        }
        String cut = text;
        while (!cut.isEmpty() && font.width(cut + ellipsis) > maxWidth) {
            cut = cut.substring(0, cut.offsetByCodePoints(cut.length(), -1));
        }
        return cut + ellipsis;
    }
}
