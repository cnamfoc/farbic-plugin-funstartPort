package moe.hinakusoft.funstart.mixin;

import moe.hinakusoft.funstart.FunstartMod;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
	@Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
	private void funstart$blockClaimFire(Level level, BlockPos pos, int spreadFactor, RandomSource random,
										 int currentAge, CallbackInfo ci) {
		FunstartMod mod = FunstartMod.getInstance();
		if (mod != null && mod.getClaimManager() != null && mod.getClaimManager().getClaimAt(
			level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ()) != null) {
			ci.cancel();
		}
	}
}
