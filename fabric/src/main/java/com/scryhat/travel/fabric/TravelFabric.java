package com.scryhat.travel.fabric;

import com.scryhat.travel.ElytraRules;
import com.scryhat.travel.ElytraRulesPayload;
import com.scryhat.travel.NetherPortals;
import com.scryhat.travel.PathCommand;
import com.scryhat.travel.Travel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.gamerules.GameRule;

/** Fabric entrypoint: wires the common mod into Fabric API's events. */
public final class TravelFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		Travel.init();
		ElytraRules.register(TravelFabric::register);
		NetherPortals.register(TravelFabric::register);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
				PathCommand.register(dispatcher, context));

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
	}
}
