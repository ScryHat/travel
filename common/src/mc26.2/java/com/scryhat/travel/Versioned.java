package com.scryhat.travel;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import com.scryhat.travel.mixin.PortalShapeAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

/** The Minecraft code that differs between versions. Each version has its own copy of this class. */
final class Versioned {
	static final EntityType<LightningBolt> LIGHTNING_BOLT = EntityTypes.LIGHTNING_BOLT;

	private Versioned() {
	}

	static GameRule<Boolean> booleanRule(GameRuleCategory category, boolean defaultValue) {
		return new GameRule<>(category, GameRuleType.BOOL, BoolArgumentType.bool(),
				GameRuleTypeVisitor::visitBoolean, Codec.BOOL, value -> value ? 1 : 0, defaultValue,
				FeatureFlagSet.of());
	}

	/** Whether the block here can be part of a Nether portal's frame. */
	static boolean isPortalFrame(ServerLevel level, BlockPos pos) {
		return PortalShapeAccessor.travel$frame().test(level.getBlockState(pos), level, pos);
	}

	/** The ruined portal here, or null. */
	static @Nullable StructureStart ruinedPortalAt(ServerLevel level, BlockPos pos) {
		// Without one, this version returns an empty structure instead of null.
		StructureStart ruin = level.structureManager().getStructureWithPieceAt(pos, StructureTags.RUINED_PORTAL);
		return ruin.isValid() ? ruin : null;
	}
}
