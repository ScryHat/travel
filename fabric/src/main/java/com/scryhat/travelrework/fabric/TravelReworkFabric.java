package com.scryhat.travelrework.fabric;

import com.scryhat.travelrework.ElytraRules;
import com.scryhat.travelrework.ElytraRulesPayload;
import com.scryhat.travelrework.NetherPortals;
import com.scryhat.travelrework.TravelRework;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.gamerules.GameRule;

/** Fabric entrypoint: wires the common mod into Fabric API's events. */
public final class TravelReworkFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		TravelRework.init();
		ElytraRules.register(TravelReworkFabric::register);
		NetherPortals.register(TravelReworkFabric::register);

		PayloadTypeRegistry.clientboundPlay().register(ElytraRulesPayload.TYPE, ElytraRulesPayload.CODEC);
		ElytraRules.setSender((player, payload) -> {
			if (ServerPlayNetworking.canSend(player, ElytraRulesPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((listener, packets, server) -> ElytraRules.sendTo(listener.player));
	}

	private static void register(Identifier id, GameRule<Boolean> rule) {
		Registry.register(BuiltInRegistries.GAME_RULE, id, rule);
		// So that worlds from before the mod was renamed keep their values.
		BuiltInRegistries.GAME_RULE.addAlias(TravelRework.oldId(id.getPath()), id);
	}
}
