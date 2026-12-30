package com.scryhat.travel;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.serialization.Codec;
import com.scryhat.travel.mixin.PortalShapeAccessor;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.block.Block;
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

	/** Whole numbers in this range, as a command argument. */
	static ArgumentType<Integer> wholeNumber(int min, int max) {
		return IntegerArgumentType.integer(min, max);
	}

	static int wholeNumber(CommandContext<CommandSourceStack> context, String name) {
		return IntegerArgumentType.getInteger(context, name);
	}

	/** Numbers in this range, as a command argument. */
	static ArgumentType<Double> number(double min, double max) {
		return DoubleArgumentType.doubleArg(min, max);
	}

	static double number(CommandContext<CommandSourceStack> context, String name) {
		return DoubleArgumentType.getDouble(context, name);
	}

	/** A block without properties, as a command argument. */
	static ArgumentType<Holder.Reference<Block>> block(CommandBuildContext context) {
		return ResourceArgument.resource(context, Registries.BLOCK);
	}

	static Holder.Reference<Block> block(CommandContext<CommandSourceStack> context, String name)
			throws CommandSyntaxException {
		return ResourceArgument.getResource(context, name, Registries.BLOCK);
	}

	/** Suggests those of the texts that have what is typed so far in them. The client asks the server. */
	static SuggestionProvider<CommandSourceStack> suggestions(Function<MinecraftServer, Stream<String>> texts) {
		return (context, builder) -> {
			texts.apply(context.getSource().getServer()).filter(text -> text.contains(builder.getRemaining()))
					.forEach(builder::suggest);
			return builder.buildFuture();
		};
	}

	/** The check itself and not a lambda around it: Fabric API refuses those on 26.4, as clients are told of the check. */
	static Predicate<CommandSourceStack> operators() {
		return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
	}
}
