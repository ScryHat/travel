package com.scryhat.travelrestrictions.mixin;

import com.scryhat.travelrestrictions.ElytraRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unless {@link ElytraRules#RIPTIDE} is on, riptide tridents don't work while wearing an Elytra.
 * Checked again on release, in case the Elytra was put on while the trident was drawn.
 */
@Mixin(TridentItem.class)
abstract class TridentItemMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void travelrestrictions$noRiptideUse(Level level, Player player, InteractionHand hand,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (travelrestrictions$isBlockedRiptide(player.getItemInHand(hand), level, player)) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

	@Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
	private void travelrestrictions$noRiptideRelease(ItemStack stack, Level level, LivingEntity entity,
			int remainingTime, CallbackInfoReturnable<Boolean> cir) {
		if (travelrestrictions$isBlockedRiptide(stack, level, entity)) {
			cir.setReturnValue(false);
		}
	}

	@Unique
	private static boolean travelrestrictions$isBlockedRiptide(ItemStack stack, Level level, LivingEntity entity) {
		return EnchantmentHelper.getTridentSpinAttackStrength(stack, entity) > 0
				&& ElytraRules.blocksRiptide(level, entity);
	}
}
