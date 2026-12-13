package moe.hinakusoft.funstart.mixin;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.model.ClaimRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Inject(method = "interactWithBlocks", at = @At("HEAD"))
	private void funstart$filterProtectedBlocks(List<BlockPos> positions, CallbackInfo ci) {
		FunstartMod mod = FunstartMod.getInstance();
		if (mod == null || mod.getClaimManager() == null) {
			return;
		}
		ClaimManager manager = mod.getClaimManager();
		ServerExplosion explosion = (ServerExplosion) (Object) this;
		ServerLevel level = explosion.level();
		Entity source = explosion.getDirectSourceEntity();
		positions.removeIf(pos -> {
			if (manager.isInSpawnProtection(level, pos)) {
				return true;
			}
			ClaimRegion claim = manager.getClaimAt(level, pos);
			if (claim == null) {
				return false;
			}
			if (source instanceof PrimedTnt) {
				return !claim.isAllowTnt();
			}
			if (source instanceof Creeper) {
				return !claim.isAllowCreeper();
			}
			return true;
		});
	}
}
