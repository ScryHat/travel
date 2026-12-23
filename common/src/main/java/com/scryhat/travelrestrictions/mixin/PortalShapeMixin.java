package com.scryhat.travelrestrictions.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.scryhat.travelrestrictions.NetherPortals;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides frames that can't be lit under {@link NetherPortals#LIT_ANYWHERE}. All fire looks for a frame here, whether
 * from a player, dispenser, fireball, lightning or spreading. Portals the game creates don't use this.
 * Placing fire looks once: before, if plain fire can't be there, or else after.
 */
@Mixin(PortalShape.class)
abstract class PortalShapeMixin {
	@ModifyReturnValue(method = "findEmptyPortalShape", at = @At("RETURN"))
	private static Optional<PortalShape> travelrestrictions$onlyWhereAllowed(Optional<PortalShape> found,
			LevelAccessor level, BlockPos pos, Direction.Axis preferredAxis) {
		if (!(level instanceof ServerLevel server) || found.isEmpty()) {
			return found;
		}
		BoundingBox portal = travelrestrictions$box(found.get());
		if (NetherPortals.canLight(server, portal)) {
			return found;
		}
		NetherPortals.showRefusal(server, portal);
		return Optional.empty();
	}

	@Inject(method = "createPortalBlocks", at = @At("TAIL"))
	private void travelrestrictions$onLit(LevelAccessor level, CallbackInfo ci) {
		if (level instanceof ServerLevel server) {
			NetherPortals.onLit(server, travelrestrictions$box((PortalShape) (Object) this));
		}
	}

	@Unique
	private static BoundingBox travelrestrictions$box(PortalShape shape) {
		PortalShapeAccessor frame = (PortalShapeAccessor) shape;
		BlockPos corner = frame.travelrestrictions$bottomLeft();
		return BoundingBox.fromCorners(corner,
				corner.relative(frame.travelrestrictions$rightDir(), frame.travelrestrictions$width() - 1)
						.above(frame.travelrestrictions$height() - 1));
	}
}
