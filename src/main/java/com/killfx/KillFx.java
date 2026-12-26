package com.killfx;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class KillFx implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(KillPayload.TYPE, KillPayload.CODEC);

        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            // For player kills only, also require: victim instanceof ServerPlayer
            if (source.getEntity() instanceof ServerPlayer killer
                    && killer != victim
                    && ServerPlayNetworking.canSend(killer, KillPayload.TYPE)) {
                ServerPlayNetworking.send(killer, KillPayload.INSTANCE);
            }
        });
    }
}
