package com.scryhat.travelrestrictions.mixin;

import com.scryhat.travelrestrictions.ElytraRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells clients when one of the mod's game rules changes. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Inject(method = "onGameRuleChanged", at = @At("TAIL"))
	private void travelrestrictions$syncRules(GameRule<?> rule, Object value, CallbackInfo ci) {
		ElytraRules.onRuleChanged((MinecraftServer) (Object) this, rule);
	}
}
