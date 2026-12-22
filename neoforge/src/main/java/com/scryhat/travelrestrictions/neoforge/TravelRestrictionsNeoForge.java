package com.scryhat.travelrestrictions.neoforge;

import com.scryhat.travelrestrictions.TravelRestrictions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** NeoForge entrypoint: wires the common mod into NeoForge's event buses. */
@Mod(TravelRestrictions.MOD_ID)
public final class TravelRestrictionsNeoForge {
	public TravelRestrictionsNeoForge(IEventBus modBus) {
		TravelRestrictions.init();
	}
}
