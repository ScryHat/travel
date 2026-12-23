package com.scryhat.travelrestrictions;

import com.scryhat.travelrestrictions.mixin.TemplateStructurePieceAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Where the original portal is in each of the game's ruined portals. Their files only hold the blocks that are left,
 * so this was read off the obsidian in {@code data/minecraft/structure/ruined_portal/*.nbt}. Check it on a Minecraft
 * update; the game tests compare it to the files.
 */
public final class RuinedPortalFrames {
	/**
	 * The space inside a frame, in the file's coordinates. All of them stand in a plane of constant x.
	 *
	 * @param lowestBottom below {@code bottom} if the frame's lower edge is gone, so it could have been this tall
	 * @param highestTop above {@code top} if the upper edge is gone
	 */
	private record Frame(int x, int minZ, int maxZ, int lowestBottom, int bottom, int top, int highestTop) {
		Frame(int x, int minZ, int maxZ, int bottom, int top) {
			this(x, minZ, maxZ, bottom, bottom, top, top);
		}
	}

	private static final Map<String, Frame> FRAMES = Map.ofEntries(
			Map.entry("portal_1", new Frame(3, 2, 3, 3, 5)),
			Map.entry("portal_2", new Frame(5, 3, 4, 2, 5, 7, 7)),
			Map.entry("portal_3", new Frame(4, 3, 4, 4, 6)),
			Map.entry("portal_4", new Frame(4, 3, 4, 4, 6)),
			Map.entry("portal_5", new Frame(2, 2, 3, 4, 4, 7, 8)),
			Map.entry("portal_6", new Frame(2, 1, 3, 2, 4)),
			Map.entry("portal_7", new Frame(3, 3, 4, 1, 3)),
			Map.entry("portal_8", new Frame(5, 3, 5, 4, 7)),
			Map.entry("portal_9", new Frame(4, 4, 5, 2, 4)),
			// Fell over: its lower edge still stands, the rest lies flat next to it.
			Map.entry("portal_10", new Frame(3, 4, 5, 2, 5)),
			Map.entry("giant_portal_1", new Frame(5, 5, 10, 4, 11)),
			Map.entry("giant_portal_2", new Frame(5, 5, 10, 4, 11)),
			Map.entry("giant_portal_3", new Frame(5, 5, 10, 4, 11)));

	private static final String FOLDER = "minecraft:ruined_portal/";

	private RuinedPortalFrames() {
	}

	/**
	 * The boxes of portal blocks that repair this ruined portal: one, or a few if its height can't be told.
	 * Empty if it's not one of the game's own, such as one from a data pack.
	 */
	public static List<BoundingBox> of(StructurePiece piece) {
		if (!(piece instanceof TemplateStructurePiece ruin)) {
			return List.of();
		}
		String name = ((TemplateStructurePieceAccessor) ruin).travelrestrictions$templateName();
		Frame frame = name.startsWith(FOLDER) ? FRAMES.get(name.substring(FOLDER.length())) : null;
		if (frame == null) {
			return List.of();
		}
		List<BoundingBox> boxes = new ArrayList<>();
		for (int bottom = frame.lowestBottom(); bottom <= frame.bottom(); bottom++) {
			for (int top = frame.top(); top <= frame.highestTop(); top++) {
				boxes.add(BoundingBox.fromCorners(
						inWorld(ruin, new BlockPos(frame.x(), bottom, frame.minZ())),
						inWorld(ruin, new BlockPos(frame.x(), top, frame.maxZ()))));
			}
		}
		return boxes;
	}

	private static BlockPos inWorld(TemplateStructurePiece ruin, BlockPos pos) {
		return StructureTemplate.calculateRelativePosition(ruin.placeSettings(), pos).offset(ruin.templatePosition());
	}
}
