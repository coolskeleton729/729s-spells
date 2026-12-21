package com.spells729.table;

import com.spells729.registry.ModItems;
import com.spells729.spell.SpellParts;
import com.spells729.spell.Spells;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 法术台右侧三行候补中的一行：由环境扫描与候选池生成的真实候补。
 *
 * <p>候补只保存「种类 + 候选 ID + 品质 + 经验等级代价」四个字段，名称 / 法术属性 / 类别 /
 * 默认参数与成品物品都在渲染或取出时按当前语言和注册表实时构造，因此可以原样写入方块实体 NBT
 * 并在客户端重建，不依赖客户端语言。
 *
 * @param kind    CORE = 法术核心（十种核心之一）；PART = 七类法术部件之一
 * @param id      CORE 时是法术路径（fireball / arrow / explosion / potion / blizzard / barrier / heal / lightning / flight / levitation）；PART 时是部件资源位置 ID
 * @param quality 该行显示的品质等级 1..10（当前为环境基础品质 ± 行偏移的暂定原型值）
 * @param cost    选定该行需要消耗的玩家经验等级
 */
public record SpellTableOffer(Kind kind, String id, int quality, int cost) {
    public enum Kind {
        CORE,
        PART
    }

    public static final String TAG_KIND = "Kind";
    public static final String TAG_ID = "Id";
    public static final String TAG_QUALITY = "Quality";
    public static final String TAG_COST = "Cost";

    /** 候补取走后放进槽位的成品物品堆。 */
    public ItemStack result() {
        if (kind == Kind.CORE) {
            return switch (id) {
                case Spells.ARROW -> new ItemStack(ModItems.ATTACK_MODULE_ARROW.get());
                case Spells.EXPLOSION -> new ItemStack(ModItems.ATTACK_MODULE_EXPLOSION.get());
                case Spells.POTION -> new ItemStack(ModItems.ATTACK_MODULE_POTION.get());
                case Spells.BLIZZARD -> new ItemStack(ModItems.ATTACK_MODULE_BLIZZARD.get());
                case Spells.BARRIER -> new ItemStack(ModItems.ATTACK_MODULE_BARRIER.get());
                case Spells.HEAL -> new ItemStack(ModItems.ATTACK_MODULE_HEAL.get());
                case Spells.LIGHTNING -> new ItemStack(ModItems.ATTACK_MODULE_LIGHTNING.get());
                case Spells.FLIGHT -> new ItemStack(ModItems.ATTACK_MODULE_FLIGHT.get());
                case Spells.LEVITATION -> new ItemStack(ModItems.ATTACK_MODULE_LEVITATION.get());
                default -> new ItemStack(ModItems.ATTACK_MODULE_FIREBALL.get());
            };
        }
        ResourceLocation partId = ResourceLocation.tryParse(id);
        if (partId == null || SpellParts.getDefinition(partId) == null) {
            return ItemStack.EMPTY;
        }
        return SpellParts.create(partId);
    }

    /** 行内与提示框标题显示的名称：核心用法术名（火球/箭/爆炸/药水），部件用完整部件物品名。 */
    public Component name() {
        if (kind == Kind.CORE) {
            return Spells.displayName(id);
        }
        SpellParts.PartDefinition definition = partDefinition();
        return definition == null ? Component.empty() : definition.itemName();
    }

    /** 法术核心有法术属性；法术部件没有法术属性（2026-12-20 用户确认）。 */
    public boolean hasSpellProperty() {
        return kind == Kind.CORE;
    }

    /**
     * 法术属性标签（仅法术核心）：火球/爆炸 → 火、箭 → 物理、药水 → 水、暴风雪 → 冰、
     * 障碍 → 地、治疗 → 自然、闪电 → 电、飞行/漂浮 → 风。
     * 法术部件没有法术属性，返回空组件；调用前先看 {@link #hasSpellProperty()}。
     */
    public Component spellProperty() {
        if (kind != Kind.CORE) {
            return Component.empty();
        }
        SpellTableEnvironment.Property property;
        if (Spells.ARROW.equals(id)) {
            property = SpellTableEnvironment.Property.PHYSICAL;
        } else if (Spells.POTION.equals(id)) {
            property = SpellTableEnvironment.Property.WATER;
        } else if (Spells.BLIZZARD.equals(id)) {
            property = SpellTableEnvironment.Property.ICE;
        } else if (Spells.BARRIER.equals(id)) {
            property = SpellTableEnvironment.Property.EARTH;
        } else if (Spells.HEAL.equals(id)) {
            property = SpellTableEnvironment.Property.NATURE;
        } else if (Spells.LIGHTNING.equals(id)) {
            property = SpellTableEnvironment.Property.LIGHTNING;
        } else if (Spells.FLIGHT.equals(id) || Spells.LEVITATION.equals(id)) {
            property = SpellTableEnvironment.Property.WIND;
        } else {
            property = SpellTableEnvironment.Property.FIRE;
        }
        return property.displayName();
    }

