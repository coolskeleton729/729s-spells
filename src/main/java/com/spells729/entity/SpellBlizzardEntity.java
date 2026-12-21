package com.spells729.entity;

import com.spells729.registry.ModEntities;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 暴风雪法术的持续区域实体（不可见、无碰撞、不受伤）。
 *
 * <p>规则（2026-12-21 用户确认）：以施放点为中心，范围按 X×Y×Z =（3+强度×2）×（3+强度×2）×（1+强度×2）；
 * 持续 强度×5 秒；每 0.5 秒对范围内除施法者外的存活非旁观者实体造成
 * 0.5+0.5×强度 点冰冻伤害，并持续将原版冰冻时间设为 140 使其减速。
 */
public class SpellBlizzardEntity extends Entity {
    /** 伤害与粒子脉冲间隔：0.5 秒。 */
    public static final int PULSE_INTERVAL_TICKS = 10;
    /** 粒子发射间隔：每 2 tick 补一次，提高暴风雪区域的可见密度（不改变伤害频率）。 */
    public static final int PARTICLE_INTERVAL_TICKS = 2;
    /** 原版冰冻时间阈值：设为 140 时实体进入完全冰冻并减速。 */
    public static final int FROZEN_TICKS = 140;
    public static final int DURATION_SECONDS_PER_STRENGTH = 5;
    public static final int TICKS_PER_SECOND = 20;

    private static final String TAG_STRENGTH = "Strength";
    private static final String TAG_AGE = "Age";
    private static final String TAG_OWNER = "Owner";

    private int strength = 1;
    private int age;
    private UUID owner;

    public SpellBlizzardEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public SpellBlizzardEntity(Level level, Vec3 center, int strength, UUID owner) {
        this(ModEntities.BLIZZARD.get(), level);
        this.setPos(center.x, center.y, center.z);
        this.strength = Math.max(1, strength);
        this.owner = owner;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int durationTicks = strength * DURATION_SECONDS_PER_STRENGTH * TICKS_PER_SECOND;
        boolean pulse = age % PULSE_INTERVAL_TICKS == 0;
        float damage = 0.5F + 0.5F * strength;
        List<LivingEntity> targets = findTargets(serverLevel);
        for (LivingEntity target : targets) {
            // 每次结算刷新原版冰冻时间，使范围内目标持续处于冰冻减速状态。
            target.setTicksFrozen(FROZEN_TICKS);
            if (pulse) {
                target.hurt(serverLevel.damageSources().freeze(), damage);
            }
        }
        if (age % PARTICLE_INTERVAL_TICKS == 0) {
            int particleCount = 18 + strength * 6;
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(),
                    particleCount, areaX() * 0.35D, areaY() * 0.3D, areaZ() * 0.35D, 0.01D);
        }
        age++;
        if (age >= durationTicks) {
            discard();
        }
    }

    private List<LivingEntity> findTargets(ServerLevel level) {
        AABB box = AABB.ofSize(position(), areaX(), areaY(), areaZ());
        return level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !entity.isSpectator()
                        && (owner == null || !owner.equals(entity.getUUID())));
    }

    private double areaX() {
        return 3.0D + strength * 2.0D;
    }

    private double areaY() {
        return 3.0D + strength * 2.0D;
    }

    private double areaZ() {
        return 1.0D + strength * 2.0D;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        strength = Math.max(1, tag.getInt(TAG_STRENGTH));
        age = tag.getInt(TAG_AGE);
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt(TAG_STRENGTH, strength);
        tag.putInt(TAG_AGE, age);
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }
}
