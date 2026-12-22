package com.scryhat.travelrestrictions.mixin;

import com.scryhat.travelrestrictions.ElytraRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unless {@link ElytraRules#ROCKETS} is on, a firework rocket used in flight does nothing and isn't consumed.
 * The server never spawns the attached rocket that pushes the player, so clients can't boost by skipping this.
 * Launching rockets from a block ({@code useOn}) and from crossbows or dispensers is unaffected.
 */
@Mixin(FireworkRocketItem.class)
abstract class FireworkRocketItemMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void travelrestrictions$noElytraBoost(Level level, Player player, InteractionHand hand,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (ElytraRules.blocksRocket(level, player)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
