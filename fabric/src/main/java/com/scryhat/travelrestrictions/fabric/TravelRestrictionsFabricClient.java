package com.scryhat.travelrestrictions.fabric;

import com.scryhat.travelrestrictions.ElytraRules;
import com.scryhat.travelrestrictions.ElytraRulesPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Fabric client entrypoint: receives the server's rules. */
public final class TravelRestrictionsFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(ElytraRulesPayload.TYPE,
				(payload, context) -> ElytraRules.setClientRules(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> ElytraRules.resetClientRules());
	}
}
