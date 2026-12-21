package com.spells729.block.entity;

import com.spells729.menu.SpellAssemblyTableMenu;
import com.spells729.registry.ModBlockEntities;
import com.spells729.registry.ModItems;
import com.spells729.spell.PotionSpell;
import com.spells729.spell.SpellParameters;
import com.spells729.spell.SpellParts;
import com.spells729.spell.Spells;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 法术装配台方块实体：中央法术核心槽 + 各核心专属的周边部件槽。
 *
 * <p>槽位不是固定显示的，而是按中央法术核心决定：
 * <ul>
 *   <li>火球：N=施法位置部件、E=发射方向部件、S=数量部件、W=排布方式部件（四个槽）；</li>
 *   <li>箭：同样四个槽，外加右上方（NE）第五槽「初速」；</li>
 *   <li>爆炸：N=施法位置部件、W=强度部件（两个槽）；</li>
 *   <li>药水：三个槽环形排列——N=实体部件、SE（右下）=强度部件、SW（左下）=药水瓶
 *       （接受带实际药水效果的原版药水瓶；装配时消耗药水瓶并返还 1 个空瓶）；</li>
 *   <li>暴风雪 / 障碍：N=施法位置部件、W=强度部件；闪电：仅 N=施法位置部件；</li>
 *   <li>治疗 / 漂浮：N=实体部件、SE（右下）=强度部件；飞行：仅 SE（右下）=强度部件（只对玩家本人生效）；</li>
 *   <li>空或其他物品：只显示中央槽。</li>
 * </ul>
 * 每个槽位只接受对应类别的任一已注册法术部件变体。中央核心 + 它要求的全部部件就位后，
 * 取出中央核心会把所有部件一并消耗、把所选部件 ID 写入完整法术 NBT 的 Parts，并生成对应法术
 * （火球、箭或爆炸）。若周边只放了一部分部件则不匹配任何产物，也不允许取走中央模块。
 */
