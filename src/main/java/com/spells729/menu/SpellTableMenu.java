package com.spells729.menu;

import com.spells729.block.entity.SpellTableBlockEntity;
import com.spells729.registry.ModItems;
import com.spells729.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 法术台菜单：1 个模板/成品槽 + 玩家 9×3 物品栏 + 快捷栏。
 *
 * <p>版式沿用原版附魔台 176×166 面板：槽位坐标就是原版附魔台的槽位坐标，槽底画在
 * {@code textures/gui/spell_table.png} 里。左侧只保留原版附魔台的物品槽位置（去掉青金石槽），
 * 它既接收空白模板，也存放待取成品；右侧三行沿用原版附魔台的符文条位置，不是物品槽。
 */
public class SpellTableMenu extends AbstractContainerMenu {
    public static final int DIAL_SLOT = 0;
    /** 原版附魔台的物品槽位置（GUI 相对坐标）；在本模组里放空白模板或暂存成品。 */
    public static final int DIAL_ITEM_X = 15;
    public static final int DIAL_ITEM_Y = 47;
    /** 原版附魔台/箱子共用的玩家物品栏槽位起点与 18px 节距。 */
    public static final int SLOT_X0 = 8;
    public static final int SLOT_Y0 = 84;
    public static final int HOTBAR_Y = 142;
    public static final int SLOT_PITCH = 18;
    private static final int PLAYER_MAIN_START = 1;
    private static final int PLAYER_MAIN_END = 28;
    private static final int PLAYER_HOTBAR_END = 37;

    private final BlockPos pos;
    private final SpellTableBlockEntity table;

    public SpellTableMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public SpellTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.SPELL_TABLE.get(), containerId);
        this.pos = pos;
        if (!(inventory.player.level().getBlockEntity(pos) instanceof SpellTableBlockEntity tableEntity)) {
            throw new IllegalStateException("Missing SpellTableBlockEntity at " + pos);
        }
        this.table = tableEntity;

        // 模板槽：沿用原版附魔台物品槽的位置（原青金石槽已从贴图抹去，不创建对应 Slot）。
        this.addSlot(new DialSlot(table, 0, DIAL_ITEM_X, DIAL_ITEM_Y));

        // 玩家主物品栏（3 行 × 9 列）
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9,
                        SLOT_X0 + col * SLOT_PITCH, SLOT_Y0 + row * SLOT_PITCH));
            }
        }
        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, SLOT_X0 + col * SLOT_PITCH, HOTBAR_Y));
        }
    }

    public SpellTableBlockEntity getTable() {
        return table;
    }

    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return table.stillValid(player);
    }

    /** 点击右侧候补行：id 为候补下标 0..2；空行没有候补，服务端会拒绝。 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= 3) {
            return false;
        }
        return table.selectOffer(id, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == DIAL_SLOT) {
            moved = this.moveItemStackTo(stack, PLAYER_MAIN_START, PLAYER_HOTBAR_END, true);
        } else if (stack.is(ModItems.BLANK_TEMPLATE.get()) && this.table.canPlaceTemplate(stack)) {
            moved = this.moveItemStackTo(stack, DIAL_SLOT, DIAL_SLOT + 1, false);
            if (!moved) {
                moved = moveInsidePlayerInventory(stack, index);
            }
        } else {
            moved = moveInsidePlayerInventory(stack, index);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveInsidePlayerInventory(ItemStack stack, int sourceIndex) {
        if (sourceIndex >= PLAYER_MAIN_START && sourceIndex < PLAYER_MAIN_END) {
            return this.moveItemStackTo(stack, PLAYER_MAIN_END, PLAYER_HOTBAR_END, false);
        }
        if (sourceIndex >= PLAYER_MAIN_END && sourceIndex < PLAYER_HOTBAR_END) {
            return this.moveItemStackTo(stack, PLAYER_MAIN_START, PLAYER_MAIN_END, false);
        }
        return false;
    }

    /**
     * 模板/成品槽：只接受空白模板，且一次只能放一张。模板在选定候补的瞬间才被消耗；
     * 在 READY 状态把模板取回则不扣任何东西并回到空态。
     */
    private static final class DialSlot extends Slot {
        private final SpellTableBlockEntity table;

        private DialSlot(SpellTableBlockEntity table, int slotIndex, int xPosition, int yPosition) {
            super(table, slotIndex, xPosition, yPosition);
            this.table = table;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return table.canPlaceTemplate(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    }
}
