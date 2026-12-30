package com.scryhat.travel.neoforge;

import com.scryhat.travel.ElytraRules;
import com.scryhat.travel.ElytraRulesPayload;
import com.scryhat.travel.NetherPortals;
import com.scryhat.travel.PathCommand;
import com.scryhat.travel.Travel;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entrypoint: wires the common mod into NeoForge's event buses. */
@Mod(Travel.MOD_ID)
public final class TravelNeoForge {
	public TravelNeoForge(IEventBus modBus) {
		Travel.init();
		modBus.addListener((RegisterEvent event) -> event.register(Registries.GAME_RULE,
				helper -> {
					ElytraRules.register(helper::register);
					NetherPortals.register(helper::register);
				}));
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
				PathCommand.register(event.getDispatcher(), event.getBuildContext()));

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
