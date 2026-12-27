package com.scryhat.travelrework.fabric.gametest;

import com.scryhat.travelrework.ElytraRules;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.phys.Vec3;

/** What speeds up Elytra flight, with each game rule at its default, on and off. */
public class ElytraGameTests {
	@GameTest
	public void defaults(GameTestHelper helper) {
		helper.assertValueEqual(ElytraRules.ROCKETS.defaultValue(), false, "rockets default");
		helper.assertValueEqual(ElytraRules.RIPTIDE.defaultValue(), true, "riptide default");
		helper.assertValueEqual(ElytraRules.WIND_CHARGES.defaultValue(), true, "wind charges default");
		helper.assertValueEqual(helper.getLevel().getGameRules().get(ElytraRules.ROCKETS), false, "rockets in world");
		helper.succeed();
	}

	@GameTest
	public void rocketInFlight(GameTestHelper helper) {
		withRule(helper, ElytraRules.ROCKETS, false, () -> useInFlight(helper, Items.FIREWORK_ROCKET, false));
		helper.assertEntityNotPresent(EntityTypes.FIREWORK_ROCKET);
		withRule(helper, ElytraRules.ROCKETS, true, () -> useInFlight(helper, Items.FIREWORK_ROCKET, true));
		helper.assertEntityPresent(EntityTypes.FIREWORK_ROCKET);
		helper.succeed();
	}

	@GameTest
	public void windChargeInFlight(GameTestHelper helper) {
		withRule(helper, ElytraRules.WIND_CHARGES, false, () -> useInFlight(helper, Items.WIND_CHARGE, false));
		helper.assertEntityNotPresent(EntityTypes.WIND_CHARGE);
		withRule(helper, ElytraRules.WIND_CHARGES, true, () -> useInFlight(helper, Items.WIND_CHARGE, true));
		helper.succeed();
	}

	@GameTest
	public void riptide(GameTestHelper helper) {
		withRule(helper, ElytraRules.RIPTIDE, true, () -> riptide(helper, true, true));
		withRule(helper, ElytraRules.RIPTIDE, false, () -> riptide(helper, true, false));
		// Without an Elytra it always works.
		withRule(helper, ElytraRules.RIPTIDE, false, () -> riptide(helper, false, true));
		helper.succeed();
	}

	@GameTest
	public void plainTridentIsUnaffected(GameTestHelper helper) {
		withRule(helper, ElytraRules.RIPTIDE, false, () -> {
			Player player = player(helper);
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
			ItemStack trident = new ItemStack(Items.TRIDENT);
			player.setItemInHand(InteractionHand.MAIN_HAND, trident);
			InteractionResult result = trident.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(result.consumesAction(), "a trident without riptide should be drawn");
		});
		helper.succeed();
	}

	@GameTest
	public void rulesFromBeforeTheRename(GameTestHelper helper) {
		CompoundTag saved = new CompoundTag();
		saved.putBoolean("travelrestrictions:elytra_rockets", true);
		saved.putBoolean("travelrestrictions:elytra_riptide", false);
		GameRuleMap rules = GameRuleMap.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
		helper.assertValueEqual(rules.get(ElytraRules.ROCKETS), true, "rockets carried over");
		helper.assertValueEqual(rules.get(ElytraRules.RIPTIDE), false, "riptide carried over");
		CompoundTag resaved = (CompoundTag) GameRuleMap.CODEC.encodeStart(NbtOps.INSTANCE, rules).getOrThrow();
		helper.assertTrue(resaved.contains("travelrework:elytra_rockets"), "should be saved under the new ID");
		helper.succeed();
	}

	private static void useInFlight(GameTestHelper helper, Item item, boolean works) {
		Player player = player(helper);
		ItemStack stack = new ItemStack(item, 3);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.startFallFlying();

		InteractionResult result = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

		helper.assertValueEqual(result.consumesAction(), works, item + " used in flight");
		helper.assertValueEqual(stack.getCount(), works ? 2 : 3, item + " left");
		helper.assertTrue(player.isFallFlying(), "player should still be gliding");
	}

	private static void riptide(GameTestHelper helper, boolean elytra, boolean works) {
		BlockPos water = new BlockPos(1, 2, 1);
		helper.setBlock(water, Blocks.WATER);
		Player player = player(helper);
		player.baseTick();
		helper.assertTrue(player.isInWaterOrRain(), "player should be in water");
		if (elytra) {
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		}
		ItemStack trident = new ItemStack(Items.TRIDENT);
		trident.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.RIPTIDE), 3);
		player.setItemInHand(InteractionHand.MAIN_HAND, trident);
		player.setDeltaMovement(Vec3.ZERO);

		String what = "riptide " + (elytra ? "with" : "without") + " an Elytra";
		InteractionResult result = trident.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(result.consumesAction(), works, what + ", drawing");
		// Released even if it wasn't drawn: the Elytra may have been put on in between.
		boolean released = trident.getItem().releaseUsing(trident, helper.getLevel(), player, 0);
		helper.assertValueEqual(released, works, what + ", releasing");
		helper.assertValueEqual(player.getDeltaMovement().length() > 1, works, what + ", launched");
	}

	private static Player player(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
		return player;
	}

	/** Game rules are shared by all tests, so the check has to finish, and the rule be put back, within the tick. */
	static void withRule(GameTestHelper helper, GameRule<Boolean> rule, boolean value, Runnable check) {
		MinecraftServer server = helper.getLevel().getServer();
		boolean before = helper.getLevel().getGameRules().get(rule);
		helper.getLevel().getGameRules().set(rule, value, server);
		try {
			check.run();
		} finally {
			helper.getLevel().getGameRules().set(rule, before, server);
		}
	}
}
