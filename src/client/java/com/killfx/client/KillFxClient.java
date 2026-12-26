package com.killfx.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class KillFxClient implements ClientModInitializer {
    private final Map<LivingEntity, Integer> hits = new HashMap<>();
    private final Set<LivingEntity> counted = new HashSet<>();
    private int tick;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("killfx", "animation"),
                KillAnimation::render);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity target) {
                hits.put(target, tick);
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        tick++;
        if (mc.level == null || mc.player == null) {
            hits.clear();
            counted.clear();
            return;
        }

        // Remember who you damaged (sword, bow, crystal)
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && living != mc.player) {
                var source = living.getLastDamageSource();
                if (source != null && source.getEntity() == mc.player) {
                    hits.put(living, tick);
                }
            }
        }

        counted.removeIf(e -> e.isRemoved() || !e.isDeadOrDying());

        // A kill: someone you hurt in the last 5 seconds is now dead
        hits.entrySet().removeIf(entry -> {
            LivingEntity target = entry.getKey();
            if (target.isDeadOrDying()) {
                if (counted.add(target)) KillAnimation.start();
                return true;
            }
            return target.isRemoved() || tick - entry.getValue() > 100;
        });
    }
}
