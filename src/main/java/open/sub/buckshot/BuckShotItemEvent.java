package open.sub.buckshot;

import java.util.List;
import java.util.Random;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.BroadcastUtil;
import open.sub.buckshot.utils.MessageSender;
import open.sub.buckshot.utils.TitleUtil;
import open.sub.main.Main;

public class BuckShotItemEvent implements Listener {

	private final Random random = new Random();

	@EventHandler
	public void onItemClick(PlayerInteractEvent event) {
		if (!event.getAction().equals(Action.RIGHT_CLICK_AIR) && !event.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
			return;
		}

		Player player = event.getPlayer();
		ItemStack item = event.getItem();
		if (item == null || !BuckShotItems.isBuckShotItem(item)) {
			return;
		}

		BuckShot game = BuckShotManager.getGame();
		if (game == null || game.getCurrentPlayer() != player) {
			player.sendMessage(ChatColor.RED + "あなたのターンではありません");
			return;
		}

		ItemMeta meta = item.getItemMeta();
		if (meta == null || !meta.hasDisplayName()) {
			return;
		}

		String itemName = PlainTextComponentSerializer.plainText().serialize(meta.displayName());

		switch (itemName) {
		case "エンチャントの本":
			enchantBullet(player);
			break;
		case "スコープ":
			checkNextBullet(player);
			break;
		case "メモの切れ端":
			revealBullet(player);
			break;
		case "手錠":
			if (!handcuffPlayer(player)) {
				event.setCancelled(true);
				return;
			}
			break;
		case "ドロッパー":
			extractBullet(player);
			break;
		default:
			return;
		}
		event.setCancelled(true);
		item.setAmount(item.getAmount() - 1);
	}

	private void removeItem(Player player, ItemStack item) {
		ItemStack itemToRemove = item.clone();
		itemToRemove.setAmount(1); // 1つだけ削除
		player.getInventory().removeItem(itemToRemove);
		player.updateInventory(); // インベントリを更新
	}

	@EventHandler
	public void onItemConsume(PlayerItemConsumeEvent event) {
		Player player = event.getPlayer();
		ItemStack item = event.getItem();
		if (!BuckShotItems.isBuckShotItem(item)) {
			return;
		}

		BuckShot game = BuckShotManager.getGame();
		if (game == null || game.getCurrentPlayer() != player) {
			player.sendMessage(ChatColor.RED + "あなたのターンではありません");
			event.setCancelled(true);
			return;
		}

		ItemMeta meta = item.getItemMeta();
		if (meta == null || !meta.hasDisplayName()) {
			return;
		}

		String itemName = PlainTextComponentSerializer.plainText().serialize(meta.customName());
		switch (itemName) {
		case "ポーション":
			event.setCancelled(true);
			healPlayer(player);
			removeItem(player, item);
			break;
		case "期限切れの薬":
			event.setCancelled(true);
			riskyPotion(player);
			removeItem(player, item);
			break;
		}
	}

