package open.sub.senkou;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import open.sub.main.Main;

public class SenkoPlugin implements Listener {

	private final Main plugin;

	public SenkoPlugin(Main plugin) {
		this.plugin = plugin;
	}

	public void registerRecipe() {
		ItemStack senko = new ItemStack(Material.STICK);
		ItemMeta meta = senko.getItemMeta();
		if (meta != null) {
			meta.customName(Component.text("線香花火", NamedTextColor.GREEN));
			senko.setItemMeta(meta);
		}

		NamespacedKey key = new NamespacedKey(plugin, "senko_hanabi");

		if (Bukkit.getRecipe(key) != null) {
			Bukkit.removeRecipe(key);
		}

		ShapelessRecipe recipe = new ShapelessRecipe(key, senko);
		recipe.addIngredient(Material.STICK);
		recipe.addIngredient(Material.GUNPOWDER);

		Bukkit.addRecipe(recipe);
	}

	private final Random random = new Random();

	private final Map<UUID, BukkitTask> taskMap = new HashMap<>();
	private final Map<UUID, Integer> lifetimeMap = new HashMap<>();
	private final Map<UUID, Long> startTimeMap = new HashMap<>(); // 開始時刻を記録
	private final int maxLifetimeTicks = 200; // 例：10秒 (20 ticks = 1秒)

	@EventHandler
	public void onRightClick(PlayerInteractEvent event) {
		if (event.getHand() != EquipmentSlot.HAND)
			return;

		ItemStack item = event.getItem();
		if (item == null || item.getType() != Material.STICK)
			return;

		Player player = event.getPlayer();
		UUID uuid = player.getUniqueId();

		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return;

		Component name = meta.customName();
		if (name == null)
			return;

		String plainName = PlainTextComponentSerializer.plainText().serialize(name);

		if (!plainName.equals("線香花火"))
			return;

		if (taskMap.containsKey(uuid)) {
			player.sendMessage("花火はすでに使っています！");
			return;
		}

		// アイテムを1つ減らす
		if (item.getAmount() > 1) {
			item.setAmount(item.getAmount() - 1);
		} else {
			player.getInventory().setItemInMainHand(null);
		}

		startSenkoHanabi(player);
	}

	private void startSenkoHanabi(Player player) {
		final double[] yOffset = { -0.3 };
		final float[] size = { 0.05f };
		final BukkitTask[] task = new BukkitTask[1];

		UUID uuid = player.getUniqueId();
		lifetimeMap.put(uuid, maxLifetimeTicks);
		startTimeMap.put(uuid, System.currentTimeMillis()); // 開始時刻を記録

		task[0] = Bukkit.getScheduler().runTaskTimer(Main.getInstance(), () -> {
			try {
				int lifetime = lifetimeMap.getOrDefault(uuid, 0);

				// 1/30の確率で即終了
				if (random.nextInt(300) == 0) {
					task[0].cancel();
					taskMap.remove(uuid);
					lifetimeMap.remove(uuid);
					showElapsedTime(player, uuid);
					return;
				}

				// 2tickごとに1/2の確率で寿命を2tick延長（最大maxLifetimeTicksまで）
				if (random.nextBoolean()) {
					lifetime = Math.min(lifetime + 2, maxLifetimeTicks);
				}

				if (lifetime <= 0) {
					task[0].cancel();
					taskMap.remove(uuid);
					lifetimeMap.remove(uuid);
					showElapsedTime(player, uuid);
					return;
				}

				Vector dir = player.getEyeLocation().getDirection().normalize();
				Vector right = dir.clone().crossProduct(new Vector(0, 1, 0)).normalize();

				var handPos = player.getEyeLocation().clone()
						.add(dir.multiply(0.2))
						.add(right.multiply(0.3))
						.add(0, -0.6, 0);

				if (yOffset[0] > -0.5) {
					yOffset[0] -= 0.01;
				}

				var baseLoc = handPos.clone().add(0, yOffset[0], 0);

				// サイズのランダム変動
				float oldSize = size[0];
				float delta = (random.nextFloat() * 0.04f) - 0.02f;
				size[0] += delta;

				if (size[0] < 0.05f)
					size[0] = 0.05f;
				if (size[0] > 0.3f)
					size[0] = 0.3f;

				if (Math.abs(size[0] - oldSize) > 0.001f) {
					player.getWorld().playSound(baseLoc, org.bukkit.Sound.BLOCK_FIRE_AMBIENT, 0.5f, 1.0f);
				}

				int maxFlames = 5;
				int flameCount = random.nextInt(maxFlames) + 1;

				for (int i = 0; i < flameCount; i++) {
					if (random.nextFloat() < 0.8f) {
						double rangeX = size[0] * 2.0;
						double rangeY = size[0];
						double rangeZ = size[0] * 2.0;

						double offsetX = (random.nextDouble() * 2 - 1) * rangeX;
						double offsetY = (random.nextDouble() * 2 - 1) * rangeY;
						double offsetZ = (random.nextDouble() * 2 - 1) * rangeZ;

						var flamePos = baseLoc.clone().add(offsetX, offsetY, offsetZ);

						player.getWorld().spawnParticle(
								Particle.FLAME,
								flamePos,
								1,
								0, 0, 0,
								0);
					}
				}

				// ベース位置でFLAMEパーティクル
				player.getWorld().spawnParticle(
						Particle.FLAME,
						baseLoc,
						1,
						0, 0, 0,
						0);

				// 消える条件
				if (yOffset[0] <= -0.5 && size[0] <= 0.05f) {
					task[0].cancel();
					taskMap.remove(uuid);
					lifetimeMap.remove(uuid);
					showElapsedTime(player, uuid);
				}

				lifetimeMap.put(uuid, lifetime - 1);
			} catch (Exception e) {
				e.printStackTrace();
				task[0].cancel();
				taskMap.remove(uuid);
				lifetimeMap.remove(uuid);
				showElapsedTime(player, uuid);
			}
		}, 0L, 2L); // 2tickごとに実行

		taskMap.put(uuid, task[0]);
	}

