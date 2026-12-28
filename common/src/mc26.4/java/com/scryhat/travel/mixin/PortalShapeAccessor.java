package com.scryhat.travel.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PortalShape.class)
interface PortalShapeAccessor {
	@Accessor("bottomLeft")
	BlockPos travel$bottomLeft();

	@Accessor("rightDir")
	Direction travel$rightDir();

	@Accessor("width")
	int travel$width();

	@Accessor("height")
	int travel$height();
}
