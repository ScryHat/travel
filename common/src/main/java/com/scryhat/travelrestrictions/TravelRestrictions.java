package com.scryhat.travelrestrictions;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The loader-neutral half of the mod. The Fabric and NeoForge entrypoints call {@link #init}. */
public final class TravelRestrictions {
	public static final String MOD_ID = "travelrestrictions";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private TravelRestrictions() {
	}

	/** Runs while the mod is being constructed. */
	public static void init() {
		LOGGER.info("Travel Restrictions loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
