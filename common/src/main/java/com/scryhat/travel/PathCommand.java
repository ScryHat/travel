package com.scryhat.travel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.scryhat.travel.PathSpeeds.Speed;
import java.math.BigDecimal;
import java.util.Map;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** {@code /travel path}, which changes the {@link PathSpeeds} of the world. For operators. */
public final class PathCommand {
	private static final double TICKS_PER_SECOND = 20;

	private PathCommand() {
	}

	/** One of the times of a {@link Speed}, in ticks. */
	@FunctionalInterface
	private interface Time {
		Speed with(Speed speed, int ticks);
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
		dispatcher.register(Commands.literal("travel").requires(Versioned.operators())
				.then(Commands.literal("path")
						.then(Commands.literal("set").then(Commands.argument("block", Versioned.block(context))
								.then(Commands.argument("percent",
										Versioned.wholeNumber(PathSpeeds.MIN_PERCENT, PathSpeeds.MAX_PERCENT))
										.executes(PathCommand::set))))
						.then(time("delay", Speed::withDelay))
						.then(time("duration", Speed::withDuration))
						.then(Commands.literal("remove").then(pathBlock().executes(PathCommand::remove)))
						.then(Commands.literal("list").executes(PathCommand::list))));
	}

	/** Any id, not just blocks that exist: the block's mod may be gone. */
	private static RequiredArgumentBuilder<CommandSourceStack, Identifier> pathBlock() {
		return Commands.argument("block", IdentifierArgument.id()).suggests(Versioned.suggestions(server ->
				PathSpeeds.of(server).all().keySet().stream().map(Identifier::toString)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> time(String name, Time time) {
		return Commands.literal(name).then(pathBlock().then(Commands.argument("seconds",
				Versioned.number(0, PathSpeeds.MAX_TICKS / TICKS_PER_SECOND)).executes(context -> {
					Identifier id = IdentifierArgument.getId(context, "block");
					Speed old = speed(context, id);
					int ticks = (int) Math.round(Versioned.number(context, "seconds") * TICKS_PER_SECOND);
					change(context, id, time.with(old, ticks));
					return 1;
				})));
	}

	private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Identifier id = Versioned.block(context, "block").key().identifier();
		int percent = Versioned.wholeNumber(context, "percent");
		Speed old = PathSpeeds.of(context.getSource().getServer()).all().get(id);
		change(context, id, old == null ? new Speed(percent, 0, 0) : old.withPercent(percent));
		return percent;
	}

	private static void change(CommandContext<CommandSourceStack> context, Identifier id, Speed speed) {
		PathSpeeds.of(context.getSource().getServer()).set(id, speed);
		context.getSource().sendSuccess(() ->
				Component.literal("Path speed of ").append(name(id)).append(": " + describe(speed)), true);
	}

	private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(context, "block");
		speed(context, id);
		PathSpeeds.of(context.getSource().getServer()).remove(id);
		context.getSource().sendSuccess(() ->
				Component.literal("Players now walk at normal speed on ").append(name(id)), true);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		Map<Identifier, Speed> speeds = PathSpeeds.of(context.getSource().getServer()).all();
		MutableComponent message = Component.literal(speeds.isEmpty()
				? "No blocks have a path speed. Add one with /travel path set <block> <percent>"
				: "Players walk faster on:");
		speeds.forEach((id, speed) -> message.append("\n").append(name(id)).append(": " + describe(speed)));
		context.getSource().sendSuccess(() -> message, false);
		return speeds.size();
	}

	private static Speed speed(CommandContext<CommandSourceStack> context, Identifier id) throws CommandSyntaxException {
		Speed speed = PathSpeeds.of(context.getSource().getServer()).all().get(id);
		if (speed == null) {
			throw new SimpleCommandExceptionType(name(id).append(" has no path speed")).create();
		}
		return speed;
	}

	/** Such as "50% faster, starts after 2s, lasts 1.5s after leaving". */
	private static String describe(Speed speed) {
		return speed.percent() + "% faster"
				+ (speed.delay() == 0 ? "" : ", starts after " + seconds(speed.delay()))
				+ (speed.duration() == 0 ? "" : ", lasts " + seconds(speed.duration()) + " after leaving");
	}

	private static String seconds(int ticks) {
		return BigDecimal.valueOf(ticks / TICKS_PER_SECOND).stripTrailingZeros().toPlainString() + "s";
	}

	/** Such as "Dirt Path (minecraft:dirt_path)": several blocks can have the same name. */
	private static MutableComponent name(Identifier id) {
		return BuiltInRegistries.BLOCK.getOptional(id)
				.map(block -> block.getName().append(" (" + id + ")"))
				.orElseGet(() -> Component.literal(id.toString()));
	}
}
