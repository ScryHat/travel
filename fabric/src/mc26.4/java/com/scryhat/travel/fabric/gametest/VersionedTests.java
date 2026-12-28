package com.scryhat.travel.fabric.gametest;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** What the tests use of Minecraft that differs between versions. Each version has its own copy of this class. */
final class VersionedTests {
	private VersionedTests() {
	}

	static StructureTemplateManager templates(ServerLevel level) {
		return level.getStructureTemplateManager();
	}

	static StructureTemplate template(ServerLevel level, Identifier id) {
		return templates(level).getOrEmpty(id);
	}

	/** The structure as world generation would make it in this chunk, in any biome. */
	static StructureStart generate(ServerLevel level, Holder<Structure> structure, long seed, ChunkPos chunk) {
		var chunks = level.getChunkSource();
		return structure.value().generate(structure, level.dimension(), level.registryAccess(),
				chunks.getGenerator(), chunks.getGenerator().getBiomeSource(),
				chunks.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build()),
				chunks.randomState(), templates(level), seed, chunk, level, biome -> true);
	}
}
