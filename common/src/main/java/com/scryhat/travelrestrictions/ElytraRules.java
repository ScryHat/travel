package com.scryhat.travelrestrictions;

import com.mojang.serialization.Codec;
import java.util.function.BiConsumer;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/**
 * The game rules for what may speed up Elytra flight; true means allowed.
 * Vanilla doesn't tell clients about game rules, but riptide moves the player on the client, so the server
 * sends them the values when they join and whenever one changes.
 */
public final class ElytraRules {
	/** Firework rockets boost a gliding player. */
	public static final GameRule<Boolean> ROCKETS = rule(false);
	/** Riptide works while wearing an Elytra. Not just while gliding: closing it for a moment would get around that. */
	public static final GameRule<Boolean> RIPTIDE = rule(true);
	/** Wind charges can be thrown while gliding. */
	public static final GameRule<Boolean> WIND_CHARGES = rule(true);

	/** What the server told this client. A server without the mod sends nothing and restricts nothing. */
	private static volatile ElytraRulesPayload clientRules = ElytraRulesPayload.UNRESTRICTED;

	private static BiConsumer<ServerPlayer, ElytraRulesPayload> sender = (player, payload) -> { };

	private ElytraRules() {
	}

	private static GameRule<Boolean> rule(boolean defaultValue) {
		return new GameRule<>(GameRuleCategory.PLAYER, GameRuleType.BOOL, BooleanArgument.INSTANCE,
				GameRuleTypeVisitor::visitBoolean, Codec.BOOL, value -> value ? 1 : 0, defaultValue,
				FeatureFlagSet.of());
	}

	/** Each loader calls this when its game rule registry is open. */
	public static void register(BiConsumer<Identifier, GameRule<Boolean>> registry) {
		registry.accept(TravelRestrictions.id("elytra_rockets"), ROCKETS);
		registry.accept(TravelRestrictions.id("elytra_riptide"), RIPTIDE);
		registry.accept(TravelRestrictions.id("elytra_wind_charges"), WIND_CHARGES);
	}

	/** How this loader sends the payload to a player. It must skip players whose client lacks the mod. */
	public static void setSender(BiConsumer<ServerPlayer, ElytraRulesPayload> loaderSender) {
		sender = loaderSender;
	}

	public static boolean blocksRocket(Level level, Player player) {
		return player.isFallFlying() && !current(level).rockets();
	}

	public static boolean blocksRiptide(Level level, LivingEntity entity) {
		return !current(level).riptide() && wearsElytra(entity);
	}

	public static boolean blocksWindCharge(Level level, Player player) {
		return player.isFallFlying() && !current(level).windCharges();
	}

	public static void sendTo(ServerPlayer player) {
		sender.accept(player, current(player.level()));
	}

	/** Called when any game rule changes. */
	public static void onRuleChanged(MinecraftServer server, GameRule<?> rule) {
		if (rule == ROCKETS || rule == RIPTIDE || rule == WIND_CHARGES) {
			server.getPlayerList().getPlayers().forEach(ElytraRules::sendTo);
		}
	}

	public static void setClientRules(ElytraRulesPayload rules) {
		clientRules = rules;
	}

	/** On disconnect, so one server's rules don't carry over to the next. */
	public static void resetClientRules() {
		clientRules = ElytraRulesPayload.UNRESTRICTED;
	}

	private static ElytraRulesPayload current(Level level) {
		return level instanceof ServerLevel server ? ElytraRulesPayload.of(server.getGameRules()) : clientRules;
	}

	private static boolean wearsElytra(LivingEntity entity) {
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (LivingEntity.canGlideUsing(entity.getItemBySlot(slot), slot)) {
				return true;
			}
		}
		return false;
	}
}
