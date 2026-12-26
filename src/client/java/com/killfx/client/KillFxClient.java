package com.killfx.client;

import com.killfx.KillPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

public class KillFxClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(KillPayload.TYPE,
                (payload, context) -> KillAnimation.start());
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("killfx", "animation"),
                KillAnimation::render);
    }
}
