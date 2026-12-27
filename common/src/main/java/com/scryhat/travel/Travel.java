package com.scryhat.travel;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The loader-neutral half of the mod. The Fabric and NeoForge entrypoints call {@link #init}. */
public final class Travel {
	public static final String MOD_ID = "travel";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private Travel() {
	}

	/** Runs while the mod is being constructed. */
	public static void init() {
		LOGGER.info("Travel loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
