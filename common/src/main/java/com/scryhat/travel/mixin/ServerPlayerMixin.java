package com.scryhat.travel.mixin;

import com.scryhat.travel.PathWalk;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes players faster on blocks with a path speed. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin implements PathWalk.Walker {
	@Unique
	private final PathWalk travel$pathWalk = new PathWalk();

	@Override
	public PathWalk travel$pathWalk() {
		return travel$pathWalk;
	}

	@Inject(method = "doTick", at = @At("TAIL"))
	private void travel$walkPath(CallbackInfo ci) {
		PathWalk.update((ServerPlayer) (Object) this);
	}
}
