package com.scryhat.travel.mixin;

import com.scryhat.travel.PathSpeeds;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes players faster on blocks with a path speed. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@Inject(method = "doTick", at = @At("TAIL"))
	private void travel$updatePathSpeed(CallbackInfo ci) {
		PathSpeeds.update((ServerPlayer) (Object) this);
	}
}
