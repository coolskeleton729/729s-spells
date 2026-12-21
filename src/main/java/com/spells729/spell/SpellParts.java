package com.spells729.spell;

import com.spells729.Spells729Mod;
import com.spells729.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 法术部件的注册表与求值逻辑（参考 Iron's Spells 的“注册 ID + 每堆叠数据”组织方式）。
 *
 * <p>每件测试用部件物品只注册一个基础物品/图标，具体部件种类写在物品堆叠 NBT 的
 * {@code PartId}（资源位置，如 {@code spells729:direction/nearest_entity}）与 {@code Schema} 中；
 * 名称按注册表定义和当前语言动态生成。没有 NBT 的旧版物品按默认定义解释，保持向后兼容。
 *
 * <p>七个类别各有独立处理器：位置解析出起点，方向基于起点解析出瞄准方向，数量提供整数，
 * 排布方式把起点/瞄准方向/数量展开为若干个 {@link Launch}（每个发射物的起点和方向），
 * 初速/强度提供数值档位，实体解析出法术作用的 {@link LivingEntity} 目标。
 * 目前只注册测试用定义（共 22 个变体）；未来新部件只需在此注册定义并扩展对应物品/NBT 表现。
 */
public final class SpellParts {
    public enum Category {
        POSITION("Position", "part.spells729.category.position"),
        DIRECTION("Direction", "part.spells729.category.direction"),
        COUNT("Count", "part.spells729.category.count"),
        ARRANGEMENT("Arrangement", "part.spells729.category.arrangement"),
        SPEED("Speed", "part.spells729.category.speed"),
        STRENGTH("Strength", "part.spells729.category.strength"),
        ENTITY("Entity", "part.spells729.category.entity");

        private final String nbtKey;
        private final String translationKey;

        Category(String nbtKey, String translationKey) {
            this.nbtKey = nbtKey;
            this.translationKey = translationKey;
        }

        public String nbtKey() {
            return nbtKey;
        }

        public Component displayName() {
            return Component.translatable(translationKey);
        }
    }

    public record CastContext(ServerLevel level, Player caster) {
    }

    /** 一次实际发射：起点（尚未加防自撞的前向偏移）与方向（单位向量）。 */
    public record Launch(Vec3 origin, Vec3 direction) {
    }

    @FunctionalInterface
    public interface PositionHandler {
        Vec3 resolve(CastContext context);
    }

    @FunctionalInterface
    public interface DirectionHandler {
        Vec3 resolve(CastContext context, Vec3 origin);
    }

    @FunctionalInterface
    public interface ArrangementHandler {
        List<Launch> arrange(CastContext context, Vec3 origin, Vec3 aimDirection, int count);
    }

    /** 实体部件：解析出法术作用的实体目标；找不到有效目标时返回 null。 */
    @FunctionalInterface
    public interface EntityHandler {
        LivingEntity resolve(CastContext context);
    }

    public interface PartDefinition {
        ResourceLocation id();

        Category category();

        Component valueName();

        default Component itemName() {
            return Component.translatable("part.spells729.item_name", category().displayName(), valueName());
        }
    }

    public record PositionDefinition(ResourceLocation id, Component valueName, PositionHandler handler)
            implements PartDefinition {
        @Override
        public Category category() {
            return Category.POSITION;
        }
    }

    public record DirectionDefinition(ResourceLocation id, Component valueName, DirectionHandler handler)
            implements PartDefinition {
        @Override
        public Category category() {
            return Category.DIRECTION;
        }
    }

    public record CountDefinition(ResourceLocation id, Component valueName, int count) implements PartDefinition {
        @Override
        public Category category() {
            return Category.COUNT;
        }
    }

    public record ArrangementDefinition(ResourceLocation id, Component valueName, ArrangementHandler handler)
            implements PartDefinition {
        @Override
        public Category category() {
            return Category.ARRANGEMENT;
        }
    }

    /** 初速部件：记录弹丸的初始速度（格/tick）。 */
    public record SpeedDefinition(ResourceLocation id, Component valueName, double speed) implements PartDefinition {
        @Override
        public Category category() {
            return Category.SPEED;
        }
    }

