package com.scryhat.travelrestrictions.neoforge;

import com.scryhat.travelrestrictions.ElytraRules;
import com.scryhat.travelrestrictions.ElytraRulesPayload;
import com.scryhat.travelrestrictions.NetherPortals;
import com.scryhat.travelrestrictions.TravelRestrictions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entrypoint: wires the common mod into NeoForge's event buses. */
@Mod(TravelRestrictions.MOD_ID)
public final class TravelRestrictionsNeoForge {
	public TravelRestrictionsNeoForge(IEventBus modBus) {
		TravelRestrictions.init();
		modBus.addListener((RegisterEvent event) -> event.register(Registries.GAME_RULE,
				helper -> {
					ElytraRules.register(helper::register);
					NetherPortals.register(helper::register);
				}));

		// Optional, like on Fabric: a client or server without the mod can still connect.
		modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional()
				.playToClient(ElytraRulesPayload.TYPE, ElytraRulesPayload.CODEC));
		ElytraRules.setSender((player, payload) -> {
			if (player.connection.hasChannel(ElytraRulesPayload.TYPE)) {
				PacketDistributor.sendToPlayer(player, payload);
			}
		});
		NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				ElytraRules.sendTo(player);
			}
		});
	}
}
