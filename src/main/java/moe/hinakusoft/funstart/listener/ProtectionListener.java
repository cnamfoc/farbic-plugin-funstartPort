package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.ServerSettings;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class ProtectionListener {
	private ProtectionListener() {
	}

	public static void registerEvents() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(ProtectionListener::allowDamage);
		AttackEntityCallback.EVENT.register(ProtectionListener::attackEntity);
	}

	private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		ServerSettings settings = FunstartMod.getInstance().getServerSettings();
		if (settings.isPlayersInvulnerable() && entity instanceof ServerPlayer player) {
			return isOp(player.getGameProfile());
		}
		if (settings.isArmorStandsProtected() && entity instanceof ArmorStand) {
			if (source.getEntity() instanceof Player player) {
				return isOp(player.getGameProfile());
			}
		}
		return true;
	}

	private static InteractionResult attackEntity(Player player, Level level, net.minecraft.world.InteractionHand hand,
												  Entity entity, net.minecraft.world.phys.EntityHitResult hit) {
		ServerSettings settings = FunstartMod.getInstance().getServerSettings();
		if (settings.isArmorStandsProtected() && entity instanceof ArmorStand && !isOp(player.getGameProfile())) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u76d4\u7532\u67b6\u53d7\u5230\u4fdd\u62a4\uff0c\u65e0\u6cd5\u7834\u574f"));
			return InteractionResult.FAIL;
		}
		if (settings.isItemFramesProtected() && (entity instanceof ItemFrame || entity instanceof net.minecraft.world.entity.decoration.GlowItemFrame)
			&& !isOp(player.getGameProfile())) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u7269\u54c1\u5c55\u793a\u6846\u53d7\u5230\u4fdd\u62a4\uff0c\u65e0\u6cd5\u7834\u574f"));
			return InteractionResult.FAIL;
		}
		return InteractionResult.PASS;
	}

	private static boolean isOp(com.mojang.authlib.GameProfile profile) {
		MinecraftServer server = FunstartMod.getInstance().server();
		return server != null && server.getPlayerList().isOp(new NameAndId(profile));
	}
}
