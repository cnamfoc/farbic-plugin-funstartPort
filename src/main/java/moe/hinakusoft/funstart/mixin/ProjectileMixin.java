package moe.hinakusoft.funstart.mixin;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.listener.CustomEnchantListener;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.util.CustomEnchants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
	@Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
	private void funstart$onHit(HitResult hit, CallbackInfo ci) {
		Projectile projectile = (Projectile) (Object) this;
		if (!(projectile.getOwner() instanceof ServerPlayer player)) {
			return;
		}
		if (!(projectile.level() instanceof ServerLevel level)) {
			return;
		}
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() == player) {
			projectile.discard();
			ci.cancel();
			return;
		}

		int enchantLevel = CustomEnchants.getHighestLevel(player, CustomEnchantment.EXPLOSIVE_THROW);
		if (enchantLevel <= 0) {
			return;
		}

		ItemStack weapon = player.getMainHandItem();
		boolean crossbow = weapon.getItem() == Items.CROSSBOW;
		var registry = FunstartMod.getInstance().server().registryAccess()
			.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		boolean multishot = crossbow && weapon.getEnchantments().getLevel(
			registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT)) > 0;
		UUID uuid = player.getUUID();
		long now = System.currentTimeMillis();
		boolean explode = false;

		Map<UUID, Long> cooldowns = CustomEnchantListener.explosiveCooldowns();
		Map<UUID, Long> bursts = CustomEnchantListener.multishotBursts();

		if (multishot) {
			Long lastBurst = bursts.get(uuid);
			if (lastBurst != null && now - lastBurst < CustomEnchantListener.burstWindow()) {
				bursts.put(uuid, now);
				explode = true;
			} else {
				long cooldown = CustomEnchantListener.crossbowCooldown(enchantLevel, weapon);
				Long lastUse = cooldowns.get(uuid);
				if (lastUse == null || now - lastUse >= cooldown) {
					cooldowns.put(uuid, now);
					bursts.put(uuid, now);
					CustomEnchantListener.explosionMessages().remove(uuid);
					explode = true;
				}
			}
		} else {
			long cooldown = crossbow
				? CustomEnchantListener.crossbowCooldown(enchantLevel, weapon)
				: CustomEnchantListener.explosiveCooldown(enchantLevel);
			Long lastUse = cooldowns.get(uuid);
			if (lastUse != null && now - lastUse < cooldown) {
				FunstartMod.getInstance().getActionBar().add(player,
					"\u00a75[\u7206\u88c2\u6295\u63b7] \u00a7c\u51b7\u5374\u4e2d (" + ((cooldown - (now - lastUse)) / 1000 + 1) + "s)");
				projectile.discard();
				ci.cancel();
				return;
			}
			cooldowns.put(uuid, now);
			CustomEnchantListener.explosionMessages().remove(uuid);
			explode = true;
		}

		if (explode) {
			explode(player, projectile, level, hit.getLocation(), enchantLevel);
		}
		projectile.discard();
		ci.cancel();
	}

	private static void explode(ServerPlayer player, Projectile projectile, ServerLevel level, Vec3 location, int enchantLevel) {
		FunstartMod mod = FunstartMod.getInstance();
		if (!mod.getServerSettings().isAllowExplosiveThrow()) {
			return;
		}
		ClaimRegion claim = mod.getClaimManager().getClaimAt(level, BlockPos.containing(location));
		if (claim != null && !claim.isAllowExplosiveThrow()) {
			return;
		}

		float power = (0.3f + (enchantLevel - 1) * 0.3f) * 1.35f;
		level.explode(projectile, location.x, location.y, location.z, 0.0f, net.minecraft.world.level.Level.ExplosionInteraction.NONE);

		double radius = power * 2.5;
		double maxDamage = (6.0 + enchantLevel * 2.0) * 1.35;
		AABB box = new AABB(location.x - radius, location.y - radius, location.z - radius,
			location.x + radius, location.y + radius, location.z + radius);
		var targets = level.getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
			entity -> !entity.equals(player) && !(entity instanceof Villager)
				&& !(entity instanceof Cat) && !(entity instanceof Wolf));
		for (LivingEntity target : targets) {
			double distance = Math.sqrt(target.distanceToSqr(location));
			double damage = maxDamage * Math.max(0, 1 - distance / radius);
			if (damage < 1) {
				continue;
			}
			if (target instanceof ServerPlayer) {
				damage *= 0.65;
			}
			target.hurtServer(level, level.damageSources().explosion(projectile, player), (float) damage);
		}

		UUID uuid = player.getUUID();
		int count = CustomEnchantListener.explosionMessages().merge(uuid, 1, Integer::sum);
		if (count <= 10) {
			FunstartMod.getInstance().getActionBar().add(player, "\u00a75[\u7206\u88c2\u6295\u63b7] \u00a7a\u7206\u70b8!");
		} else if (count == 11) {
			FunstartMod.getInstance().getActionBar().add(player, "\u00a75[\u7206\u88c2\u6295\u63b7] \u00a7c*...");
		}
	}

	@Inject(method = "shoot", at = @At("TAIL"))
	private void funstart$denseShot(double x, double y, double z, float power, float uncertainty, CallbackInfo ci) {
		Projectile projectile = (Projectile) (Object) this;
		if (!(projectile.getOwner() instanceof ServerPlayer player)) {
			return;
		}
		int level = CustomEnchants.getHighestLevel(player, CustomEnchantment.DENSE_SHOT);
		if (level <= 0) {
			return;
		}
		ItemStack weapon = player.getMainHandItem();
		if (weapon.getItem() != Items.CROSSBOW) {
			return;
		}
		var registry = FunstartMod.getInstance().server().registryAccess()
			.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		if (weapon.getEnchantments().getLevel(
			registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT)) <= 0) {
			return;
		}
		double convergence = level / 10.0;
		Vec3 aim = player.getLookAngle().normalize();
		Vec3 velocity = projectile.getDeltaMovement();
		double speed = velocity.length();
		if (speed < 0.1) {
			return;
		}
		Vec3 direction = velocity.normalize().scale(1 - convergence).add(aim.scale(convergence)).normalize();
		projectile.setDeltaMovement(direction.scale(speed));
	}
}