    /** 强度部件：决定法术效果强度（如爆炸威力）；爆炸威力 = 2 × 等级。 */
    public record StrengthDefinition(ResourceLocation id, Component valueName, int level) implements PartDefinition {
        @Override
        public Category category() {
            return Category.STRENGTH;
        }
    }

    /** 实体部件：指定法术作用的实体目标（药水核心的受作用者）。 */
    public record EntityDefinition(ResourceLocation id, Component valueName, EntityHandler handler)
            implements PartDefinition {
        @Override
        public Category category() {
            return Category.ENTITY;
        }
    }

    // ------------------------------------------------------------------
    // Part item NBT
    // ------------------------------------------------------------------

    public static final String TAG_PART_ID = "PartId";
    public static final String TAG_PART_SCHEMA = "Schema";
    public static final int PART_SCHEMA_VERSION = 1;

    // ------------------------------------------------------------------
    // Registered test definitions
    // ------------------------------------------------------------------

    public static final ResourceLocation POSITION_CASTER = partId("position/caster");
    public static final ResourceLocation POSITION_POINTER_BLOCK = partId("position/pointer_block");
    public static final ResourceLocation POSITION_NEAREST_ENTITY = partId("position/nearest_entity");
    public static final ResourceLocation DIRECTION_LOOK = partId("direction/look_direction");
    public static final ResourceLocation DIRECTION_NEAREST_ENTITY = partId("direction/nearest_entity");
    public static final ResourceLocation COUNT_ONE = partId("count/one");
    public static final ResourceLocation COUNT_THREE = partId("count/three");
    public static final ResourceLocation COUNT_FIVE = partId("count/five");
    public static final ResourceLocation COUNT_SEVEN = partId("count/seven");
    public static final ResourceLocation COUNT_NINE = partId("count/nine");
    public static final ResourceLocation ARRANGEMENT_PARALLEL = partId("arrangement/parallel");
    public static final ResourceLocation ARRANGEMENT_FAN = partId("arrangement/fan");
    public static final ResourceLocation ARRANGEMENT_RING = partId("arrangement/ring");
    /** 旧版名为“环形”的绕瞄准轴锥形排布；按用户确认保留为独立部件「圆圈」。 */
    public static final ResourceLocation ARRANGEMENT_CIRCLE = partId("arrangement/circle");
    public static final ResourceLocation SPEED_ONE = partId("speed/level_one");
    public static final ResourceLocation SPEED_TWO = partId("speed/level_two");
    public static final ResourceLocation STRENGTH_ONE = partId("strength/level_1");
    public static final ResourceLocation STRENGTH_TWO = partId("strength/level_2");
    public static final ResourceLocation STRENGTH_THREE = partId("strength/level_3");
    public static final ResourceLocation STRENGTH_FOUR = partId("strength/level_4");
    public static final ResourceLocation ENTITY_CASTER = partId("entity/caster");
    public static final ResourceLocation ENTITY_NEAREST = partId("entity/nearest_entity");

    /**
     * 当前火球的稳态巡航速度，作为箭矢「一级速度」的基准：
     * 原版大火球每 tick 以 (当前速度 + 方向*0.1) * 0.95 更新，稳态约 1.9 格/tick。
     */
    public static final double FIREBALL_CRUISE_SPEED = 1.9D;

    /** 原版大火球碰撞箱宽约 1.0 格；用 1.25 格间距避免同次施放的并列火球在生成时重叠。 */
    private static final double PARALLEL_SPACING = 1.25D;
    private static final double FAN_STEP_DEGREES = 15.0D;
    private static final double CIRCLE_TILT_DEGREES = 12.0D;
    private static final double NEAREST_ENTITY_RANGE = 32.0D;
    private static final Vec3 WORLD_UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final Map<ResourceLocation, PartDefinition> DEFINITIONS = new LinkedHashMap<>();