	// 稼働時間をActionBarで伝える
	private void showElapsedTime(Player player, UUID uuid) {
		long startTime = startTimeMap.getOrDefault(uuid, System.currentTimeMillis());
		long elapsedMillis = System.currentTimeMillis() - startTime;
		double elapsedSeconds = elapsedMillis / 1000.0;

		player.sendActionBar(Component.text(
				String.format("線香花火は約 %.1f 秒間燃えていました！", elapsedSeconds),
				NamedTextColor.GOLD));

		saveRecord(player.getUniqueId(), player.getName(), elapsedSeconds);

		startTimeMap.remove(uuid);
	}

	private void saveRecord(UUID uuid, String playerName, double seconds) {
		String path = "records";
		List<Map<?, ?>> records = plugin.getConfig().getMapList(path);

		Map<String, Object> entry = new HashMap<>();
		entry.put("player", playerName);
		entry.put("uuid", uuid.toString());
		entry.put("seconds", seconds);
		entry.put("timestamp", System.currentTimeMillis());

		records.add(entry);

		// 最新30件だけにする
		if (records.size() > 30) {
			records = records.subList(records.size() - 30, records.size());
		}

		plugin.getConfig().set(path, records);

		updateTopRecords(uuid, playerName, seconds);

		plugin.saveConfig();
	}

	private void updateTopRecords(UUID uuid, String playerName, double seconds) {
		String path = "top";
		List<Map<?, ?>> top = plugin.getConfig().getMapList(path);

		boolean updated = false;
		for (Map<?, ?> eRaw : top) {
			@SuppressWarnings("unchecked")
			Map<String, Object> e = (Map<String, Object>) eRaw;
			if (uuid.toString().equals(e.get("uuid"))) {
				double old = ((Number) e.get("seconds")).doubleValue();
				if (seconds > old) {
					e.put("seconds", seconds);
					e.put("player", playerName);
				}
				updated = true;
				break;
			}
		}

		// 新しいプレイヤーなら追加
		if (!updated) {
			Map<String, Object> entry = new HashMap<>();
			entry.put("player", playerName);
			entry.put("uuid", uuid.toString());
			entry.put("seconds", seconds);
			entry.put("timestamp", System.currentTimeMillis());
			top.add(entry);
		}

		// 秒数が多い順にソート
		top.sort((a, b) -> {
			double sa = ((Number) a.get("seconds")).doubleValue();
			double sb = ((Number) b.get("seconds")).doubleValue();
			return Double.compare(sb, sa);
		});

		// トップ10件だけにする
		if (top.size() > 10) {
			top = top.subList(0, 10);
		}

		plugin.getConfig().set(path, top);
	}

	@EventHandler
	public void onPlayerMove(PlayerMoveEvent event) {
		Player player = event.getPlayer();
		UUID uuid = player.getUniqueId();

		if (lifetimeMap.containsKey(uuid)) {
			int lifetime = lifetimeMap.get(uuid);
			lifetime = Math.max(0, lifetime - 5);
			lifetimeMap.put(uuid, lifetime);
		}
	}
}
