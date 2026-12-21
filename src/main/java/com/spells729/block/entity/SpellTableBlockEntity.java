package com.spells729.block.entity;

import com.spells729.menu.SpellTableMenu;
import com.spells729.registry.ModBlockEntities;
import com.spells729.registry.ModItems;
import com.spells729.table.SpellTableOffer;
import com.spells729.table.SpellTableOffers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 法术台的方块实体：持有唯一槽位里的物品（空白模板或待取成品）和一次抽取的状态。
 *
 * <p>候补由 {@link SpellTableOffers} 按法术台周围 5×5×3 环境扫描结果真实生成，
 * 并随方块实体 NBT 持久化 / 同步到客户端；选定一格会消耗空白模板与对应的玩家经验等级。
 */
public class SpellTableBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final String TAG_STATE = "TableState";
    public static final String TAG_SELECTED = "Selected";
    public static final String TAG_OFFERS = "Offers";
    public static final int SLOT_COUNT = 1;

    public enum TableState {
        /** 模板/成品槽为空，等待放入空白模板。 */
        EMPTY,
        /** 槽位暂存空白模板，右侧三行真实候补已展开。 */
        READY,
        /** 模板已消耗，槽位里是被选中的成品，等待取走。 */
        RESULT
    }

    private final NonNullList<ItemStack> dial = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private TableState tableState = TableState.EMPTY;
    private int selectedIndex = -1;
    private List<SpellTableOffer> offers = List.of();

    public SpellTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPELL_TABLE.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // GUI state (read by the client screen through the synced block entity)
    // ------------------------------------------------------------------

    public TableState getTableState() {
        return tableState;
    }

    /** 当前候补列表（仅 READY 状态非空，固定三行；客户端读取的是服务端生成并同步的同一份数据）。 */
    public List<SpellTableOffer> getOffers() {
        return offers;
    }

    /** 成品待取时被选中的候补下标；其他状态为 -1。 */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    public ItemStack getDialItem() {
        return dial.get(0);
    }

    /** 唯一槽位当前是否接受空白模板（Slot#mayPlace 使用）。 */
    public boolean canPlaceTemplate(ItemStack stack) {
        return tableState == TableState.EMPTY && isBlankTemplate(stack);
    }

    private static boolean isBlankTemplate(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.BLANK_TEMPLATE.get());
    }

    /**
     * 选择一张候补：校验状态与经验等级 → 扣除经验并消耗槽位里的空白模板 → 把成品放进同一槽位。
     * 由菜单在服务端调用（对应「点击附魔台式候补行」的按钮 id）。创造模式玩家不扣经验。
     */
    public boolean selectOffer(int index, Player player) {
        if (level == null || level.isClientSide) {
            return false;
        }
        if (tableState != TableState.READY || index < 0 || index >= offers.size()) {
            return false;
        }
        if (!isBlankTemplate(dial.get(0))) {
            resetToEmpty();
            setChanged();
            return false;
        }
        SpellTableOffer offer = offers.get(index);
        boolean creative = player != null && player.getAbilities().instabuild;
        if (!creative && (player == null || player.experienceLevel < offer.cost())) {
            return false;
        }
        ItemStack result = offer.result();
        if (result.isEmpty()) {
            return false;
        }
        if (!creative) {
            player.giveExperienceLevels(-offer.cost());
        }
        dial.set(0, result);
        tableState = TableState.RESULT;
        selectedIndex = index;
        offers = List.of();
        setChanged();
        return true;
    }

    private void resetToEmpty() {
        tableState = TableState.EMPTY;
        selectedIndex = -1;
        offers = List.of();
    }

    /** 按周围方块环境生成三行真实候补（只在服务端调用；客户端拿不到 ServerLevel 时返回空表）。 */
    private List<SpellTableOffer> generateOffers() {
        if (level instanceof ServerLevel serverLevel) {
            return SpellTableOffers.create(serverLevel, worldPosition);
        }
        return List.of();
    }

    // ------------------------------------------------------------------
    // Container implementation (one slot: the dial)
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return dial.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? dial.get(0) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        ItemStack removed = ContainerHelper.removeItem(dial, index, amount);
        if (!removed.isEmpty() && level != null && !level.isClientSide) {
            if ((tableState == TableState.READY || tableState == TableState.RESULT) && dial.get(0).isEmpty()) {
                resetToEmpty();
            }
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack removed = ContainerHelper.takeItem(dial, index);
        if (!removed.isEmpty() && level != null && !level.isClientSide) {
            if (tableState == TableState.READY || tableState == TableState.RESULT) {
                resetToEmpty();
            }
        }
        return removed;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index != 0) {
            return;
        }
        dial.set(0, stack);
        if (level == null || level.isClientSide) {
            return;
        }
        switch (tableState) {
            case EMPTY -> {
                if (isBlankTemplate(stack)) {
                    tableState = TableState.READY;
                    selectedIndex = -1;
                    offers = generateOffers();
                }
            }
            case READY -> {
                if (!isBlankTemplate(stack)) {
                    // The player took the template back (or replaced it): nothing is consumed.
                    resetToEmpty();
                }
            }
            case RESULT -> {
                if (stack.isEmpty()) {
                    resetToEmpty();
                }
            }
        }
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return index == 0 && canPlaceTemplate(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        dial.set(0, ItemStack.EMPTY);
        resetToEmpty();
    }

    /** 方块被移除时把槽位里的模板/成品掉出来，避免物品丢失。 */
    public void dropDialContents() {
        if (level == null || level.isClientSide) {
            return;
        }
        ItemStack stack = dial.get(0);
        if (!stack.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D,
                    stack.copy());
            dial.set(0, ItemStack.EMPTY);
            resetToEmpty();
        }
    }

    // ------------------------------------------------------------------
    // Synchronisation + persistence
    // ------------------------------------------------------------------

    /**
     * Marks the block entity dirty and pushes the new state to clients so an open
     * screen can switch from empty → ready → result (and back) immediately.
     */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, dial);
        tag.putString(TAG_STATE, tableState.name());
        tag.putInt(TAG_SELECTED, selectedIndex);
        if (tableState == TableState.READY) {
            ListTag offerList = new ListTag();
            for (SpellTableOffer offer : offers) {
                offerList.add(offer.toTag());
            }
            tag.put(TAG_OFFERS, offerList);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, dial);
        TableState loaded;
        try {
            loaded = TableState.valueOf(tag.getString(TAG_STATE));
        } catch (IllegalArgumentException e) {
            loaded = TableState.EMPTY;
        }
        tableState = loaded;
        selectedIndex = tag.getInt(TAG_SELECTED);
        offers = tableState == TableState.READY ? loadOffers(tag) : List.of();
        // Repair inconsistent saved data.
        if (tableState == TableState.READY && !isBlankTemplate(dial.get(0))) {
            resetToEmpty();
        } else if (tableState == TableState.READY && offers.size() != SpellTableOffers.ROW_COUNT) {
            // 旧存档（READY 但还没有保存过候补）在服务端按当前环境重新生成。
            offers = generateOffers();
        } else if (tableState == TableState.RESULT) {
            if (dial.get(0).isEmpty()) {
                resetToEmpty();
            } else {
                selectedIndex = Mth.clamp(selectedIndex, 0, 2);
            }
        } else if (tableState == TableState.EMPTY) {
            selectedIndex = -1;
        }
    }

    private static List<SpellTableOffer> loadOffers(CompoundTag tag) {
        if (!tag.contains(TAG_OFFERS, Tag.TAG_LIST)) {
            return List.of();
        }
        ListTag list = tag.getList(TAG_OFFERS, Tag.TAG_COMPOUND);
        List<SpellTableOffer> loaded = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            SpellTableOffer offer = SpellTableOffer.fromTag(list.getCompound(i));
            if (offer != null) {
                loaded.add(offer);
            }
        }
        return List.copyOf(loaded);
    }

    // ------------------------------------------------------------------
    // MenuProvider
    // ------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.spells729.spell_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SpellTableMenu(containerId, inventory, worldPosition);
    }
}