public class SpellAssemblyTableBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int CENTER = 0;
    public static final int NORTH = 1;
    public static final int EAST = 2;
    public static final int SOUTH = 3;
    public static final int WEST = 4;
    /** 仅箭矢展开的周边槽：右上（NE）的初速槽。 */
    public static final int SPEED = 5;
    /** 仅药水核心展开的周边槽：右下（SE）的强度槽。 */
    public static final int SOUTH_EAST = 6;
    /** 仅药水核心展开的周边槽：左下（SW）的药水瓶槽。 */
    public static final int SOUTH_WEST = 7;
    public static final int SLOT_COUNT = 8;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    /** 装配后待交付给玩家的返还物（药水核心装配后返还 1 个空瓶），由菜单在取出法术时转交。 */
    private final List<ItemStack> pendingReturns = new ArrayList<>();

    public SpellAssemblyTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPELL_ASSEMBLY_TABLE.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // Core detection
    // ------------------------------------------------------------------

    public boolean isFireballActive() {
        return isFireballModule(items.get(CENTER));
    }

    public static boolean isFireballModule(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_FIREBALL.get());
    }

    public boolean isArrowActive() {
        return isArrowModule(items.get(CENTER));
    }

    public static boolean isArrowModule(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_ARROW.get());
    }

    public boolean isExplosionActive() {
        return isExplosionCore(items.get(CENTER));
    }

    public static boolean isExplosionCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_EXPLOSION.get());
    }

    public boolean isPotionActive() {
        return isPotionCore(items.get(CENTER));
    }

    public static boolean isPotionCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_POTION.get());
    }

    public boolean isBlizzardActive() {
        return isBlizzardCore(items.get(CENTER));
    }

    public static boolean isBlizzardCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_BLIZZARD.get());
    }

    public boolean isBarrierActive() {
        return isBarrierCore(items.get(CENTER));
    }

    public static boolean isBarrierCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_BARRIER.get());
    }

    public boolean isHealActive() {
        return isHealCore(items.get(CENTER));
    }

    public static boolean isHealCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_HEAL.get());
    }

    public boolean isLightningActive() {
        return isLightningCore(items.get(CENTER));
    }

    public static boolean isLightningCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_LIGHTNING.get());
    }

    public boolean isFlightActive() {
        return isFlightCore(items.get(CENTER));
    }

    public static boolean isFlightCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_FLIGHT.get());
    }

    public boolean isLevitationActive() {
        return isLevitationCore(items.get(CENTER));
    }

    public static boolean isLevitationCore(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.ATTACK_MODULE_LEVITATION.get());
    }

    /** 中央槽只接受法术核心：火球、箭、爆炸、药水、暴风雪、障碍、治疗、闪电、飞行、漂浮。 */
    public static boolean isAttackModule(ItemStack stack) {
        return isFireballModule(stack) || isArrowModule(stack) || isExplosionCore(stack) || isPotionCore(stack)
                || isBlizzardCore(stack) || isBarrierCore(stack) || isHealCore(stack)
                || isLightningCore(stack) || isFlightCore(stack) || isLevitationCore(stack);
    }

    /** 当前是否放着任一已定义法术核心。 */
    public boolean isAttackModuleActive() {
        return isFireballActive() || isArrowActive() || isExplosionActive() || isPotionActive()
                || isBlizzardActive() || isBarrierActive() || isHealActive()
                || isLightningActive() || isFlightActive() || isLevitationActive();
    }

    // ------------------------------------------------------------------
    // Peripheral slots / assembly
    // ------------------------------------------------------------------

    /** 周边配置槽里是否还有物品（有物品时不允许取走中央核心，防止附属物品失去显示/访问）。 */
    public boolean hasPeripheralItems() {
        for (int i = CENTER + 1; i < SLOT_COUNT; i++) {
            if (!items.get(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 当前激活的法术核心在指定周边槽位期望的法术部件类别。
     * 返回 null 表示该槽位当前未展开/不适用。
     */
    public SpellParts.Category expectedPeripheralCategory(int index) {
        if (isFireballActive() || isArrowActive()) {
            switch (index) {
                case NORTH:
                    return SpellParts.Category.POSITION;
                case EAST:
                    return SpellParts.Category.DIRECTION;
                case SOUTH:
                    return SpellParts.Category.COUNT;
                case WEST:
                    return SpellParts.Category.ARRANGEMENT;
                case SPEED:
                    return isArrowActive() ? SpellParts.Category.SPEED : null;
                default:
                    return null;
            }
        }
        if (isExplosionActive() || isBlizzardActive() || isBarrierActive()) {
            return switch (index) {
                case NORTH -> SpellParts.Category.POSITION;
                case WEST -> SpellParts.Category.STRENGTH;
                default -> null;
            };
        }
        if (isLightningActive()) {
            return index == NORTH ? SpellParts.Category.POSITION : null;
        }
        if (isPotionActive()) {
            return switch (index) {
                case NORTH -> SpellParts.Category.ENTITY;
                case SOUTH_EAST -> SpellParts.Category.STRENGTH;
                default -> null;
            };
        }
        if (isFlightActive()) {
            // 飞行只对施法者本人生效，已移除实体槽，仅保留 SE 强度槽。
            return index == SOUTH_EAST ? SpellParts.Category.STRENGTH : null;
        }
        if (isHealActive() || isLevitationActive()) {
            return switch (index) {
                case NORTH -> SpellParts.Category.ENTITY;
                case SOUTH_EAST -> SpellParts.Category.STRENGTH;
                default -> null;
            };
        }
        return null;
    }

    /** 该周边槽位当前是否对中央法术核心展开并可见、可交互。 */
    public boolean isPeripheralSlotActive(int index) {
        if (isPotionActive() && index == SOUTH_WEST) {
            return true;
        }
        return expectedPeripheralCategory(index) != null;
    }

    /** 药水核心专用的药水瓶槽（SW，左下）：不按法术部件类别校验，改为校验带实际效果的原版药水瓶。 */
    public boolean isPotionBottleSlot(int index) {
        return isPotionActive() && index == SOUTH_WEST;
    }

    /** 指定周边槽是否接受该物品（部件槽只接受对应类别，药水瓶槽只接受带实际效果的原版药水瓶）。 */
    public boolean canPlacePeripheral(int index, ItemStack stack) {
        if (!isPeripheralSlotActive(index) || stack.isEmpty()) {
            return false;
        }
        if (isPotionBottleSlot(index)) {
            return PotionSpell.isValidPotionBottle(stack);
        }
        SpellParts.Category expected = expectedPeripheralCategory(index);
        return expected != null && SpellParts.isCategory(stack, expected);
    }

    /** 中央核心要求的全部周边槽是否各自放着对应类别的有效法术部件（药水核心三轮为实体/强度/药水瓶）。 */
    public boolean isReadyToAssemble() {
        if (!isAttackModuleActive()) {
            return false;
        }
        for (int i = CENTER + 1; i < SLOT_COUNT; i++) {
            ItemStack stack = items.get(i);
            if (!isPeripheralSlotActive(i)) {
                if (!stack.isEmpty()) {
                    return false;
                }
            } else if (isPotionBottleSlot(i)) {
                if (!PotionSpell.isValidPotionBottle(stack)) {
                    return false;
                }
            } else if (!SpellParts.isCategory(stack, expectedPeripheralCategory(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 完成装配并取出：消耗中央法术核心与它要求的全部法术部件，把所选部件 ID 固定写入法术 NBT，
     * 返回对应的完整法术（火球/箭/爆炸/药水）。未集齐所需有效部件时不做任何改变并返回空堆。
     */
    public ItemStack takeAssembledSpell() {
        if (!isReadyToAssemble()) {
            return ItemStack.EMPTY;
        }
        boolean arrow = isArrowActive();
        boolean fireball = isFireballActive();
        boolean explosion = isExplosionActive();
        boolean potion = isPotionActive();
        boolean blizzard = isBlizzardActive();
        boolean barrier = isBarrierActive();
        boolean heal = isHealActive();
        boolean lightning = isLightningActive();
        boolean flight = isFlightActive();
        boolean levitation = isLevitationActive();
        boolean positionStrength = explosion || blizzard || barrier;
        boolean entityStrength = heal || levitation;
        boolean usePosition = fireball || arrow || positionStrength || lightning;
        boolean fireballLike = fireball || arrow;
        SpellParameters parameters;
        String spellPath;
        if (potion) {
            parameters = new SpellParameters(
                    SpellParts.POSITION_CASTER,
                    SpellParts.DIRECTION_LOOK,
                    SpellParts.COUNT_ONE,
                    SpellParts.ARRANGEMENT_PARALLEL,
                    SpellParts.SPEED_ONE,
                    SpellParts.getPartId(items.get(SOUTH_EAST)),
                    SpellParts.getPartId(items.get(NORTH)),
                    PotionSpell.effectsFromBottle(items.get(SOUTH_WEST)));
            spellPath = Spells.POTION;
            // 药水核心装配消耗药水瓶并固定其效果，返还 1 个原版空瓶。
            pendingReturns.add(new ItemStack(Items.GLASS_BOTTLE));
        } else {
            parameters = new SpellParameters(
                    usePosition ? SpellParts.getPartId(items.get(NORTH)) : SpellParts.POSITION_CASTER,
                    fireballLike ? SpellParts.getPartId(items.get(EAST)) : SpellParts.DIRECTION_LOOK,
                    fireballLike ? SpellParts.getPartId(items.get(SOUTH)) : SpellParts.COUNT_ONE,
                    fireballLike ? SpellParts.getPartId(items.get(WEST)) : SpellParts.ARRANGEMENT_PARALLEL,
                    arrow ? SpellParts.getPartId(items.get(SPEED)) : SpellParts.SPEED_ONE,
                    positionStrength ? SpellParts.getPartId(items.get(WEST))
                            : ((entityStrength || flight) ? SpellParts.getPartId(items.get(SOUTH_EAST))
                                    : SpellParts.STRENGTH_ONE),
                    entityStrength ? SpellParts.getPartId(items.get(NORTH)) : SpellParts.ENTITY_CASTER,
                    List.of());
            if (explosion) {
                spellPath = Spells.EXPLOSION;
            } else if (blizzard) {
                spellPath = Spells.BLIZZARD;
            } else if (barrier) {
                spellPath = Spells.BARRIER;
            } else if (heal) {
                spellPath = Spells.HEAL;
            } else if (lightning) {
                spellPath = Spells.LIGHTNING;
            } else if (flight) {
                spellPath = Spells.FLIGHT;
            } else if (levitation) {
                spellPath = Spells.LEVITATION;
            } else if (arrow) {
                spellPath = Spells.ARROW;
            } else {
                spellPath = Spells.FIREBALL;
            }
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            items.set(i, ItemStack.EMPTY);
        }
        setChanged();
        return Spells.createSpell(spellPath, parameters);
    }

    /** 把装配时产生的返还物（空瓶）交给玩家；背包放不下时掉在玩家身边。 */
    public void deliverPendingReturns(Player player) {
        if (player == null || pendingReturns.isEmpty()) {
            pendingReturns.clear();
            return;
        }
        for (ItemStack stack : pendingReturns) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        pendingReturns.clear();
    }

    /** 周边槽全空（可取回核心）或所需部件集齐（取出即装配成法术）时才允许取走中央核心。 */
    public boolean canPickupCenter() {
        return !hasPeripheralItems() || isReadyToAssemble();
    }

    public void dropContents() {
        if (level == null || level.isClientSide) {
            return;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D,
                        stack.copy());
                items.set(i, ItemStack.EMPTY);
            }
        }
        for (ItemStack stack : pendingReturns) {
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D,
                        stack.copy());
            }
        }
        pendingReturns.clear();
    }

    // ------------------------------------------------------------------
    // Container
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int index) {
        return index >= 0 && index < SLOT_COUNT ? items.get(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        if (index == CENTER && amount > 0 && isReadyToAssemble()) {
            // 手动拿起/快速移动中央法术核心：全部部件被消耗，返回完整法术而不是核心物品。
            return takeAssembledSpell();
        }
        ItemStack removed = ContainerHelper.removeItem(items, index, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        if (index == CENTER && isReadyToAssemble()) {
            return takeAssembledSpell();
        }
        return ContainerHelper.takeItem(items, index);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index < 0 || index >= SLOT_COUNT) {
            return;
        }
        items.set(index, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        if (index == CENTER) {
            return isAttackModule(stack);
        }
        if (index > CENTER && index < SLOT_COUNT) {
            return canPlacePeripheral(index, stack);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < SLOT_COUNT; i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items);
    }

    // ------------------------------------------------------------------
    // MenuProvider
    // ------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.spells729.spell_assembly_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SpellAssemblyTableMenu(containerId, inventory, worldPosition);
    }
}
