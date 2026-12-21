package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.item.DebugStickItem;
import com.spells729.item.SpellItem;
import com.spells729.item.SpellPartItem;
import com.spells729.item.StaffItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Item registry: placeholder staff, block items, and the temporary template / preview items
 * that drive the spell table GUI before the real spell system exists.
 */
public final class ModItems {
    public static final DeferredRegister<Item> REGISTRY =
            DeferredRegister.create(ForgeRegistries.ITEMS, Spells729Mod.MOD_ID);

    /** 见习法杖：法杖物品；未装配法术时右键提示，工作台与完整法术合成可装配法术。 */
    public static final RegistryObject<Item> APPRENTICE_STAFF = REGISTRY.register("apprentice_staff",
            () -> new StaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.COMMON)));

    /** 法术台的方块物品（放置后得到 {@code spells729:spell_table} 方块）。 */
    public static final RegistryObject<Item> SPELL_TABLE = REGISTRY.register("spell_table",
            () -> new BlockItem(ModBlocks.SPELL_TABLE.get(), new Item.Properties()));

    /** 法术装配台的方块物品（放置后得到 {@code spells729:spell_assembly_table} 完整方块）。 */
    public static final RegistryObject<Item> SPELL_ASSEMBLY_TABLE = REGISTRY.register("spell_assembly_table",
            () -> new BlockItem(ModBlocks.SPELL_ASSEMBLY_TABLE.get(), new Item.Properties()));

    /**
     * 空白模板（统一模板，不再分类）：用于法术台抽取；一次产出是法术核心还是法术部件，
     * 由法术台周围 5×5×3 方块环境决定（见设计设定 §4.3/§5.3 与 SpellTableEnvironment / SpellTableOffers）。
     * 残骸合成空白模板的配方尚未实现。
     */
    public static final RegistryObject<Item> BLANK_TEMPLATE = REGISTRY.register("blank_template",
            () -> new Item(new Item.Properties()));

    /**
     * 法术核心：火球。法术台真实抽取（火属性环境、倾向法术核心时）会产出它；显示名「法术核心：火球」。
     */
    public static final RegistryObject<Item> ATTACK_MODULE_FIREBALL = REGISTRY.register("attack_module_fireball",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /**
     * 攻击模块：箭。可装配位置/方向/数量/排布方式/初速五个参数；与火球共用装配台中央槽。
     * 图标暂借原版箭矢占位，待美术给出专用贴图后替换。
     */
    public static final RegistryObject<Item> ATTACK_MODULE_ARROW = REGISTRY.register("attack_module_arrow",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /**
     * 法术核心：爆炸。装配台展开「施法位置 + 强度」双槽；装配后生成爆炸法术，
     * 施放时在施法位置部件决定的位置产生威力 = 2×强度等级的爆炸（默认有自伤）。
     * 图标暂借原版 TNT 占位，待美术给出专用贴图后替换。
     */
    public static final RegistryObject<Item> ATTACK_MODULE_EXPLOSION = REGISTRY.register("attack_module_explosion",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /**
     * 法术核心：药水。装配台展开环形排列的三个槽：实体部件（N）、强度部件（SE）、药水瓶（SW）；
     * 法术属性为水，法术台真实抽取的水属性环境会产出它；图标已采用用户自制 {@code attack_module_potion.png}。
     */
    public static final RegistryObject<Item> ATTACK_MODULE_POTION = REGISTRY.register("attack_module_potion",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // 2026-12-21 新增六个法术核心（图标均采用用户自制 32×32 浅紫核心盘系列，复制进运行时贴图目录）。
    /** 法术核心：暴风雪（冰）；装配台 N=施法位置、W=强度；以施法位置为中心的范围冰冻伤害。 */
    public static final RegistryObject<Item> ATTACK_MODULE_BLIZZARD = REGISTRY.register("attack_module_blizzard",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** 法术核心：障碍（地）；装配台 N=施法位置、W=强度；在空格放置临时土墙，强度×3 秒后破碎且无掉落。 */
    public static final RegistryObject<Item> ATTACK_MODULE_BARRIER = REGISTRY.register("attack_module_barrier",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** 法术核心：治疗（自然）；装配台 N=实体、SE=强度；为实体目标恢复强度×4 点生命值。 */
    public static final RegistryObject<Item> ATTACK_MODULE_HEAL = REGISTRY.register("attack_module_heal",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** 法术核心：闪电（电）；装配台仅 N=施法位置；在施法位置召唤原版闪电。 */
    public static final RegistryObject<Item> ATTACK_MODULE_LIGHTNING = REGISTRY.register("attack_module_lightning",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** 法术核心：飞行（风）；装配台 N=实体、SE=强度；给予玩家目标强度×30 秒的创造模式飞行。 */
    public static final RegistryObject<Item> ATTACK_MODULE_FLIGHT = REGISTRY.register("attack_module_flight",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** 法术核心：漂浮（风）；装配台 N=实体、SE=强度；给予实体目标漂浮，持续强度×5 秒、等级=强度。 */
    public static final RegistryObject<Item> ATTACK_MODULE_LEVITATION = REGISTRY.register("attack_module_levitation",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // 五个类别基础物品（每个类别一个物品/一张图标）。具体测试部件种类写在物品堆叠 NBT 的
    // PartId 中（见 SpellParts），由同一个基础物品承载多个参数变体；不同稀有度沿用同一贴图。
    // 无 NBT 的旧版物品按类别默认部件兼容：施法者 / 视线方向 / 1个 / 并列。
    /** 施法位置部件基础物品（对应火球/箭装配台正上方 N 槽，图标为四L准心；物品id沿用历史代码名）。 */
    public static final RegistryObject<Item> SPELL_MODULE_LAUNCH_POSITION = REGISTRY.register(
            "spell_module_launch_position", () -> new SpellPartItem(new Item.Properties()));

    /** 方向部件基础物品（对应火球装配台正右方 E 槽）。 */
    public static final RegistryObject<Item> SPELL_MODULE_LAUNCH_DIRECTION = REGISTRY.register(
            "spell_module_launch_direction", () -> new SpellPartItem(new Item.Properties()));

    /** 数量部件基础物品（对应火球装配台正下方 S 槽）。 */
    public static final RegistryObject<Item> SPELL_MODULE_COUNT = REGISTRY.register(
            "spell_module_count", () -> new SpellPartItem(new Item.Properties()));

    /** 排布方式部件基础物品（对应火球装配台正左方 W 槽）。 */
    public static final RegistryObject<Item> SPELL_MODULE_ARRANGEMENT = REGISTRY.register(
            "spell_module_arrangement", () -> new SpellPartItem(new Item.Properties()));

    /** 初速部件基础物品（箭矢装配台的初速槽；美术提供的三线图标 `spell_module_initial_velocity.png`）。 */
    public static final RegistryObject<Item> SPELL_MODULE_INITIAL_VELOCITY = REGISTRY.register(
            "spell_module_initial_velocity", () -> new SpellPartItem(new Item.Properties()));

    /** 强度部件基础物品（爆炸/药水核心的强度槽；美术提供的向上宽箭头图标 `spell_module_strength.png`）。 */
    public static final RegistryObject<Item> SPELL_MODULE_STRENGTH = REGISTRY.register(
            "spell_module_strength", () -> new SpellPartItem(new Item.Properties()));

    /** 实体部件基础物品（药水核心的实体槽；两个变体共用美术复用的十字图标 `spell_module_entity.png`）。 */
    public static final RegistryObject<Item> SPELL_MODULE_ENTITY = REGISTRY.register(
            "spell_module_entity", () -> new SpellPartItem(new Item.Properties()));

    /**
     * 调试棒：拿在手上对准法术台时显示其环境影响（各法术属性数值与概率、品质影响、倾向与来源明细）。
     * 图标使用原版烈焰棒材质（模型 layer0 指向 {@code minecraft:item/blaze_rod}）。
     */
    public static final RegistryObject<Item> DEBUG_STICK = REGISTRY.register("debug_stick",
            () -> new DebugStickItem(new Item.Properties().stacksTo(1)));

    /**
     * 完整法术（NBT 驱动）：同一个物品承载所有法术，{@code SpellId} 等数据写在物品堆叠 NBT 中；
     * 名称/提示按法术 ID 动态解析。当前已知法术是火球（{@code spells729:fireball}）与箭（{@code spells729:arrow}）。
     * 图标暂借原版火焰弹占位，待美术给出专用贴图后替换。
     */
    public static final RegistryObject<Item> SPELL = REGISTRY.register("spell",
            () -> new SpellItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}