    static {
        register(new PositionDefinition(POSITION_CASTER, value("part.spells729.value.caster"), SpellParts::casterOrigin));
        register(new PositionDefinition(POSITION_POINTER_BLOCK, value("part.spells729.value.pointer_block"),
                SpellParts::pointerBlockOrigin));
        register(new PositionDefinition(POSITION_NEAREST_ENTITY, value("part.spells729.value.nearest_entity_position"),
                SpellParts::nearestEntityOrigin));
        register(new DirectionDefinition(DIRECTION_LOOK, value("part.spells729.value.look_direction"),
                (context, origin) -> context.caster().getLookAngle()));
        register(new DirectionDefinition(DIRECTION_NEAREST_ENTITY, value("part.spells729.value.nearest_entity"),
                SpellParts::nearestEntityDirection));
        register(new CountDefinition(COUNT_ONE, value("part.spells729.value.one"), 1));
        register(new CountDefinition(COUNT_THREE, value("part.spells729.value.three"), 3));
        register(new CountDefinition(COUNT_FIVE, value("part.spells729.value.five"), 5));
        register(new CountDefinition(COUNT_SEVEN, value("part.spells729.value.seven"), 7));
        register(new CountDefinition(COUNT_NINE, value("part.spells729.value.nine"), 9));
        register(new ArrangementDefinition(ARRANGEMENT_PARALLEL, value("part.spells729.value.parallel"),
                SpellParts::parallel));
        register(new ArrangementDefinition(ARRANGEMENT_FAN, value("part.spells729.value.fan"), SpellParts::fan));
        register(new ArrangementDefinition(ARRANGEMENT_RING, value("part.spells729.value.ring"), SpellParts::ring));
        register(new ArrangementDefinition(ARRANGEMENT_CIRCLE, value("part.spells729.value.circle"),
                SpellParts::circle));
        register(new SpeedDefinition(SPEED_ONE, value("part.spells729.value.speed_one"), FIREBALL_CRUISE_SPEED));
        register(new SpeedDefinition(SPEED_TWO, value("part.spells729.value.speed_two"),
                FIREBALL_CRUISE_SPEED * 2.0D));
        register(new StrengthDefinition(STRENGTH_ONE, value("part.spells729.value.strength_1"), 1));
        register(new StrengthDefinition(STRENGTH_TWO, value("part.spells729.value.strength_2"), 2));
        register(new StrengthDefinition(STRENGTH_THREE, value("part.spells729.value.strength_3"), 3));
        register(new StrengthDefinition(STRENGTH_FOUR, value("part.spells729.value.strength_4"), 4));
        register(new EntityDefinition(ENTITY_CASTER, value("part.spells729.value.caster"),
                context -> context.caster()));
        register(new EntityDefinition(ENTITY_NEAREST, value("part.spells729.value.nearest_target_entity"),
                SpellParts::nearestEntityTarget));
    }

    private SpellParts() {
    }

    private static ResourceLocation partId(String path) {
        return ResourceLocation.fromNamespaceAndPath(Spells729Mod.MOD_ID, path);
    }

    private static Component value(String translationKey) {
        return Component.translatable(translationKey);
    }

    private static void register(PartDefinition definition) {
        DEFINITIONS.put(definition.id(), definition);
    }

    public static List<PartDefinition> allDefinitions() {
        return List.copyOf(DEFINITIONS.values());
    }

    public static PartDefinition getDefinition(ResourceLocation id) {
        return id == null ? null : DEFINITIONS.get(id);
    }

    private static PartDefinition getOrFallback(Category category, ResourceLocation id) {
        PartDefinition definition = id == null ? null : DEFINITIONS.get(id);
        if (definition != null && definition.category() == category) {
            return definition;
        }
        return DEFINITIONS.get(defaultId(category));
    }

    public static ResourceLocation defaultId(Category category) {
        return switch (category) {
            case POSITION -> POSITION_CASTER;
            case DIRECTION -> DIRECTION_LOOK;
            case COUNT -> COUNT_ONE;
            case ARRANGEMENT -> ARRANGEMENT_PARALLEL;
            case SPEED -> SPEED_ONE;
            case STRENGTH -> STRENGTH_ONE;
            case ENTITY -> ENTITY_CASTER;
        };
    }

