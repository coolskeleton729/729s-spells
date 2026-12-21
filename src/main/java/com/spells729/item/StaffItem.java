package com.spells729.item;

import com.spells729.entity.SpellArrowEntity;
import com.spells729.entity.SpellBlizzardEntity;
import com.spells729.entity.SpellFireballEntity;
import com.spells729.registry.ModBlocks;
import com.spells729.spell.FlightSpell;
import com.spells729.spell.PotionSpell;
import com.spells729.spell.SpellData;
import com.spells729.spell.SpellParameters;
import com.spells729.spell.SpellParts;
import com.spells729.spell.Spells;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 法杖物品。法杖本身只提供能力；具体法术来自工作台合成时装配到 NBT
 * {@code InstalledSpell} 的完整法术数据（含所选参数部件 ID）。
 *
 * <p>当前可施放十种法术：火球、箭、爆炸、药水，以及 2026-12-21 新增的暴风雪（冰）、障碍（地）、
 * 治疗（自然）、闪电（电）、飞行（风）、漂浮（风）；每次施放冷却 10 tick，不消耗物品/资源。
 */
public class StaffItem extends Item {
    /** 一次施法的物品冷却（tick）。暂定值，便于后续调整。 */
    private static final int CAST_COOLDOWN_TICKS = 10;
    private static final double SPAWN_FORWARD_OFFSET = 0.5D;

