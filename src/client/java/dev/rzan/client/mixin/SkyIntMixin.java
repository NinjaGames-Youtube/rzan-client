package dev.rzan.client.mixin;

import dev.rzan.client.Config;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Best effort: deep blue sky colour. Skipped silently if this method does not exist in the running version. */
@Mixin(ClientLevel.class)
public abstract class SkyIntMixin {
	@Inject(method = "getSkyColor(Lnet/minecraft/world/phys/Vec3;F)I", at = @At("RETURN"), cancellable = true, require = 0)
	private void rzan$sky(net.minecraft.world.phys.Vec3 pos, float partial, CallbackInfoReturnable<Integer> cir) {
		if (Config.get().blueSky) cir.setReturnValue(0xFF0B3A9A);
	}
}
