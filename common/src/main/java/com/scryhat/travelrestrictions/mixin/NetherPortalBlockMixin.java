package com.scryhat.travelrestrictions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.scryhat.travelrestrictions.NetherPortals;
import com.scryhat.travelrestrictions.PortalLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unless {@link NetherPortals#EXITS_MOVE} is on, a portal always leads to the first exit it had: every
 * Overworld portal, and Nether portals at ruined portals. If that exit is gone it's rebuilt in the same place.
 */
@Mixin(NetherPortalBlock.class)
abstract class NetherPortalBlockMixin {
	@Shadow
	private static TeleportTransition getDimensionTransitionFromExit(Entity entity, BlockPos portalEntryPos,
			BlockUtil.FoundRectangle exitPortal, ServerLevel newLevel,
			TeleportTransition.PostTeleportTransition postTeleportTransition) {
		throw new AssertionError();
	}

	@Inject(method = "getExitPortal", at = @At("HEAD"), cancellable = true)
	private void travelrestrictions$useSavedExit(ServerLevel newLevel, Entity entity, BlockPos portalEntryPos,
			BlockPos approximateExitPos, boolean toNether, WorldBorder worldBorder,
			CallbackInfoReturnable<TeleportTransition> cir) {
		if (!(entity.level() instanceof ServerLevel from)) {
			return;
		}
		PortalLinks.Link link = NetherPortals.savedExit(from, newLevel, portalEntryPos);
		if (link == null) {
			return;
		}
		if (!NetherPortals.isExitIntact(newLevel, link)) {
			if (entity.isSpectator()) {
				// As in vanilla, spectators don't cause portals to be built.
				cir.setReturnValue(null);
				return;
			}
			NetherPortals.rebuildExit(newLevel, link);
		}
		BlockUtil.FoundRectangle exit = NetherPortals.rectangle(link);
		cir.setReturnValue(getDimensionTransitionFromExit(entity, portalEntryPos, exit, newLevel,
				TeleportTransition.PLAY_PORTAL_SOUND.then(e -> e.placePortalTicket(exit.minCorner))));
	}

	@WrapOperation(method = "getExitPortal", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/NetherPortalBlock;getDimensionTransitionFromExit(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/BlockUtil$FoundRectangle;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;"))
	private TeleportTransition travelrestrictions$saveExit(Entity entity, BlockPos portalEntryPos,
			BlockUtil.FoundRectangle exitPortal, ServerLevel newLevel,
			TeleportTransition.PostTeleportTransition postTeleportTransition, Operation<TeleportTransition> original) {
		if (entity.level() instanceof ServerLevel from) {
			NetherPortals.saveExits(from, portalEntryPos, newLevel, exitPortal.minCorner);
		}
		return original.call(entity, portalEntryPos, exitPortal, newLevel, postTeleportTransition);
	}
}
