package com.scryhat.travel.mixin;

import com.scryhat.travel.GateOpening;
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
	private final List<GateOpening> travel$openings = new ArrayList<>();

	@Override
	public List<GateOpening> travel$openings() {
		return travel$openings;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void travel$playOpenings(BooleanSupplier haveTime, CallbackInfo ci) {
		GateOpening.tick((ServerLevel) (Object) this);
	}
}