    /** 类别标签：核心为「攻击模式」，部件为其所属部件类别名。 */
    public Component category() {
        if (kind == Kind.CORE) {
            return Component.translatable("gui.spells729.category.attack_mode");
        }
        SpellParts.PartDefinition definition = partDefinition();
        return definition == null ? Component.empty() : definition.category().displayName();
    }

    /** 提示框「固定参数」区域：核心列出各参数槽的默认取值；部件没有可展示的固定参数。 */
    public List<Component> parameterLines() {
        if (kind != Kind.CORE) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        if (Spells.POTION.equals(id)) {
            lines.add(Component.translatable("tooltip.spells729.spell.entity",
                    SpellParts.valueName(SpellParts.ENTITY_CASTER)));
            lines.add(Component.translatable("tooltip.spells729.spell.strength",
                    SpellParts.valueName(SpellParts.STRENGTH_ONE)));
            return List.copyOf(lines);
        }
        if (Spells.HEAL.equals(id) || Spells.LEVITATION.equals(id)) {
            lines.add(Component.translatable("tooltip.spells729.spell.entity",
                    SpellParts.valueName(SpellParts.ENTITY_CASTER)));
            lines.add(Component.translatable("tooltip.spells729.spell.strength",
                    SpellParts.valueName(SpellParts.STRENGTH_ONE)));
            return List.copyOf(lines);
        }
        if (Spells.FLIGHT.equals(id)) {
            lines.add(Component.translatable("tooltip.spells729.spell.strength",
                    SpellParts.valueName(SpellParts.STRENGTH_ONE)));
            return List.copyOf(lines);
        }
        lines.add(Component.translatable("tooltip.spells729.spell.position",
                SpellParts.valueName(SpellParts.POSITION_CASTER)));
        if (Spells.EXPLOSION.equals(id) || Spells.BLIZZARD.equals(id) || Spells.BARRIER.equals(id)) {
            lines.add(Component.translatable("tooltip.spells729.spell.strength",
                    SpellParts.valueName(SpellParts.STRENGTH_ONE)));
            return List.copyOf(lines);
        }
        if (Spells.LIGHTNING.equals(id)) {
            return List.copyOf(lines);
        }
        lines.add(Component.translatable("tooltip.spells729.spell.direction",
                SpellParts.valueName(SpellParts.DIRECTION_LOOK)));
        lines.add(Component.translatable("tooltip.spells729.spell.count",
                SpellParts.valueName(SpellParts.COUNT_ONE)));
        lines.add(Component.translatable("tooltip.spells729.spell.arrangement",
                SpellParts.valueName(SpellParts.ARRANGEMENT_PARALLEL)));
        if (Spells.ARROW.equals(id)) {
            lines.add(Component.translatable("tooltip.spells729.spell.speed",
                    SpellParts.valueName(SpellParts.SPEED_ONE)));
        }
        return List.copyOf(lines);
    }

    private SpellParts.PartDefinition partDefinition() {
        if (kind != Kind.PART) {
            return null;
        }
        return SpellParts.getDefinition(ResourceLocation.tryParse(id));
    }

    /** 候补是否仍然有效（防止存档 / 网络数据损坏时生成空成品或未知法术）。 */
    public boolean isValid() {
        if (kind == Kind.CORE) {
            return id != null && Spells.KNOWN_SPELLS.contains(id);
        }
        return partDefinition() != null;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_KIND, kind.name());
        tag.putString(TAG_ID, id);
        tag.putInt(TAG_QUALITY, quality);
        tag.putInt(TAG_COST, cost);
        return tag;
    }

    /** @return 解析出的候补；版本/种类/ID 无效时返回 null。 */
    public static SpellTableOffer fromTag(CompoundTag tag) {
        Kind kind;
        try {
            kind = Kind.valueOf(tag.getString(TAG_KIND));
        } catch (IllegalArgumentException e) {
            return null;
        }
        SpellTableOffer offer = new SpellTableOffer(kind, tag.getString(TAG_ID),
                tag.getInt(TAG_QUALITY), tag.getInt(TAG_COST));
        return offer.isValid() ? offer : null;
    }
}
