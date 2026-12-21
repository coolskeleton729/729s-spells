package com.spells729.menu;

import com.spells729.block.entity.SpellAssemblyTableBlockEntity;
import com.spells729.registry.ModMenuTypes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 法术装配台菜单：中央攻击模块槽 + 按攻击模块展开的周边部件槽 + 玩家物品栏。
 *
 * <p>版式取自 2026-12-19 美术稿（176×208）。中央槽始终存在且是唯一可见槽位；
 * 周边槽只在中央放着攻击模块时通过 {@link ConfigSlot#isActive()} 激活并显示其物品。
 * 火球展开四个槽：N=施法位置、E=发射方向、S=数量、W=排布方式；
 * 箭在此基础上多展开右上 NE 的第五槽「初速」；药水核心展开环形排列的三个槽：
 * N=实体部件、SE（右下）=强度部件、SW（左下）=药水瓶（装配后返还空瓶）。
 *
 * <p>每个周边槽只接受当前攻击模块对应类别的法术部件。所需部件集齐后取走中央攻击模块：
 * 消耗中央核心与全部部件/药水瓶，取出者获得对应完整法术（火球/箭/爆炸/药水）。只放了一部分部件时不能取走中央核心。
 */
public class SpellAssemblyTableMenu extends AbstractContainerMenu {
    public static final int CENTER_SLOT = 0;
    public static final int SLOT_N = 1; // 施法位置
    public static final int SLOT_E = 2; // 发射方向
    public static final int SLOT_S = 3; // 数量
    public static final int SLOT_W = 4; // 排布方式 / 强度（爆炸）
    public static final int SLOT_SPEED = 5; // 初速（仅箭展开）
    public static final int SLOT_SE = 6; // 强度（仅药水展开，右下）
    public static final int SLOT_SW = 7; // 药水瓶（仅药水展开，左下）

    /** 16×16 物品渲染区左上角（GUI 相对坐标）；18×18 槽底在贴图里。 */
    private static final int CENTER_X = 80;
    private static final int CENTER_Y = 54;
    private static final int N_X = 80;
    private static final int N_Y = 14;
    private static final int E_X = 120;
    private static final int E_Y = 54;
    private static final int S_X = 80;
    private static final int S_Y = 94;
    private static final int W_X = 40;
    private static final int W_Y = 54;
    /** 箭的第五槽：右上 NE（18×18 槽底左上角 (107,25)，物品区 (108,26)）。 */
    private static final int SPEED_X = 108;
    private static final int SPEED_Y = 26;
    /** 药水核心的右下 SE 强度槽：18×18 槽底左上角 (107,81)，物品区 (108,82)。 */
    private static final int SE_X = 108;
    private static final int SE_Y = 82;
    /** 药水核心的左下 SW 药水瓶槽：18×18 槽底左上角 (51,81)，物品区 (52,82)。 */
    private static final int SW_X = 52;
    private static final int SW_Y = 82;

    /** 玩家物品栏（相对 176×166 原版容器整体下移 42px）。 */
    private static final int INV_X = 8;
    private static final int INV_Y = 126;
    private static final int HOTBAR_Y = 184;
    private static final int PITCH = 18;
    /** 周边槽共 7 个（N/E/S/W + NE + SE + SW），玩家主物品栏槽的菜单索引从其后的 8 开始。 */
    private static final int PLAYER_MAIN_START = SpellAssemblyTableBlockEntity.SLOT_COUNT;
    private static final int PLAYER_MAIN_END = PLAYER_MAIN_START + 27;
    private static final int PLAYER_HOTBAR_END = PLAYER_MAIN_START + 36;
    private static final int PLAYER_FIRST = PLAYER_MAIN_START;
    private static final int PLAYER_LAST = PLAYER_HOTBAR_END;

    private final BlockPos pos;
    private final SpellAssemblyTableBlockEntity table;

    public SpellAssemblyTableMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public SpellAssemblyTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.SPELL_ASSEMBLY_TABLE.get(), containerId);
        this.pos = pos;
        if (!(inventory.player.level().getBlockEntity(pos) instanceof SpellAssemblyTableBlockEntity tableEntity)) {
            throw new IllegalStateException("Missing SpellAssemblyTableBlockEntity at " + pos);
        }
        this.table = tableEntity;

        // 中央攻击模块槽（始终可见）
        this.addSlot(new CenterSlot(table, CENTER_SLOT, CENTER_X, CENTER_Y));
        // 火球模块的四个周边配置槽；未放入火球时 isActive() 为 false，不显示也不可点击。
        this.addSlot(new ConfigSlot(table, SLOT_N, N_X, N_Y));
        this.addSlot(new ConfigSlot(table, SLOT_E, E_X, E_Y));
        this.addSlot(new ConfigSlot(table, SLOT_S, S_X, S_Y));
        this.addSlot(new ConfigSlot(table, SLOT_W, W_X, W_Y));
        // 箭模块的第五槽：右上 NE 初速槽（仅中央放箭时激活）。
        this.addSlot(new ConfigSlot(table, SLOT_SPEED, SPEED_X, SPEED_Y));
        // 药水核心的两个新槽：右下 SE 强度槽、左下 SW 药水瓶槽（仅中央放药水核心时激活）。
        this.addSlot(new ConfigSlot(table, SLOT_SE, SE_X, SE_Y));
        this.addSlot(new ConfigSlot(table, SLOT_SW, SW_X, SW_Y));

        // 玩家主物品栏 3 行 × 9 列
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9,
                        INV_X + col * PITCH, INV_Y + row * PITCH));
            }
        }
        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, INV_X + col * PITCH, HOTBAR_Y));
        }
    }

    public SpellAssemblyTableBlockEntity getTable() {
        return table;
    }

    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return table.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == CENTER_SLOT) {
            if (!table.canPickupCenter()) {
                return ItemStack.EMPTY;
            }
            if (table.isReadyToAssemble()) {
                // Shift 取出且所需部件集齐：装配成对应法术并放进背包；背包放不下的部分掉落在玩家身边。
                ItemStack spell = table.takeAssembledSpell();
                // 药水核心装配会返还 1 个空瓶，这里直接交给玩家（背包满则掉落）。
                table.deliverPendingReturns(player);
                if (spell.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                ItemStack resultCopy = spell.copy();
                this.moveItemStackTo(spell, PLAYER_MAIN_START, PLAYER_HOTBAR_END, true);
                if (!spell.isEmpty() && player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.drop(spell, false);
                }
                slot.setChanged();
                return resultCopy;
            }
            moved = this.moveItemStackTo(stack, PLAYER_MAIN_START, PLAYER_HOTBAR_END, true);
        } else if (index >= SLOT_N && index < SpellAssemblyTableBlockEntity.SLOT_COUNT) {
            moved = this.moveItemStackTo(stack, PLAYER_MAIN_START, PLAYER_HOTBAR_END, true);
        } else {
            moved = false;
            // Attack module from the player inventory goes into the centre first.
            if (SpellAssemblyTableBlockEntity.isAttackModule(stack) && !table.isAttackModuleActive()) {
                moved = this.moveItemStackTo(stack, CENTER_SLOT, CENTER_SLOT + 1, false);
            }
            // While an attack module is in the centre its spell-part slots are open.
            // ConfigSlot#mayPlace only accepts the matching category for each active slot, so this routes
            // the part kinds to their own slots (including the arrow-only NE speed slot).
            if (!moved && table.isAttackModuleActive()) {
                moved = this.moveItemStackTo(stack, SLOT_N, SpellAssemblyTableBlockEntity.SLOT_COUNT, false);
            }
            if (!moved) {
                moved = this.moveInsidePlayerInventory(stack, index);
            }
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

    /** 中央槽：只接受法术核心（火球/箭/爆炸/药水），一次一个；周边有物品且未集齐时不可取走。 */
    private static final class CenterSlot extends Slot {
        private final SpellAssemblyTableBlockEntity table;

        private CenterSlot(SpellAssemblyTableBlockEntity table, int slotIndex, int x, int y) {
            super(table, slotIndex, x, y);
            this.table = table;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpellAssemblyTableBlockEntity.isAttackModule(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return table.canPickupCenter();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }

        @Override
        public Optional<ItemStack> tryRemove(int amount, int decrement, Player player) {
            Optional<ItemStack> removed = super.tryRemove(amount, decrement, player);
            if (removed.isPresent()) {
                // 左键拿起/快速移动装配好的法术时，把药水核心返还的空瓶交给玩家。
                table.deliverPendingReturns(player);
            }
            return removed;
        }
    }

    /** 周边部件槽：只在该槽对当前法术核心展开时可见、可交互；只接受该槽对应的物品。 */
    private static final class ConfigSlot extends Slot {
        private final SpellAssemblyTableBlockEntity table;

        private ConfigSlot(SpellAssemblyTableBlockEntity table, int slotIndex, int x, int y) {
            super(table, slotIndex, x, y);
            this.table = table;
        }

        @Override
        public boolean isActive() {
            return table.isPeripheralSlotActive(this.getSlotIndex());
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return table.canPlacePeripheral(this.getSlotIndex(), stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return table.isPeripheralSlotActive(this.getSlotIndex());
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
