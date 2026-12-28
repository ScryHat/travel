package com.scryhat.travel.fabric.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** What the tests use of Minecraft that differs between versions. Each version has its own copy of this class. */
final class VersionedTests {
	static final EntityType<Pig> PIG = EntityTypes.PIG;
	static final EntityType<FireworkRocketEntity> FIREWORK_ROCKET = EntityTypes.FIREWORK_ROCKET;
	static final EntityType<WindCharge> WIND_CHARGE = EntityTypes.WIND_CHARGE;

	private VersionedTests() {
	}

	static StructureTemplateManager templates(ServerLevel level) {
		return level.getStructureTemplateManager();
	}

	private static StructureTemplate template(ServerLevel level, Identifier id) {
		return templates(level).getOrCreate(id);
	}

	/** One of the game's ruined portals, turned this way, with its corner here. */
	static RuinedPortalPiece ruin(ServerLevel level, Identifier design, BlockPos pos, Rotation rotation, Mirror mirror) {
		StructureTemplate template = template(level, design);
		return new RuinedPortalPiece(level.registryAccess(), templates(level), pos,
				RuinedPortalPiece.VerticalPlacement.ON_LAND_SURFACE,
				new RuinedPortalPiece.Properties(false, 0, false, false, false, false), design, template, rotation, mirror,
				new BlockPos(template.getSize().getX() / 2, 0, template.getSize().getZ() / 2));
	}

	/** The structure as world generation would make it in this chunk, in any biome. */
	static StructureStart generate(ServerLevel level, Holder<Structure> structure, long seed, ChunkPos chunk) {
		var chunks = level.getChunkSource();
		return structure.value().generate(structure, level.dimension(), level.registryAccess(),
				chunks.getGenerator(), chunks.getGenerator().getBiomeSource(),
				chunks.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build()),
				chunks.randomState(), templates(level), seed, chunk, 0, level, biome -> true);
	}
}
