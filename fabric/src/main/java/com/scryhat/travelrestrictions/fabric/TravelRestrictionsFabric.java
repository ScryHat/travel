package com.scryhat.travelrestrictions.fabric;

import com.scryhat.travelrestrictions.TravelRestrictions;
import net.fabricmc.api.ModInitializer;

/** Fabric entrypoint: wires the common mod into Fabric API's events. */
public final class TravelRestrictionsFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		TravelRestrictions.init();
	}
}
