package com.spells729.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

/**
 * 法术箭矢：沿用原版 {@link Arrow} 的飞行、命中、伤害与拾取行为，只额外保证
 * 同一次施放产生的多支法术箭矢不会把彼此当作命中目标（会彼此穿过，不互相卡住/造成伤害）。
 * 未注册独立实体类型，沿用原版 {@code minecraft:arrow} 类型与渲染。
 */
public class SpellArrowEntity extends Arrow {
    public SpellArrowEntity(Level level, LivingEntity shooter) {
        super(level, shooter);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof SpellArrowEntity) {
            return false;
        }
        return super.canHitEntity(target);
    }
}
