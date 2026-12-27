package com.scryhat.travelrework.neoforge;

import com.scryhat.travelrework.ElytraRules;
import com.scryhat.travelrework.ElytraRulesPayload;
import com.scryhat.travelrework.NetherPortals;
import com.scryhat.travelrework.TravelRework;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entrypoint: wires the common mod into NeoForge's event buses. */
@Mod(TravelRework.MOD_ID)
public final class TravelReworkNeoForge {
	public TravelReworkNeoForge(IEventBus modBus) {
		TravelRework.init();
		modBus.addListener((RegisterEvent event) -> event.register(Registries.GAME_RULE,
				helper -> {
					BiConsumer<Identifier, GameRule<Boolean>> registry = (id, rule) -> {
						helper.register(id, rule);
						// So that worlds from before the mod was renamed keep their values.
						BuiltInRegistries.GAME_RULE.addAlias(TravelRework.oldId(id.getPath()), id);
					};
					ElytraRules.register(registry);
					NetherPortals.register(registry);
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
