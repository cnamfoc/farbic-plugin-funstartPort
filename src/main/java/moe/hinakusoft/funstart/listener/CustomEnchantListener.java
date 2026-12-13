package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.util.CustomEnchants;
import moe.hinakusoft.funstart.util.Text;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class CustomEnchantListener {
	private static final Set<UUID> SHIKI_HELD = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, Long> FROST_COOLDOWN = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LEAF_COOLDOWN = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> EXPLOSIVE_COOLDOWN = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> MULTISHOT_BURST = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> EXPLOSION_MESSAGES = new ConcurrentHashMap<>();
	private static final long BURST_WINDOW_MS = 200L;
	private static boolean started;

	private CustomEnchantListener() {
	}

	public static void registerEvents() {
		ServerLivingEntityEvents.AFTER_DEATH.register(CustomEnchantListener::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(CustomEnchantListener::afterDamage);
		PlayerBlockBreakEvents.BEFORE.register(CustomEnchantListener::beforeBreak);
	}

	public static void startTasks() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(5L, CustomEnchantListener::passiveTick);
	}

	private static boolean beforeBreak(Level level, Player rawPlayer, BlockPos pos, BlockState state, net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
		if (rawPlayer instanceof ServerPlayer player && hasShiki(player)
			&& ThreadLocalRandom.current().nextInt(100) < 16) {
			shikiMessage(player, "break");
		}
		return true;
	}

	private static void afterDeath(LivingEntity entity, DamageSource source) {
		if (!(source.getEntity() instanceof ServerPlayer killer)) {
			return;
		}
		if (hasShiki(killer) && ThreadLocalRandom.current().nextInt(100) < 75) {
			shikiMessage(killer, "kill");
		}
		int level = CustomEnchants.getHighestLevel(killer, CustomEnchantment.LIFE_STEAL);
		if (level <= 0) {
			return;
		}
		double heal = Math.min(level * 2.0, killer.getMaxHealth() - killer.getHealth());
		if (heal <= 0) {
			return;
		}
		killer.setHealth(killer.getHealth() + (float) heal);
		FunstartMod.getInstance().getActionBar().add(killer, String.format("\u00a75[\u751f\u547d\u6062\u590d] \u00a7a\u6062\u590d \u00a7c\u2764 %.0f", heal));
	}

	private static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0) {
			return;
		}
		if (entity instanceof ServerPlayer victim) {
			if (hasShiki(victim) && ThreadLocalRandom.current().nextInt(100) < 66) {
				shikiMessage(victim, "damage");
			}
			int level = CustomEnchants.getHighestLevel(victim, CustomEnchantment.ENDER_MOVE);
			if (level > 0 && !victim.hasEffect(MobEffects.RESISTANCE)) {
				int duration = level * 10;
				victim.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, duration, 0, true, false));
				FunstartMod.getInstance().getActionBar().add(victim,
					String.format("\u00a75[\u9f9f\u58f3\u79fb\u52a8] \u00a7a\u6297\u6027\u63d0\u5347 \u00a77(%.1fs)", duration / 20.0));
			}
		}
		if (source.getEntity() instanceof ServerPlayer attacker) {
			if (hasShiki(attacker) && ThreadLocalRandom.current().nextInt(100) < 22) {
				shikiMessage(attacker, "attack");
			}
			int level = CustomEnchants.getHighestLevel(attacker, CustomEnchantment.TIME_SLOW);
			if (level > 0 && ThreadLocalRandom.current().nextInt(100) < level * 20) {
				entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60 + level * 20, level - 1, true, false));
				FunstartMod.getInstance().getActionBar().add(attacker, "\u00a75[\u65f6\u95f4\u51cf\u7f13] \u00a7a\u51cf\u901f\u76ee\u6807");
			}
		}
	}

	private static void passiveTick() {
		if (FunstartMod.getInstance().server() == null) {
			return;
		}
		for (ServerPlayer player : FunstartMod.getInstance().server().getPlayerList().getPlayers()) {
			frostTrail(player);
			leafHidden(player);
			shikiHold(player);
		}
	}

	private static void frostTrail(ServerPlayer player) {
		int level = CustomEnchants.getHighestLevel(player, CustomEnchantment.FROST_TRAIL);
		if (level <= 0 || !player.onGround()) {
			return;
		}
		UUID uuid = player.getUUID();
		long now = System.currentTimeMillis();
		Long last = FROST_COOLDOWN.get(uuid);
		if (last != null && now - last < 500) {
			return;
		}
		FROST_COOLDOWN.put(uuid, now);
		ServerLevel level0 = player.level();
		level0.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1, player.getZ(),
			8, 1.5, 0.5, 1.5, 0);
		int radius = 2 + (int) ((level - 1) * 2.0 / 3);
		int duration = 60 + (int) ((level - 1) * 100.0 / 9);
		int amplifier = level >= 6 ? 1 : 0;
		AABB box = player.getBoundingBox().inflate(radius, 1.5, radius);
		List<LivingEntity> nearby = level0.getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
			entity -> !entity.equals(player) && !(entity instanceof Player) && !(entity instanceof Villager)
				&& !(entity instanceof Cat) && !(entity instanceof Wolf));
		for (LivingEntity entity : nearby) {
			entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, amplifier, true, false));
			entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 0, true, false));
		}
	}

	private static void leafHidden(ServerPlayer player) {
		int level = CustomEnchants.getHighestLevel(player, CustomEnchantment.LEAF_HIDDEN);
		if (level <= 0) {
			return;
		}
		UUID uuid = player.getUUID();
		long now = System.currentTimeMillis();
		Long last = LEAF_COOLDOWN.get(uuid);
		if (last != null && now - last < 500) {
			return;
		}
		LEAF_COOLDOWN.put(uuid, now);
		ServerLevel level0 = player.level();
		BlockPos origin = player.blockPosition();
		boolean onLeaves = isLeaves(level0.getBlockState(origin.below()).getBlock());
		boolean nearLeaves = onLeaves;
		int radius = Math.min(level, 8);
		for (int x = -radius; x <= radius && !nearLeaves; x++) {
			for (int z = -radius; z <= radius && !nearLeaves; z++) {
				if (x * x + z * z > radius * radius) {
					continue;
				}
				for (int y = -1; y <= 2 && !nearLeaves; y++) {
					if (isLeaves(level0.getBlockState(origin.offset(x, y, z)).getBlock())) {
						nearLeaves = true;
					}
				}
			}
		}
		if (!nearLeaves) {
			return;
		}
		if (onLeaves) {
			player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, true, false));
		}
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false));
		FunstartMod.getInstance().getActionBar().add(player, "\u00a75[\u53f6\u9690] \u00a7a" + (onLeaves ? "\u9690\u8eab\u52a0\u901f\u56de\u590d" : "\u52a0\u901f\u56de\u590d"));
	}

	private static boolean isLeaves(net.minecraft.world.level.block.Block block) {
		return block == Blocks.OAK_LEAVES || block == Blocks.SPRUCE_LEAVES || block == Blocks.BIRCH_LEAVES
			|| block == Blocks.JUNGLE_LEAVES || block == Blocks.ACACIA_LEAVES || block == Blocks.DARK_OAK_LEAVES
			|| block == Blocks.MANGROVE_LEAVES || block == Blocks.CHERRY_LEAVES || block == Blocks.PALE_OAK_LEAVES
			|| block == Blocks.AZALEA_LEAVES || block == Blocks.FLOWERING_AZALEA_LEAVES;
	}

	private static void shikiHold(ServerPlayer player) {
		boolean has = hasShiki(player);
		UUID uuid = player.getUUID();
		boolean was = SHIKI_HELD.contains(uuid);
		if (has && !was) {
			SHIKI_HELD.add(uuid);
			shikiMessage(player, "hold");
		} else if (!has && was) {
			SHIKI_HELD.remove(uuid);
		}
	}

	private static boolean hasShiki(ServerPlayer player) {
		var stack = player.getMainHandItem();
		return stack.getItem() == net.minecraft.world.item.Items.DIAMOND_AXE
			&& CustomEnchants.getLevel(stack, CustomEnchantment.SHIKI_NATSUME) > 0;
	}

	private static void shikiMessage(ServerPlayer player, String category) {
		List<String> messages = FunstartMod.getInstance().getShikiMessages().get(category);
		if (messages.isEmpty()) {
			return;
		}
		String message = messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
		FunstartMod.getInstance().getActionBar().add(player, "\u00a7c\u00a7l\u56db\u5b63 \u590f\u76ee: \u00a7r\u00a7c\u00a7o" + message);
	}

	public static long explosiveCooldown(int level) {
		return Math.max(1950L - (level - 1) * 65L, 1690L);
	}

	public static long crossbowCooldown(int level, net.minecraft.world.item.ItemStack weapon) {
		long base = explosiveCooldown(level);
		double multiplier = 1.4;
		var registry = FunstartMod.getInstance().server().registryAccess()
			.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		int multishot = weapon.getEnchantments().getLevel(registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT));
		if (multishot > 0) {
			multiplier *= Math.pow(1.11, multishot);
		}
		int quickCharge = weapon.getEnchantments().getLevel(registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE));
		if (quickCharge > 0) {
			multiplier *= Math.pow(1.12, quickCharge);
		}
		return (long) (base * multiplier);
	}

	public static Map<UUID, Long> explosiveCooldowns() {
		return EXPLOSIVE_COOLDOWN;
	}

	public static Map<UUID, Long> multishotBursts() {
		return MULTISHOT_BURST;
	}

	public static Map<UUID, Integer> explosionMessages() {
		return EXPLOSION_MESSAGES;
	}

	public static long burstWindow() {
		return BURST_WINDOW_MS;
	}
}