    /** 校验一个字符串资源位置是否属于该类别；无效则返回该类别默认 ID。 */
    public static ResourceLocation validateOrDefault(Category category, String raw) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        PartDefinition definition = id == null ? null : DEFINITIONS.get(id);
        if (definition == null || definition.category() != category) {
            return defaultId(category);
        }
        return id;
    }

    // ------------------------------------------------------------------
    // Base item <-> category
    // ------------------------------------------------------------------

    public static Category categoryForItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ModItems.SPELL_MODULE_LAUNCH_POSITION.get())) {
            return Category.POSITION;
        }
        if (stack.is(ModItems.SPELL_MODULE_LAUNCH_DIRECTION.get())) {
            return Category.DIRECTION;
        }
        if (stack.is(ModItems.SPELL_MODULE_COUNT.get())) {
            return Category.COUNT;
        }
        if (stack.is(ModItems.SPELL_MODULE_ARRANGEMENT.get())) {
            return Category.ARRANGEMENT;
        }
        if (stack.is(ModItems.SPELL_MODULE_INITIAL_VELOCITY.get())) {
            return Category.SPEED;
        }
        if (stack.is(ModItems.SPELL_MODULE_STRENGTH.get())) {
            return Category.STRENGTH;
        }
        if (stack.is(ModItems.SPELL_MODULE_ENTITY.get())) {
            return Category.ENTITY;
        }
        return null;
    }

    public static Item baseItem(Category category) {
        return switch (category) {
            case POSITION -> ModItems.SPELL_MODULE_LAUNCH_POSITION.get();
            case DIRECTION -> ModItems.SPELL_MODULE_LAUNCH_DIRECTION.get();
            case COUNT -> ModItems.SPELL_MODULE_COUNT.get();
            case ARRANGEMENT -> ModItems.SPELL_MODULE_ARRANGEMENT.get();
            case SPEED -> ModItems.SPELL_MODULE_INITIAL_VELOCITY.get();
            case STRENGTH -> ModItems.SPELL_MODULE_STRENGTH.get();
            case ENTITY -> ModItems.SPELL_MODULE_ENTITY.get();
        };
    }

    /**
     * @return 该部件物品堆叠携带的已注册部件 ID；不是部件物品或 NBT 无效返回 null。
     *         旧版无 NBT 的四件物品返回该物品类别的默认部件，保证老存档可用。
     */
    public static ResourceLocation getPartId(ItemStack stack) {
        Category category = categoryForItem(stack);
        if (category == null) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_PART_ID)) {
            return defaultId(category);
        }
        if (tag.getInt(TAG_PART_SCHEMA) != PART_SCHEMA_VERSION) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG_PART_ID));
        PartDefinition definition = getDefinition(id);
        if (definition == null || definition.category() != category) {
            return null;
        }
        return id;
    }

    public static PartDefinition getDefinition(ItemStack stack) {
        return getDefinition(getPartId(stack));
    }

    public static boolean isCategory(ItemStack stack, Category category) {
        PartDefinition definition = getDefinition(stack);
        return definition != null && definition.category() == category;
    }

    /** 创建一个指定已注册部件的测试用物品堆（写入 PartId + Schema）。 */
    public static ItemStack create(ResourceLocation id) {
        PartDefinition definition = getDefinition(id);
        if (definition == null) {
            throw new IllegalArgumentException("Unknown spell part: " + id);
        }
        ItemStack stack = new ItemStack(baseItem(definition.category()));
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_PART_ID, id.toString());
        tag.putInt(TAG_PART_SCHEMA, PART_SCHEMA_VERSION);
        return stack;
    }

    // ------------------------------------------------------------------
    // Parameter resolution / casting helpers
    // ------------------------------------------------------------------

    public static Component valueName(ResourceLocation id) {
        PartDefinition definition = getDefinition(id);
        return definition == null ? Component.empty() : definition.valueName();
    }

    /** @return 初速部件对应的弹丸初始速度（格/tick）；无效或非初速部件回退为一级速度。 */
    public static double speedOf(ResourceLocation speedId) {
        PartDefinition definition = speedId == null ? null : DEFINITIONS.get(speedId);
        if (definition instanceof SpeedDefinition speedDefinition) {
            return speedDefinition.speed();
        }
        PartDefinition fallback = DEFINITIONS.get(SPEED_ONE);
        return fallback instanceof SpeedDefinition speedDefinition
                ? speedDefinition.speed() : FIREBALL_CRUISE_SPEED;
    }

    /** @return 强度部件对应的等级（1–4）；无效或非强度部件回退为一级。 */
    public static int strengthLevelOf(ResourceLocation strengthId) {
        PartDefinition definition = strengthId == null ? null : DEFINITIONS.get(strengthId);
        if (definition instanceof StrengthDefinition strengthDefinition) {
            return strengthDefinition.level();
        }
        PartDefinition fallback = DEFINITIONS.get(STRENGTH_ONE);
        return fallback instanceof StrengthDefinition strengthDefinition ? strengthDefinition.level() : 1;
    }

    /** @return 强度部件对应的爆炸威力（= 2 × 等级）；无效或非强度部件回退为一级（威力 2）。 */
    public static int explosionPowerOf(ResourceLocation strengthId) {
        return 2 * strengthLevelOf(strengthId);
    }

    /**
     * 解析实体部件指定目标：施法者 = 施法者本人；离施法者最近的实体 = 以施法者为中心
     * 32 格范围内最近的存活、非旁观者实体（不含施法者本人，不做视线检测），找不到返回 null。
     * 无效或非实体部件回退为「施法者」。
     */
    public static LivingEntity resolveEntityTarget(ResourceLocation entityId, CastContext context) {
        PartDefinition definition = entityId == null ? null : DEFINITIONS.get(entityId);
        if (definition instanceof EntityDefinition entityDefinition) {
            return entityDefinition.handler().resolve(context);
        }
        return context.caster();
    }

    private static Vec3 casterOrigin(CastContext context) {
        return context.caster().getEyePosition();
    }

    /**
     * 指针指向方块位置：施法者视线方向上最远 32 格内最近的实体方块；取不到时回退为施法者眼部位置。
     */
    private static Vec3 pointerBlockOrigin(CastContext context) {
        Player caster = context.caster();
        Vec3 start = caster.getEyePosition();
        Vec3 end = start.add(caster.getLookAngle().scale(32.0D));
        var raytrace = caster.level().clip(new net.minecraft.world.level.ClipContext(
                start, end, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, caster));
        if (raytrace.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var blockPos = raytrace.getBlockPos();
            return new Vec3(blockPos.getX() + 0.5D, blockPos.getY() + 0.5D, blockPos.getZ() + 0.5D);
        }
        return caster.getEyePosition();
    }

    /**
     * 离玩家最近实体位置：以施法者为中心 32 格范围内最近的存活、非旁观者实体（不含施法者）
     * 的眼部位置；找不到时回退为施法者眼部位置。
     */
    private static Vec3 nearestEntityOrigin(CastContext context) {
        Player caster = context.caster();
        List<LivingEntity> candidates = context.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(NEAREST_ENTITY_RANGE),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator());
        LivingEntity nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double distance = candidate.distanceToSqr(caster);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = candidate;
            }
        }
        if (nearest != null) {
            return nearest.getEyePosition();
        }
        return caster.getEyePosition();
    }

    /**
     * 实体部件的「离施法者最近的实体」：以施法者为中心最远 32 格内最近的存活、非旁观者实体，
     * 排除施法者本人，不做视线检测；找不到返回 null。
     */
    private static LivingEntity nearestEntityTarget(CastContext context) {
        Player caster = context.caster();
        double maxDistanceSqr = NEAREST_ENTITY_RANGE * NEAREST_ENTITY_RANGE;
        List<LivingEntity> candidates = context.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(NEAREST_ENTITY_RANGE),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceToSqr(caster) <= maxDistanceSqr);
        LivingEntity nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double distance = candidate.distanceToSqr(caster);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    /**
     * 最近的实体：以施法者为球心 32 格半径内最近的存活、非旁观者实体（不含施法者），
     * 从位置部件给出的起点指向其眼部。找不到有效实体时退回施法者视线方向。
     */
    private static Vec3 nearestEntityDirection(CastContext context, Vec3 origin) {
        Player caster = context.caster();
        List<LivingEntity> candidates = context.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(NEAREST_ENTITY_RANGE),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator());
        LivingEntity nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double distance = candidate.distanceToSqr(caster);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = candidate;
            }
        }
        if (nearest != null) {
            Vec3 direction = nearest.getEyePosition().subtract(origin);
            if (direction.lengthSqr() > 1.0E-6D) {
                return direction.normalize();
            }
        }
        return caster.getLookAngle();
    }

    private static Vec3 perpendicularRight(Vec3 aimDirection) {
        Vec3 right = aimDirection.cross(WORLD_UP);
        if (right.lengthSqr() < 1.0E-6D) {
            return new Vec3(1.0D, 0.0D, 0.0D);
        }
        return right.normalize();
    }

    private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 unitAxis, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return vector.scale(cos)
                .add(unitAxis.cross(vector).scale(sin))
                .add(unitAxis.scale(unitAxis.dot(vector) * (1.0D - cos)));
    }

    /** 并列：方向全部相同，在垂直于瞄准方向的水平方向按 1.25 格间距居中排开。 */
    private static List<Launch> parallel(CastContext context, Vec3 origin, Vec3 aimDirection, int count) {
        Vec3 aim = aimDirection.normalize();
        Vec3 right = perpendicularRight(aim);
        double center = (count - 1) / 2.0D;
        List<Launch> launches = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double offset = (i - center) * PARALLEL_SPACING;
            launches.add(new Launch(origin.add(right.scale(offset)), aim));
        }
        return launches;
    }

    /**
     * 扇形：同一原点，方向绕世界竖直轴均匀展开，每多一颗间隔 15°，围绕瞄准方向对称。
     * 瞄准方向接近正上/正下时改绕 X 轴展开，避免退化。
     */
    private static List<Launch> fan(CastContext context, Vec3 origin, Vec3 aimDirection, int count) {
        Vec3 aim = aimDirection.normalize();
        if (count <= 1) {
            return List.of(new Launch(origin, aim));
        }
        Vec3 axis = Math.abs(aim.dot(WORLD_UP)) > 0.999D ? new Vec3(1.0D, 0.0D, 0.0D) : WORLD_UP;
        double step = Math.toRadians(FAN_STEP_DEGREES);
        double start = -(count - 1) / 2.0D * step;
        List<Launch> launches = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Vec3 direction = rotateAroundAxis(aim, axis, start + i * step).normalize();
            launches.add(new Launch(origin, direction));
        }
        return launches;
    }

    /** 取向量在水平面上的单位投影；没有水平分量（正上/正下）返回 null。 */
    private static Vec3 horizontalUnit(Vec3 direction) {
        double horizontalLength = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        if (horizontalLength < 1.0E-6D) {
            return null;
        }
        return new Vec3(direction.x / horizontalLength, 0.0D, direction.z / horizontalLength);
    }

    /**
     * 环形（用户 2026-12-19 澄清后的语义）：所有发射物位于同一水平面，
     * 以 {@code origin}（位置部件给出的起点；当前唯一位置部件“施法者”是施法者眼部，
     * 所以水平圆心就是施法者的 x/z）为圆心，在水平面内朝周围 N 个等角方向发射；
     * 其中 i=0 的那一发水平指向方向部件指定的方向（忽略其俯仰分量）。
     * 若方向部件给出的方向没有水平分量（正上/正下），基准方向回退为施法者视线方向的水平投影；
     * 两者都没有水平分量时回退为世界 +Z 的水平方向。数量为 1 时只向基准方向发 1 颗。
     */
    private static List<Launch> ring(CastContext context, Vec3 origin, Vec3 aimDirection, int count) {
        Vec3 baseDirection = horizontalUnit(aimDirection);
        if (baseDirection == null) {
            baseDirection = horizontalUnit(context.caster().getLookAngle());
        }
        if (baseDirection == null) {
            baseDirection = new Vec3(0.0D, 0.0D, 1.0D);
        }
        double baseAngle = Math.atan2(baseDirection.z, baseDirection.x);
        List<Launch> launches = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angle = baseAngle + Math.PI * 2.0D * i / count;
            Vec3 direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            launches.add(new Launch(origin, direction));
        }
        return launches;
    }

    /**
     * 圆圈（用户 2026-12-19 新说明）：总数 count = 1 颗中心直射 + (count - 1) 颗沿原来的方式
     * 围绕它：中心那一颗沿瞄准方向直射；其余方向围绕瞄准轴等角分布并相对瞄准轴倾斜 12°。
     * 数量为 1 时只有中心直射 1 颗；数量为 2 时是中心 1 颗 + 周围 1 颗。
     */
    private static List<Launch> circle(CastContext context, Vec3 origin, Vec3 aimDirection, int count) {
        Vec3 aim = aimDirection.normalize();
        if (count <= 0) {
            return List.of();
        }
        List<Launch> launches = new ArrayList<>(count);
        // 圆圈中心：沿瞄准方向正前方直射的一颗。
        launches.add(new Launch(origin, aim));
        int surroundingCount = count - 1;
        if (surroundingCount <= 0) {
            return launches;
        }
        if (surroundingCount == 1) {
            // 原环绕方式的数量为 1 时没有“绕一圈”的方向定义；这里仍放在圆形轨道上（倾斜 12°），
            // 与数量为 2 时“中心 1 颗 + 周围 1 颗”的语义一致。
            Vec3 right = perpendicularRight(aim);
            if (right.lengthSqr() < 1.0E-6D) {
                return launches;
            }
            double tilt = Math.toRadians(CIRCLE_TILT_DEGREES);
            Vec3 direction = aim.scale(Math.cos(tilt)).add(right.scale(Math.sin(tilt))).normalize();
            launches.add(new Launch(origin, direction));
            return launches;
        }
        Vec3 right = perpendicularRight(aim);
        Vec3 up = right.cross(aim);
        if (up.lengthSqr() < 1.0E-6D) {
            return launches;
        }
        up = up.normalize();
        double tilt = Math.toRadians(CIRCLE_TILT_DEGREES);
        double cosTilt = Math.cos(tilt);
        double sinTilt = Math.sin(tilt);
        for (int i = 0; i < surroundingCount; i++) {
            double angle = Math.PI * 2.0D * i / surroundingCount;
            Vec3 radial = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 direction = aim.scale(cosTilt).add(radial.scale(sinTilt)).normalize();
            launches.add(new Launch(origin, direction));
        }
        return launches;
    }

    /** 按法术参数与施法者运行时状态计算出全部发射物的起点/方向（已做安全回退）。 */
    public static List<Launch> resolveLaunches(SpellParameters parameters, CastContext context) {
        PartDefinition position = getOrFallback(Category.POSITION, parameters.positionId());
        PartDefinition direction = getOrFallback(Category.DIRECTION, parameters.directionId());
        PartDefinition countDef = getOrFallback(Category.COUNT, parameters.countId());
        PartDefinition arrangement = getOrFallback(Category.ARRANGEMENT, parameters.arrangementId());
        if (!(position instanceof PositionDefinition positionDef)
                || !(direction instanceof DirectionDefinition directionDef)
                || !(countDef instanceof CountDefinition countDefinition)
                || !(arrangement instanceof ArrangementDefinition arrangementDef)) {
            return List.of();
        }
        Vec3 origin = positionDef.handler().resolve(context);
        Vec3 aim = directionDef.handler().resolve(context, origin);
        if (aim.lengthSqr() < 1.0E-6D) {
            aim = context.caster().getLookAngle();
        }
        if (aim.lengthSqr() < 1.0E-6D) {
            return List.of();
        }
        aim = aim.normalize();
        int count = countDefinition.count();
        if (count <= 0) {
            return List.of();
        }
        return arrangementDef.handler().arrange(context, origin, aim, count);
    }
}
