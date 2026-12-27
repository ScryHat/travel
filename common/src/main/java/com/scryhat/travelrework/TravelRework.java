package com.scryhat.travelrework;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The loader-neutral half of the mod. The Fabric and NeoForge entrypoints call {@link #init}. */
public final class TravelRework {
	public static final String MOD_ID = "travelrework";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private TravelRework() {
	}

	/** Runs while the mod is being constructed. */
	public static void init() {
		LOGGER.info("Travel Rework loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** What {@link #id} was up to 0.2.0, when the mod was Travel Restrictions. Worlds from then still have these. */
	public static Identifier oldId(String path) {
		return Identifier.fromNamespaceAndPath("travelrestrictions", path);
	}
}
