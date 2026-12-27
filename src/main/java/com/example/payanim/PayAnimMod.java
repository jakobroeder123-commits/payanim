package com.example.payanim;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.ResourceLocation;

public class PayAnimMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String s = message.getString();
            var p = AmountParser.parse(s);
            if (p != null) { PayOverlay.start(p); return; }
            int shards = ShardOverlay.parse(s);
            if (shards > 0) ShardOverlay.start(shards);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
            ResourceLocation.fromNamespaceAndPath("payanim", "pay"), PayOverlay::render);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
            ResourceLocation.fromNamespaceAndPath("payanim", "shard"), ShardOverlay::render);
    }
}
