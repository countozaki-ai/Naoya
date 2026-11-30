package com.example.frames24;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * "24 Frames" - fan-made take on Projection Sorcery (Naoya Zenin, JJK).
 *  - G toggles the technique.
 *  - While active you move at 24 "frames" per cycle (shown on the action bar),
 *    get a big speed boost and leave afterimages.
 *  - Anything you hit is frozen for 24 ticks (a "frame lock").
 *  - It costs hunger and has a cooldown so it can't be spammed.
 */
public class FrameHandler {
    private static final int FRAMES = 24;
    private static final int COOLDOWN_TICKS = 100;
    private static final int MIN_FOOD = 6;

    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN_UNTIL = new HashMap<>();

    public static void toggle(ServerPlayer p) {
        if (ACTIVE.containsKey(p.getUUID())) {
            deactivate(p);
            return;
        }
        long now = p.level().getGameTime();
        Long until = COOLDOWN_UNTIL.get(p.getUUID());
        if (until != null && now < until) {
            p.displayClientMessage(Component.literal("Cursed energy still recovering..."), true);
            return;
        }
        if (p.getFoodData().getFoodLevel() <= MIN_FOOD) {
            p.displayClientMessage(Component.literal("Too hungry to use Projection Sorcery."), true);
            return;
        }
        ACTIVE.put(p.getUUID(), 0);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 2.0f);
        p.displayClientMessage(Component.literal("Projection Sorcery: 24 frames per second"), true);
    }

    private static void deactivate(ServerPlayer p) {
        ACTIVE.remove(p.getUUID());
        COOLDOWN_UNTIL.put(p.getUUID(), p.level().getGameTime() + COOLDOWN_TICKS);
        p.removeEffect(MobEffects.MOVEMENT_SPEED);
        p.removeEffect(MobEffects.DIG_SPEED);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.5f);
        p.displayClientMessage(Component.literal("Technique ended"), true);
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Integer current = ACTIVE.get(p.getUUID());
        if (current == null) return;

        if (!p.isAlive() || p.isSpectator() || p.getFoodData().getFoodLevel() <= MIN_FOOD) {
            deactivate(p);
            return;
        }

        int frame = current % FRAMES + 1;
        ACTIVE.put(p.getUUID(), frame);

        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 5, 4, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 5, 2, false, false, false));

        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 3, 0.25, 0.5, 0.25, 0.0);

        if (frame == FRAMES) {
            p.causeFoodExhaustion(1.0f);
            level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.5f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 20, 0.5, 0.6, 0.5, 0.1);
        }
        p.displayClientMessage(Component.literal("24 FPS  |  FRAME " + frame + "/" + FRAMES), true);
    }

    @SubscribeEvent
    public void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        if (!ACTIVE.containsKey(attacker.getUUID())) return;
        LivingEntity victim = event.getEntity();
        if (victim == attacker) return;

        // Frame lock: freeze the target for 24 ticks
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FRAMES, 9, false, true));
        victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, FRAMES, 4, false, false));
        victim.setDeltaMovement(Vec3.ZERO);
        victim.hurtMarked = true;
        if (victim.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.0, victim.getZ(), 15, 0.4, 0.5, 0.4, 0.2);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
        COOLDOWN_UNTIL.remove(event.getEntity().getUUID());
    }
}
