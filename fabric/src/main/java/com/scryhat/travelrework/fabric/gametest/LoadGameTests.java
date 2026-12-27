package com.scryhat.travelrework.fabric.gametest;

import com.scryhat.travelrework.TravelRework;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

/** Run by {@code ./gradlew :fabric:runGametest}: a server starts with the mod on it. */
public class LoadGameTests {
	@GameTest
	public void modLoads(GameTestHelper helper) {
		helper.assertTrue(FabricLoader.getInstance().isModLoaded(TravelRework.MOD_ID), "mod not loaded");
		helper.succeed();
	}
}
