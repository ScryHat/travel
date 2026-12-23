package com.scryhat.travelrestrictions.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PortalShape.class)
interface PortalShapeAccessor {
	@Accessor("bottomLeft")
	BlockPos travelrestrictions$bottomLeft();

	@Accessor("rightDir")
	Direction travelrestrictions$rightDir();

	@Accessor("width")
	int travelrestrictions$width();

	@Accessor("height")
	int travelrestrictions$height();
}
