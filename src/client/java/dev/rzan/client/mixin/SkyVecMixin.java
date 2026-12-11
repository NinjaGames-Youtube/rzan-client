package dev.rzan.client.mixin;

import dev.rzan.client.Config;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Same as SkyIntMixin for versions where the sky colour is a Vec3. */
@Mixin(ClientLevel.class)
public abstract class SkyVecMixin {
	@Inject(method = "getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true, require = 0)
	private void rzan$sky(Vec3 pos, float partial, CallbackInfoReturnable<Vec3> cir) {
		if (Config.get().blueSky) cir.setReturnValue(new Vec3(0.04, 0.23, 0.6));
	}
}