    public StaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        SpellData data = Spells.getInstalledSpellData(stack);
        if (data == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.spells729.staff.no_spell"), true);
            }
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            if (Spells.FIREBALL.equals(data.spellPath())) {
                castFireball(serverLevel, player, data.parameters());
            } else if (Spells.ARROW.equals(data.spellPath())) {
                castArrows(serverLevel, player, data.parameters());
            } else if (Spells.EXPLOSION.equals(data.spellPath())) {
                castExplosion(serverLevel, player, data.parameters());
            } else if (Spells.POTION.equals(data.spellPath())) {
                castPotion(serverLevel, player, data.parameters());
            } else if (Spells.BLIZZARD.equals(data.spellPath())) {
                castBlizzard(serverLevel, player, data.parameters());
            } else if (Spells.BARRIER.equals(data.spellPath())) {
                castBarrier(serverLevel, player, data.parameters());
            } else if (Spells.HEAL.equals(data.spellPath())) {
                castHeal(serverLevel, player, data.parameters());
            } else if (Spells.LIGHTNING.equals(data.spellPath())) {
                castLightning(serverLevel, player, data.parameters());
            } else if (Spells.FLIGHT.equals(data.spellPath())) {
                castFlight(serverLevel, player, data.parameters());
            } else if (Spells.LEVITATION.equals(data.spellPath())) {
                castLevitation(serverLevel, player, data.parameters());
            } else {
                return InteractionResultHolder.pass(stack);
            }
            player.getCooldowns().addCooldown(this, CAST_COOLDOWN_TICKS);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    /** 基础火球法术：按四个参数部件求出若干发射向量并生成法术火球。 */
    private static void castFireball(ServerLevel level, Player player, SpellParameters parameters) {
        List<SpellParts.Launch> launches = SpellParts.resolveLaunches(parameters,
                new SpellParts.CastContext(level, player));
        int spawned = 0;
        for (SpellParts.Launch launch : launches) {
            Vec3 direction = launch.direction();
            if (direction.lengthSqr() < 1.0E-6D) {
                continue;
            }
            direction = direction.normalize();
            Vec3 spawn = launch.origin().add(direction.scale(SPAWN_FORWARD_OFFSET));
            SpellFireballEntity fireball = new SpellFireballEntity(level, player, direction);
            fireball.setPos(spawn.x, spawn.y - 0.1D, spawn.z);
            level.addFreshEntity(fireball);
            spawned++;
        }
        if (spawned > 0) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /** 基础箭矢法术：按位置/方向/数量/排布方式展开，并用初速部件决定每支箭的初速。 */
    private static void castArrows(ServerLevel level, Player player, SpellParameters parameters) {
        List<SpellParts.Launch> launches = SpellParts.resolveLaunches(parameters,
                new SpellParts.CastContext(level, player));
        float speed = (float) SpellParts.speedOf(parameters.speedId());
        int spawned = 0;
        for (SpellParts.Launch launch : launches) {
            Vec3 direction = launch.direction();
            if (direction.lengthSqr() < 1.0E-6D) {
                continue;
            }
            direction = direction.normalize();
            Vec3 spawn = launch.origin().add(direction.scale(SPAWN_FORWARD_OFFSET));
            SpellArrowEntity arrow = new SpellArrowEntity(level, player);
            arrow.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
            arrow.setPos(spawn.x, spawn.y - 0.1D, spawn.z);
            level.addFreshEntity(arrow);
            spawned++;
        }
        if (spawned > 0) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /**
     * 基础爆炸法术：施法位置部件决定引爆点（默认施法者眼部），强度部件决定爆炸威力
     * （= 2 × 强度等级）；默认有自伤（贴脸自炸），安全爆炸为后续规划。
     */
    private static void castExplosion(ServerLevel level, Player player, SpellParameters parameters) {
        int power = SpellParts.explosionPowerOf(parameters.strengthId());
        Vec3 origin = resolveCasterPosition(parameters, level, player);
        // 默认有自伤：不跳过任何实体（包括施法者）；爆炸中心在施法位置部件解析出的坐标。
        level.explode(player, origin.x, origin.y, origin.z, power, true,
                Level.ExplosionInteraction.MOB);
        level.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /**
     * 药水法术：按实体部件解析出受作用者（施法者 / 离施法者最近的实体，找不到则不生效并向施法者提示），
     * 把装配时固定下来的药水效果按强度公式施加到目标；瞬时效果在施法时立即结算。
     */
    private static void castPotion(ServerLevel level, Player player, SpellParameters parameters) {
        LivingEntity target = resolveEntityTarget(level, player, parameters);
        if (target == null) {
            return;
        }
        PotionSpell.apply(level, player, target, parameters);
    }

    /**
     * 暴风雪法术：在施法位置生成持续区域实体，持续 强度×5 秒；每 0.5 秒对范围内除施法者外的
     * 存活非旁观者实体造成 0.5+0.5×强度 点冰冻伤害，并把原版冰冻时间设为 140 使其减速。
     */
    private static void castBlizzard(ServerLevel level, Player player, SpellParameters parameters) {
        int strength = SpellParts.strengthLevelOf(parameters.strengthId());
        Vec3 origin = resolveCasterPosition(parameters, level, player);
        SpellBlizzardEntity blizzard = new SpellBlizzardEntity(level, origin, strength, player.getUUID());
        level.addFreshEntity(blizzard);
        level.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.POWDER_SNOW_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * 障碍法术：在施法位置放置一面 3 宽 × 3 高 × 1 厚的临时砂土墙（朝向垂直于施法者面向），
     * 只在空气方块处生成、不替换已有地形；持续 强度×3 秒后自动消失，任何形式破坏都不留掉落物。
     */
    private static void castBarrier(ServerLevel level, Player player, SpellParameters parameters) {
        int strength = SpellParts.strengthLevelOf(parameters.strengthId());
        Vec3 origin = resolveCasterPosition(parameters, level, player);
        BlockPos base = BlockPos.containing(origin);
        Direction side = player.getDirection().getClockWise();
        int lifetimeTicks = strength * 3 * 20;
        int placed = 0;
        for (int width = -1; width <= 1; width++) {
            for (int height = 0; height < 3; height++) {
                BlockPos pos = base.offset(side.getStepX() * width, height, side.getStepZ() * width);
                if (!level.isInWorldBounds(pos) || !level.isEmptyBlock(pos)) {
                    continue;
                }
                level.setBlock(pos, ModBlocks.BARRIER_WALL.get().defaultBlockState(), 3);
                level.scheduleTick(pos, ModBlocks.BARRIER_WALL.get(), lifetimeTicks);
                placed++;
            }
        }
        if (placed > 0) {
            level.playSound(null, origin.x, origin.y, origin.z,
                    SoundEvents.GRAVEL_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /** 治疗法术：为实体部件指定的目标恢复 强度×4 点生命值。 */
    private static void castHeal(ServerLevel level, Player player, SpellParameters parameters) {
        LivingEntity target = resolveEntityTarget(level, player, parameters);
        if (target == null) {
            return;
        }
        int strength = SpellParts.strengthLevelOf(parameters.strengthId());
        target.heal(strength * 4.0F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** 闪电法术：在施法位置召唤一次原版闪电（LightningBolt）。 */
    private static void castLightning(ServerLevel level, Player player, SpellParameters parameters) {
        Vec3 origin = resolveCasterPosition(parameters, level, player);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(origin.x, origin.y, origin.z, 0.0F, 0.0F);
            level.addFreshEntity(bolt);
        }
    }

    /**
     * 飞行法术：只对施法者本人（玩家）生效，授予 强度×30 秒的创造模式飞行（Allow Flying），
     * 不再需要实体部件；实现口径（直接设 mayfly）见 {@link FlightSpell}。
     */
    private static void castFlight(ServerLevel level, Player player, SpellParameters parameters) {
        int strength = SpellParts.strengthLevelOf(parameters.strengthId());
        FlightSpell.grant(player, strength * 30 * 20);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    /** 漂浮法术：给予实体部件指定的目标漂浮效果，持续 强度×5 秒，等级 = 强度（amplifier = 强度-1）。 */
    private static void castLevitation(ServerLevel level, Player player, SpellParameters parameters) {
        LivingEntity target = resolveEntityTarget(level, player, parameters);
        if (target == null) {
            return;
        }
        int strength = SpellParts.strengthLevelOf(parameters.strengthId());
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, strength * 5 * 20, strength - 1));
    }

    /** 解析实体部件目标；找不到有效目标时提示“没有有效目标”并返回 null。 */
    private static LivingEntity resolveEntityTarget(ServerLevel level, Player player, SpellParameters parameters) {
        LivingEntity target = SpellParts.resolveEntityTarget(parameters.entityId(),
                new SpellParts.CastContext(level, player));
        if (target == null || !target.isAlive()) {
            player.displayClientMessage(Component.translatable("message.spells729.staff.no_target"), true);
            return null;
        }
        return target;
    }

    /** 按施法位置部件解析出引爆点；缺省/未知取值回退为施法者眼部位置。 */
    private static Vec3 resolveCasterPosition(SpellParameters parameters, ServerLevel level, Player player) {
        SpellParts.PartDefinition definition =
                SpellParts.getDefinition(parameters.positionId());
        if (definition instanceof SpellParts.PositionDefinition positionDef) {
            return positionDef.handler().resolve(new SpellParts.CastContext(level, player));
        }
        return player.getEyePosition();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return Spells.getInstalledSpellData(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        SpellData data = Spells.getInstalledSpellData(stack);
        if (data != null) {
            tooltip.add(Component.translatable("tooltip.spells729.staff.installed",
                            Spells.displayName(data.spellPath()))
                    .withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
