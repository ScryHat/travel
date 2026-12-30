package com.scryhat.travel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Map;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/** {@code /travel path}, which changes the {@link PathSpeeds} of the world. For operators. */
public final class PathCommand {
	private PathCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
		dispatcher.register(Commands.literal("travel").requires(Versioned.operators())
				.then(Commands.literal("path")
						.then(Commands.literal("set").then(Commands.argument("block", Versioned.block(context))
								.then(Commands.argument("percent",
										Versioned.wholeNumber(PathSpeeds.MIN_PERCENT, PathSpeeds.MAX_PERCENT))
										.executes(PathCommand::set))))
						.then(Commands.literal("remove").then(Commands.argument("block", IdentifierArgument.id())
								.suggests(Versioned.suggestions(server ->
										PathSpeeds.of(server).all().keySet().stream().map(Identifier::toString)))
								.executes(PathCommand::remove)))
						.then(Commands.literal("list").executes(PathCommand::list))));
	}

	private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Holder.Reference<Block> block = Versioned.block(context, "block");
		int percent = Versioned.wholeNumber(context, "percent");
		Identifier id = block.key().identifier();
		PathSpeeds.of(context.getSource().getServer()).set(id, percent);
		context.getSource().sendSuccess(() ->
				Component.literal("Players now walk " + percent + "% faster on ").append(name(id)), true);
		return percent;
	}

	private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		// Any id, not just blocks that exist: the block's mod may be gone.
		Identifier id = IdentifierArgument.getId(context, "block");
		if (!PathSpeeds.of(context.getSource().getServer()).remove(id)) {
			throw new SimpleCommandExceptionType(name(id).append(" has no path speed")).create();
		}
		context.getSource().sendSuccess(() ->
				Component.literal("Players now walk at normal speed on ").append(name(id)), true);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		Map<Identifier, Integer> speeds = PathSpeeds.of(context.getSource().getServer()).all();
		MutableComponent message = Component.literal(speeds.isEmpty()
				? "No blocks have a path speed. Add one with /travel path set <block> <percent>"
				: "Players walk faster on:");
		speeds.forEach((id, percent) -> message.append("\n").append(name(id)).append(": " + percent + "%"));
		context.getSource().sendSuccess(() -> message, false);
		return speeds.size();
	}

	/** Such as "Dirt Path (minecraft:dirt_path)": several blocks can have the same name. */
	private static MutableComponent name(Identifier id) {
		return BuiltInRegistries.BLOCK.getOptional(id)
				.map(block -> block.getName().append(" (" + id + ")"))
				.orElseGet(() -> Component.literal(id.toString()));
	}
}