	private void enchantBullet(Player player) {
		BuckShot game = BuckShotManager.getGame();
		if (game == null) {
			return;
		}
		player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 3F, 1.5F);
		BroadcastUtil.broadcastMessage(ChatColor.YELLOW + player.getName() + "が" + ChatColor.RED + "エンチャントの本"
				+ ChatColor.YELLOW + "を使用した(次の弾の威力を強化)");
		for (ItemStack item : player.getInventory().getContents()) {
			if (item != null && item.getType() == Material.CROSSBOW) {
				ItemMeta meta = item.getItemMeta();
				if (meta != null && meta.displayName().toString().startsWith("§c【クロスボウ】")) {
					if (!meta.hasEnchant(Enchantment.QUICK_CHARGE)) {
						meta.addEnchant(Enchantment.QUICK_CHARGE, 1, true);
						item.setItemMeta(meta);
					}
				}
			}
		}
		player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0), 20, 0.5,
				0.5,
				0.5, 0);
		player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 10, 0.3, 0.3,
				0.3, 0.02);
	}

	private void checkNextBullet(Player player) {
		BuckShot game = BuckShotManager.getGame();
		player.getWorld().playSound(player.getLocation(), Sound.ITEM_SPYGLASS_USE, 3F, 1F);
		if (game != null) {
			BroadcastUtil.broadcastMessage(ChatColor.YELLOW + player.getName() + "が" + ChatColor.YELLOW + "スコープ"
					+ ChatColor.YELLOW + "を使用した(次の弾を確認)");
			boolean isLive = game.getNextBullet();
			MessageSender.sendOneByOne(
					player,
					ChatColor.YELLOW + "次の弾は/..." + (isLive ? ChatColor.RED + "実弾" : ChatColor.GRAY + "空砲") + "だ。",
					true);
		}
	}

	private void healPlayer(Player player) {
		BuckShot game = BuckShotManager.getGame();
		player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WANDERING_TRADER_DRINK_MILK, 3F, 1F);
		BroadcastUtil.broadcastMessage(
				ChatColor.YELLOW + player.getName() + "が" + ChatColor.GREEN + "ポーション" + ChatColor.YELLOW
						+ "を使用した(体力を回復)");
		double newHealth = Math.min(
				player.getHealth() + BuckShotManager.damage,
				player.getAttribute(Attribute.MAX_HEALTH).getValue());
		player.setHealth(newHealth);
		BroadcastUtil.broadcastMessage(ChatColor.GREEN + "体力が" + BuckShotManager.damage + "回復した");
		sendTitleMessage(player, ChatColor.GREEN + "回復", ChatColor.GRAY + "+" + BuckShotManager.damage + "HP");
		player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5,
				0.5, 0);
		if (game != null) {
			game.updatePlayerHealth();
		}
		BuckShotManager.game.updatePlayerHealth();
	}

	private void riskyPotion(Player player) {
		player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 3F, 0.1F);
		BuckShot game = BuckShotManager.getGame();
		BroadcastUtil.broadcastMessage(
				ChatColor.YELLOW + player.getName() + "が" + ChatColor.RED + "期限切れの薬" + ChatColor.YELLOW
						+ "を使用した(体力回復かダメージ)");
		new BukkitRunnable() {
			@Override
			public void run() {
				if (random.nextBoolean()) {
					double newHealth = Math.min(
							player.getHealth() + (BuckShotManager.damage * 2),
							player.getAttribute(Attribute.MAX_HEALTH).getValue());
					player.setHealth(newHealth);
					BroadcastUtil.broadcastMessage(ChatColor.GREEN + "体力が" + (BuckShotManager.damage * 2) + "回復した");
					sendTitleMessage(player, ChatColor.GREEN + "大回復",
							ChatColor.GRAY + "+" + (BuckShotManager.damage * 2) + "HP");
					player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5,
							0.5, 0);
					BuckShotManager.game.updatePlayerHealth();
				} else {
					player.damage(BuckShotManager.damage);
					BroadcastUtil.broadcastMessage(ChatColor.RED + "薬が腐っていた" + BuckShotManager.damage + "ダメージを受けた...");
					sendTitleMessage(player, ChatColor.RED + "腐敗",
							ChatColor.GRAY + "-" + BuckShotManager.damage + "HP");
					player.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, player.getLocation().add(0, 1, 0), 20,
							0.5,
							0.5,
							0.5, 0);
					player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 10, 0.3, 0.3,
							0.3, 0.02);
				}
			}
		}.runTaskLater(Main.getInstance(), 80L);
		if (game != null) {
			game.updatePlayerHealth();
		}
	}

	private void revealBullet(Player player) {
		BuckShot game = BuckShotManager.getGame();
		player.getWorld().playSound(player.getLocation(), Sound.ENTITY_SNOW_GOLEM_DEATH, 3F, 0.1F);
		if (game != null) {
			BroadcastUtil.broadcastMessage(ChatColor.YELLOW + player.getName() + "が" + ChatColor.AQUA + "メモの切れ端"
					+ ChatColor.YELLOW + "を使用した(ランダムな弾を確認)");
			List<Boolean> bullets = game.getBullets();
			synchronized (bullets) {
				if (!bullets.isEmpty()) {
					int index = random.nextInt(bullets.size());
					boolean isLive = bullets.get(index);
					String message = ChatColor.AQUA + "" + (index + 1) + "発目の弾は/..."
							+ (isLive ? ChatColor.RED + "実弾" : ChatColor.GRAY + "空砲") + "だ。";
					MessageSender.sendOneByOne(player, message, true);
					player.getWorld().spawnParticle(Particle.CRIMSON_SPORE, player.getLocation().add(0, 1, 0), 20, 0.5,
							0.5,
							0.5, 0);
					player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 10, 0.3, 0.3,
							0.3, 0.02);
				} else {
					player.sendMessage(ChatColor.AQUA + "弾の情報が得られなかった。");
					sendTitleMessage(player, ChatColor.AQUA + "情報なし", ChatColor.GRAY + "弾が残っていない");
				}
			}
		}
	}

	private boolean handcuffPlayer(Player player) {
		BuckShot game = BuckShotManager.getGame();
		if (game != null) {
			Player target = getPlayerInLineOfSight(player, 20);
			if (target != null) {
				game.handcuffPlayer(target);
				BroadcastUtil.broadcastMessage(ChatColor.YELLOW + target.getName() + "が拘束され、次のターンをスキップする");
				sendTitleMessage(player, ChatColor.DARK_RED + "拘束", ChatColor.GRAY + target.getName() + "を封じた");
				sendTitleMessage(target, ChatColor.DARK_RED + "手錠", ChatColor.GRAY + "次のターンをスキップ");
				player.getWorld().playSound(player.getLocation(), Sound.BLOCK_CHAIN_BREAK, 3F, 0.5F);
				player.getWorld().spawnParticle(Particle.EGG_CRACK, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5,
						0.5, 0);
				player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 10, 0.3, 0.3,
						0.3, 0.02);
				return true;
			} else {
				player.sendMessage(ChatColor.DARK_RED + "拘束する相手がいない。プレイヤーに視点を合わせて使用");
			}
			return false;
		}
		return false;
	}

	private Player getPlayerInLineOfSight(Player player, double maxDistance) {
		if (player == null) {
			return null;
		}

		// 視線方向のレイトレース
		RayTraceResult result = player.getWorld().rayTraceEntities(
				player.getEyeLocation(),
				player.getEyeLocation().getDirection(),
				maxDistance,
				0.5, // 視線範囲の許容誤差
				entity -> entity instanceof Player && entity != player);

		if (result != null && result.getHitEntity() instanceof Player) {
			return (Player) result.getHitEntity();
		}
		return null;
	}

	private void extractBullet(Player player) {
		player.getWorld().playSound(player.getLocation(), Sound.BLOCK_IRON_TRAPDOOR_OPEN, 3F, 0.7F);
		BuckShot game = BuckShotManager.getGame();
		if (game != null) {
			BroadcastUtil.broadcastMessage(ChatColor.YELLOW + player.getName() + "が" + ChatColor.DARK_RED + "ドロッパー"
					+ ChatColor.YELLOW + "を使用した(次の弾を取り出す)");
			boolean isLive = game.extractNextBullet();
			MessageSender.sendOneByOne(
					player,
					ChatColor.DARK_RED + "取り出した弾は/..." + (isLive ? ChatColor.RED + "実弾" : ChatColor.GRAY + "空砲")
							+ "だった。",
					true);
		}
	}

	public void sendTitleMessage(Player player, String title, String subtitle) {
		TitleUtil.sendTitle(player, title, subtitle, 10, 40, 10);
	}
}