package com.spells729.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 法术火球使用的大火球：沿用原版 {@link LargeFireball} 的飞行、命中与爆炸（威力 1），
 * 但避免同一次施法产生的多个火球互相干扰：
 * <ul>
 *   <li>{@link #canHitEntity(Entity)}：不把任何 {@link SpellFireballEntity} 当作命中目标，
 *       因此并列/扇形/环形的火球可以正常穿过彼此，不会互相引爆或产生直接命中伤害；</li>
 *   <li>{@link #setDeltaMovement}：只接受自己在 {@link #tick()} 中写入的移动速度，
 *       忽略爆炸等外部来源的击退；因此相邻火球爆炸的冲击波不会把仍在飞行的其他法术火球弹飞。</li>
 * </ul>
 * 注意：本类不注册新的实体类型，而是沿用原版 {@code minecraft:fireball} 类型与渲染；
 * 若飞行途中存档并重载，剩余火球会以原版大火球恢复（仍可正常飞行/爆炸，但不再有同组隔离）。
 */
public class SpellFireballEntity extends LargeFireball {
    private static final int EXPLOSION_POWER = 1;
    private boolean updatingOwnMovement;

    public SpellFireballEntity(Level level, LivingEntity shooter, Vec3 direction) {
        super(level, shooter, direction.x, direction.y, direction.z, EXPLOSION_POWER);
    }

    @Override
    public void tick() {
        updatingOwnMovement = true;
        try {
            super.tick();
        } finally {
            updatingOwnMovement = false;
        }
    }

    @Override
    public void setDeltaMovement(Vec3 motion) {
        if (updatingOwnMovement) {
            super.setDeltaMovement(motion);
        }
    }

    @Override
    public void setDeltaMovement(double x, double y, double z) {
        if (updatingOwnMovement) {
            super.setDeltaMovement(x, y, z);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof SpellFireballEntity) {
            return false;
        }
        return super.canHitEntity(target);
    }
}
