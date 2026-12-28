package com.scryhat.travel.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PortalShape.class)
public interface PortalShapeAccessor {
	@Accessor("bottomLeft")
	BlockPos travel$bottomLeft();

	@Accessor("rightDir")
	Direction travel$rightDir();

	@Accessor("width")
	int travel$width();

	@Accessor("height")
	int travel$height();

	/** What frames are made of. Public since Minecraft 26.3. */
	@Accessor("FRAME")
	static BlockBehaviour.StatePredicate travel$frame() {
		throw new AssertionError();
	}
}
