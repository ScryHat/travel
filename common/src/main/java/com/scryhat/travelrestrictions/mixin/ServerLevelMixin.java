package com.scryhat.travelrestrictions.mixin;

import com.scryhat.travelrestrictions.GateOpening;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Plays each level's {@link GateOpening}s. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin implements GateOpening.Stage {
	@Unique
	private final List<GateOpening> travelrestrictions$openings = new ArrayList<>();

	@Override
	public List<GateOpening> travelrestrictions$openings() {
		return travelrestrictions$openings;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void travelrestrictions$playOpenings(BooleanSupplier haveTime, CallbackInfo ci) {
		GateOpening.tick((ServerLevel) (Object) this);
	}
}
