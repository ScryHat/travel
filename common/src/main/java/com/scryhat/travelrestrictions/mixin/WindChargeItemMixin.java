package com.scryhat.travelrestrictions.mixin;

import com.scryhat.travelrestrictions.ElytraRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unless {@link ElytraRules#WIND_CHARGES} is on, a wind charge used in flight isn't thrown or consumed. */
@Mixin(WindChargeItem.class)
abstract class WindChargeItemMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void travelrestrictions$noWindChargeInFlight(Level level, Player player, InteractionHand hand,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (ElytraRules.blocksWindCharge(level, player)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
