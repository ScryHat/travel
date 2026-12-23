package com.scryhat.travelrestrictions.fabric;

import com.scryhat.travelrestrictions.ElytraRules;
import com.scryhat.travelrestrictions.ElytraRulesPayload;
import com.scryhat.travelrestrictions.NetherPortals;
import com.scryhat.travelrestrictions.TravelRestrictions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Fabric entrypoint: wires the common mod into Fabric API's events. */
public final class TravelRestrictionsFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		TravelRestrictions.init();
		ElytraRules.register((id, rule) -> Registry.register(BuiltInRegistries.GAME_RULE, id, rule));
		NetherPortals.register((id, rule) -> Registry.register(BuiltInRegistries.GAME_RULE, id, rule));

		PayloadTypeRegistry.clientboundPlay().register(ElytraRulesPayload.TYPE, ElytraRulesPayload.CODEC);
		ElytraRules.setSender((player, payload) -> {
			if (ServerPlayNetworking.canSend(player, ElytraRulesPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((listener, packets, server) -> ElytraRules.sendTo(listener.player));
	}
}
