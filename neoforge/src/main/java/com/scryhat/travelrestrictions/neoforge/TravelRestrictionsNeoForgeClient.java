package com.scryhat.travelrestrictions.neoforge;

import com.scryhat.travelrestrictions.ElytraRules;
import com.scryhat.travelrestrictions.ElytraRulesPayload;
import com.scryhat.travelrestrictions.TravelRestrictions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entrypoint: receives the server's rules. */
@Mod(value = TravelRestrictions.MOD_ID, dist = Dist.CLIENT)
public final class TravelRestrictionsNeoForgeClient {
	public TravelRestrictionsNeoForgeClient(IEventBus modBus) {
		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> event.register(ElytraRulesPayload.TYPE,
				(payload, context) -> ElytraRules.setClientRules(payload)));
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ElytraRules.resetClientRules());
	}
}
