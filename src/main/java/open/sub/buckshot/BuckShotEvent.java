package open.sub.buckshot;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import open.sub.main.Main;

public class BuckShotEvent implements Listener {

	@EventHandler
	public void onCrossbowStartUse(PlayerInteractEvent event) {
		Action action = event.getAction();
		Player player = event.getPlayer();
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK)
			return;
		ItemStack item = player.getInventory().getItemInMainHand();
		if (item == null || item.getType() != Material.CROSSBOW)
			return;

		ItemMeta meta = item.getItemMeta();
		if (meta == null || BuckShotItems.checkCrossbow(meta))
			return;

		BuckShot game = BuckShotManager.getGame();
		if (game == null)
			return;

		if (item != null && item.getType() == Material.CROSSBOW) {
			player.getWorld().playSound(player.getLocation(), Sound.BLOCK_IRON_DOOR_CLOSE, 3.0f, 0.5f);
		}
	}

	@EventHandler
	public void onCrossbowStartUse(PlayerSwapHandItemsEvent event) {
		if (BuckShotManager.game != null) {
			BuckShotManager.game.updatedisplay();
		}
	}

	@EventHandler
	public void onCrossbowShoot(EntityShootBowEvent event) {
		if (!(event.getEntity() instanceof Player))
			return;
		Player player = (Player) event.getEntity();
		ItemStack item = event.getBow();
		if (item == null || item.getType() != Material.CROSSBOW)
			return;

		ItemMeta meta = item.getItemMeta();
		if (meta == null || !(BuckShotItems.checkCrossbow(meta)))
			return;

		BuckShot game = BuckShotManager.getGame();
		if (game == null)
			return;

		if (!player.equals(game.getCurrentPlayer())) {
			player.sendMessage("§cあなたのターンではありません！");
			event.setCancelled(true);
			return;
		}

		event.setCancelled(true);
		player.getInventory().setItemInMainHand(null);

		float pitch = player.getLocation().getPitch();
		boolean self = pitch < -80;

		boolean hit = game.shoot(self);

		double damage = BuckShotManager.damage;

		if (item.containsEnchantment(Enchantment.QUICK_CHARGE)) {
			damage = damage * 2;
		}

		if (hit) {
			player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation(), 1, 0.1, 0.1, 0.1, 0.01);
			player.getWorld().playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 5.0f, 0.1f);
			if (self) {
				// カスタムダメージを適用
				player.damage(damage, player);
				player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 4));
				player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 100, 4));
				player.sendMessage("§cバン！ 実弾だった... 自分を撃ちました。");
				player.getWorld().spawnParticle(Particle.DUST, player.getEyeLocation(), 20, 0.3, 0.3, 0.3, 0,
						new Particle.DustOptions(org.bukkit.Color.RED, 1.0f));
			} else {
				Player target = getPlayerInLineOfSight(player, 50.0);
				if (target != null && game.getPlayers().contains(target)) {
					// カスタムダメージを適用
					target.damage(damage, player);
					target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 4));
					target.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 100, 4));
					Vector knockback = player.getEyeLocation().getDirection().clone().normalize().multiply(0.6);
					knockback.setY(0.2);
					target.setVelocity(knockback);
					target.getWorld().spawnParticle(Particle.WHITE_SMOKE, target.getLocation().add(0, 1, 0), 50, 0.5,
							0.5, 0.5, 0.1);
					player.sendMessage("§cバン！ 実弾で " + target.getName() + " を撃ちました！");
					target.sendMessage("§c" + player.getName() + " に実弾で撃たれました！");
					spawnBulletTrail(player, target.getEyeLocation(), 50.0);
				} else {
					player.sendMessage("§cバン！ 実弾だったが、誰も撃てなかった。");
					spawnBulletTrail(player, null, 50.0);
				}
			}
		} else {
			player.getWorld().playSound(player.getLocation(), Sound.BLOCK_LEVER_CLICK, 1.0f, 1.0f);
			player.sendMessage("§7カチッ... 空砲だった！");
		}
		game.updatedisplay();
	}

	@EventHandler
	public void onDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player))
			return;

		Player player = (Player) event.getEntity();
		BuckShot game = BuckShotManager.getGame();
		if (game == null || !game.getPlayers().contains(player))
			return;

		// 体力更新
		new BukkitRunnable() {
			@Override
			public void run() {
				game.updatePlayerHealth();
			}
		}.runTaskLater(Main.getInstance(), 1L); // ダメージ後の体力更新を少し遅延
	}

	@EventHandler
	public void onDeath(PlayerDeathEvent event) {
		Player player = event.getEntity();
		BuckShot game = BuckShotManager.getGame();
		if (game != null && game.getPlayers().contains(player)) {
			game.removePlayer(player);
		}
		if (game != null && game.iseend())
			return;
		BuckShotItems.removeBuckShotItems(player);
	}

	// 弾道パーティクル
	private void spawnBulletTrail(Player shooter, Location targetLocation, double maxDistance) {
		Location start = shooter.getEyeLocation();
		Vector direction = shooter.getEyeLocation().getDirection();
		World world = shooter.getWorld();

		double stepSize = 0.5;
		double distance = (targetLocation != null) ? start.distance(targetLocation) : maxDistance;

		for (double d = 0; d <= distance; d += stepSize) {
			Location point = start.clone().add(direction.clone().multiply(d));
			world.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0,
					new Particle.DustOptions(Color.RED, 0.8f));
			world.spawnParticle(Particle.SMOKE, point, 1, 0.1, 0.1, 0.1, 0.01);
		}

		if (targetLocation != null) {
			world.spawnParticle(Particle.CRIT, targetLocation, 20, 0.3, 0.3, 0.3, 0.1);
		}
	}

	private Player getPlayerInLineOfSight(Player shooter, double maxDistance) {
		Vector direction = shooter.getEyeLocation().getDirection();
		RayTraceResult result = shooter.getWorld().rayTraceEntities(
				shooter.getEyeLocation(),
				direction,
				maxDistance,
				0.5,
				entity -> entity instanceof Player && entity != shooter && !entity.isDead());
		return (result != null && result.getHitEntity() instanceof Player) ? (Player) result.getHitEntity() : null;
	}
}