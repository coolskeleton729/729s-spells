package com.spells729.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 法术核心：飞行（风）的临时创造模式飞行效果。
 *
 * <p>设计文档把实现口径列为待定（直接设 {@code Allow Flying} 还是给原版飞行状态效果）；
 * 现行暂定实现：对玩家目标把 {@code abilities.mayfly} 设为 true（允许双击跳跃/自由悬浮），
 * 到期后在玩家 tick 事件中恢复原来的 mayfly 状态（若期间玩家处于创造/旁观则保持可飞）。
 * 到期时间与原始 mayfly 状态写入玩家持久化 NBT，下线/重登后仍能按时恢复。
 * 非玩家实体没有创造模式飞行能力，当前不生效（待后续口径确认）。
 */
public final class FlightSpell {
    private static final String TAG_FLIGHT = "Spells729Flight";
    private static final String TAG_EXPIRE = "Expire";
    private static final String TAG_HAD_MAYFLY = "HadMayfly";

    private FlightSpell() {
    }

    /** 给予玩家持续 {@code durationTicks} tick 的创造模式飞行；重复施放时刷新到期时间但保留最初 mayfly 状态。 */
    public static void grant(Player player, int durationTicks) {
        CompoundTag data = player.getPersistentData();
        CompoundTag flight;
        if (data.contains(TAG_FLIGHT, Tag.TAG_COMPOUND)) {
            flight = data.getCompound(TAG_FLIGHT);
        } else {
            flight = new CompoundTag();
            flight.putBoolean(TAG_HAD_MAYFLY, player.getAbilities().mayfly);
        }
        flight.putLong(TAG_EXPIRE, player.level().getGameTime() + durationTicks);
        data.put(TAG_FLIGHT, flight);
        player.getAbilities().mayfly = true;
        player.onUpdateAbilities();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_FLIGHT, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag flight = data.getCompound(TAG_FLIGHT);
        if (player.level().getGameTime() < flight.getLong(TAG_EXPIRE)) {
            return;
        }
        boolean hadMayfly = flight.getBoolean(TAG_HAD_MAYFLY);
        boolean creative = player.isCreative() || player.isSpectator();
        boolean mayfly = hadMayfly || creative;
        data.remove(TAG_FLIGHT);
        if (player.getAbilities().mayfly != mayfly) {
            player.getAbilities().mayfly = mayfly;
            if (!mayfly) {
                player.getAbilities().flying = false;
            }
            player.onUpdateAbilities();
        }
    }
}
