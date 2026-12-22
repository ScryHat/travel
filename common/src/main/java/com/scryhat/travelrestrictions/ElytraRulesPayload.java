package com.scryhat.travelrestrictions;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.gamerules.GameRules;

/** The values of the {@link ElytraRules}, sent from server to client. True means allowed. */
public record ElytraRulesPayload(boolean rockets, boolean riptide, boolean windCharges)
		implements CustomPacketPayload {
	public static final Type<ElytraRulesPayload> TYPE = new Type<>(TravelRestrictions.id("elytra_rules"));

	public static final StreamCodec<FriendlyByteBuf, ElytraRulesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, ElytraRulesPayload::rockets,
			ByteBufCodecs.BOOL, ElytraRulesPayload::riptide,
			ByteBufCodecs.BOOL, ElytraRulesPayload::windCharges,
			ElytraRulesPayload::new);

	public static final ElytraRulesPayload UNRESTRICTED = new ElytraRulesPayload(true, true, true);

	static ElytraRulesPayload of(GameRules rules) {
		return new ElytraRulesPayload(rules.get(ElytraRules.ROCKETS), rules.get(ElytraRules.RIPTIDE),
				rules.get(ElytraRules.WIND_CHARGES));
	}

	@Override
	public Type<ElytraRulesPayload> type() {
		return TYPE;
	}
}
