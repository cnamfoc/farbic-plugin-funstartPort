package moe.hinakusoft.funstart.manager;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

public final class BlockUtils {
	private BlockUtils() {
	}

	public static Set<BlockPos> floodFill(Level level, BlockPos origin, Predicate<BlockState> matcher, int max) {
		Set<BlockPos> result = new HashSet<>();
		Queue<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		result.add(origin);

		while (!queue.isEmpty() && result.size() < max) {
			BlockPos current = queue.poll();
			for (int x = -1; x <= 1; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -1; z <= 1; z++) {
						if (x == 0 && y == 0 && z == 0) {
							continue;
						}
						if (result.size() >= max) {
							return result;
						}
						BlockPos neighbor = current.offset(x, y, z);
						if (matcher.test(level.getBlockState(neighbor)) && result.add(neighbor)) {
							queue.add(neighbor);
						}
					}
				}
			}
		}
		return result;
	}

	public static Set<BlockPos> floodFill2D(Level level, BlockPos origin, Predicate<BlockState> matcher, int max) {
		Set<BlockPos> result = new HashSet<>();
		Queue<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		result.add(origin);

		while (!queue.isEmpty() && result.size() < max) {
			BlockPos current = queue.poll();
			for (int x = -1; x <= 1 && result.size() < max; x++) {
				for (int z = -1; z <= 1 && result.size() < max; z++) {
					if (x == 0 && z == 0) {
						continue;
					}
					BlockPos neighbor = current.offset(x, 0, z);
					if (matcher.test(level.getBlockState(neighbor)) && result.add(neighbor)) {
						queue.add(neighbor);
					}
				}
			}
		}
		return result;
	}
}
