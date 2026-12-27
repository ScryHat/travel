package com.scryhat.travel.neoforge;

import com.scryhat.travel.ElytraRules;
import com.scryhat.travel.ElytraRulesPayload;
import com.scryhat.travel.Travel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entrypoint: receives the server's rules. */
@Mod(value = Travel.MOD_ID, dist = Dist.CLIENT)
public final class TravelNeoForgeClient {
	public TravelNeoForgeClient(IEventBus modBus) {
		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> event.register(ElytraRulesPayload.TYPE,
				(payload, context) -> ElytraRules.setClientRules(payload)));
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ElytraRules.resetClientRules());
	}
}
