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
		if (mod == null || mod.getClaimManager() == null) {
			return;
		}
		String dimension = level.dimension().identifier().toString();
		if (mod.getClaimManager().getClaimAt(dimension, pos.getX(), pos.getY(), pos.getZ()) != null
			|| adjacentClaim(mod, dimension, pos)) {
			ci.cancel();
		}
	}

	private static boolean adjacentClaim(FunstartMod mod, String dimension, BlockPos pos) {
		for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
			BlockPos adjacent = pos.relative(direction);
			if (mod.getClaimManager().getClaimAt(dimension, adjacent.getX(), adjacent.getY(), adjacent.getZ()) != null) {
				return true;
			}
		}
		return false;
	}
}
