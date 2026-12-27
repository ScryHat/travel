package com.scryhat.travel.fabric;

import com.scryhat.travel.ElytraRules;
import com.scryhat.travel.ElytraRulesPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Fabric client entrypoint: receives the server's rules. */
public final class TravelFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ElytraRulesPayload.TYPE,
				(payload, context) -> ElytraRules.setClientRules(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ElytraRules.resetClientRules());
	}
}
