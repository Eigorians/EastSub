package open.sub.transform;

import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import open.sub.main.Main;

public class Savelocations {

	private ConcurrentHashMap<Vector, BlockData> map = new ConcurrentHashMap<Vector, BlockData>();

	private ConcurrentHashMap<Vector, UUID> displays = new ConcurrentHashMap<Vector, UUID>();

	private BukkitTask task;
	private BukkitTask task2;

	Location center;
	Location pos1;
	Location pos2;

	boolean canseefromyou = true;

	boolean nametag = true;

	boolean hide = true;

	double scale = 1;

	boolean active = true;

	float yaw = 0;

	private double highest = 0;

	double setY = 0;

	TextDisplay text = null;

	boolean sneak = false;

	boolean kotei = false;

	public Savelocations(UUID uuid) {
		this.uuid = uuid;
	}

	public boolean setcenter(Location location) {
		if (location == null || pos1 == null || pos2 == null) {
			return false;
		}
		center = location;
		return true;
	}

	public void resetpos() {
		pos1 = null;
		pos2 = null;
	}

	public boolean setpos(Location location) {
		canceltask();
		if (pos1 == null) {
			pos1 = location;
			return true;
		} else if (pos2 == null) {
			pos2 = location;
			return false;
		} else {
			pos1 = location;
			pos2 = null;
			return true;
		}
	}

	public void cansee(Player player) {
		for (UUID uuid : displays.values()) {
			if (!canseefromyou) {
				BlockDisplay blockDisplay = (BlockDisplay) Bukkit.getEntity(uuid);
				if (blockDisplay != null) {
					player.hideEntity(Main.getInstance(), blockDisplay);
				}
			}
		}
		if (nametag) {
			if (text != null) {
				player.hideEntity(Main.getInstance(), text);
			}
		}
	}

	public boolean set() {
		map.clear();

		int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
		int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
		int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
		int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
		int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
		int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());

		if (!pos1.getWorld().equals(pos2.getWorld())) {
			return false;
		}

		highest = scale / (maxY - minY + 1);

		World world = pos1.getWorld();

		int cx = (int) center.getX();
		int cy = (int) center.getY();
		int cz = (int) center.getZ();

		double radYaw = Math.toRadians(yaw); // yawをラジアンに変換
		double cosYaw = Math.cos(radYaw);
		double sinYaw = Math.sin(radYaw);

		int i = 0;

		for (int x = minX; x <= maxX; x++) {
			for (int y = minY; y <= maxY; y++) {
				for (int z = minZ; z <= maxZ; z++) {
					Block block = world.getBlockAt(x, y, z);

					if (!block.getType().isAir() || !block.getType().equals(Material.TORCH)
							|| !block.getType().equals(Material.WALL_TORCH)) {

						if (i > 2000) {
							return false;
						}

						i++;
						double relX = (x - cx) * highest;
						double relY = (y - cy) * highest;
						double relZ = (z - cz) * highest;

						// Y軸を中心に回転を適用
						double rotatedX = relX * cosYaw - relZ * sinYaw;
						double rotatedZ = relX * sinYaw + relZ * cosYaw;

						if (rotatedX > 80 || rotatedX < -80 || rotatedZ > 80 || rotatedZ < -80) {
							return false;
						}

						// 回転後の位置を保存
						map.put(new Vector(rotatedX, relY, rotatedZ), block.getBlockData());
					}
				}
			}
		}
		return true;
	}

	public void canceltask() {

		Player player = Bukkit.getPlayer(uuid);
		if (player != null && player.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
			player.removePotionEffect(PotionEffectType.INVISIBILITY);
		}

		for (UUID uuid : displays.values()) {
			BlockDisplay blockDisplay = (BlockDisplay) Bukkit.getEntity(uuid);
			if (blockDisplay != null) {
				blockDisplay.remove();
			}
		}
		displays.clear();
		if (task != null) {
			task.cancel();
		}
		if (task2 != null) {
			task2.cancel();
		}
		if (text != null) {
			text.remove();
			text = null;
		}

		active = false;

	}

	UUID uuid;

	public void update(Player player) {

		if (active) {
			if (hide) {
				PotionEffect invisibilityEffect = new PotionEffect(PotionEffectType.INVISIBILITY,
						Integer.MAX_VALUE,
						1, true,
						true);
				player.addPotionEffect(invisibilityEffect);
			}
			canceltask();
			run(player.getUniqueId());
		}
	}

	public boolean isready() {
		if (center == null || pos1 == null || pos2 == null
				|| !pos1.getWorld().equals(pos2.getWorld()) || !pos1.getWorld().equals(center.getWorld()) || !set()) {
			return false;
		}
		return true;
	}

	public boolean run(final UUID uuid) {

		if (!isready()) {
			return false;
		}

		canceltask();

		final Player player = Bukkit.getPlayer(uuid);

		if (player == null) {
			return false;
		}

		if (hide) {
			PotionEffect invisibilityEffect = new PotionEffect(PotionEffectType.INVISIBILITY,
					Integer.MAX_VALUE,
					1, true,
					true);
			player.addPotionEffect(invisibilityEffect);
		}

		spawnBlock(player);

		Location location = player.getLocation();

		if (nametag && hide) {
			text = (TextDisplay) location.getWorld().spawnEntity(location, EntityType.TEXT_DISPLAY);
			text.setBillboard(Billboard.CENTER);
			text.text(Component.text(player.getName(), NamedTextColor.WHITE));
			Transformation t = text.getTransformation();
			t.getScale().set(1);
			text.setTransformation(t);
			player.hideEntity(Main.getInstance(), text);
		}

		active = true;

		return true;
	}

	public void up(Player player) {

		if (player != null && player.isOnline()) {
			if (text != null) {
				if (sneak) {
					text.customName(Component.text(player.getName(), NamedTextColor.GRAY));
				} else {
					text.customName(Component.text(player.getName(), NamedTextColor.WHITE));
				}
				Location location = player.getLocation().clone();
				location.setY(location.getY() + scale + 0.5);
				text.teleport(location);
			}
			updateBlockDisplays(player);
		} else {
			canceltask();
		}
	}

	private void updateBlockDisplays(Player player) {

		if (displays.size() == 0) {
			return;
		}

		if (player != null && player.isOnline()) {
			float playerYaw = player.getLocation().getYaw(); // プレイヤーの向き（yaw）を取得

			Location playerlocation = player.getLocation().clone();

			if (kotei) {
				playerlocation = playerlocation.getBlock().getLocation();

				playerlocation.add(0.5, 0, 0.5);
			}

			Location l = playerlocation.clone();

			l.setY(l.getY() + setY);

			if (sneak && !kotei) {
				l.setY(l.getY() - (highest / 10));
			}

			for (Entry<Vector, UUID> entry : displays.entrySet()) {
				BlockDisplay blockDisplay = (BlockDisplay) Bukkit.getEntity(entry.getValue());
				if (blockDisplay != null) {
					Location targetLocation = l.clone();

					targetLocation.add(entry.getKey()); // 相対位置を追加

					Vector offset = targetLocation.toVector().subtract(playerlocation.toVector());

					Location location = playerlocation.clone();

					if (kotei) {
						location.setYaw(0);
					} else {
						offset = rotateAroundY(offset, playerYaw);
					}

					location.setPitch(0);

					targetLocation = location.clone().add(offset);

					blockDisplay.teleport(targetLocation);
				}
			}
		}
	}

	private Vector rotateAroundY(Vector vector, float yaw) {
		double rad = Math.toRadians(yaw); // yawをラジアンに変換
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);

		double x = vector.getX() * cos - vector.getZ() * sin;
		double z = vector.getX() * sin + vector.getZ() * cos;

		return new Vector(x, vector.getY(), z); // 回転させたベクトルを返す
	}

	private void spawnBlock(Player player) {
		Location l = player.getLocation().clone();
		l.setPitch(0);
		l.setYaw(yaw);

		for (Entry<Vector, BlockData> entry : map.entrySet()) {
			Location location = l.clone();
			location.add(entry.getKey());
			BlockDisplay blockDisplay = (BlockDisplay) location.getWorld().spawnEntity(location,
					EntityType.BLOCK_DISPLAY);
			blockDisplay.customName(Component.text("Transform"));
			if (!canseefromyou) {
				player.hideEntity(Main.getInstance(), blockDisplay);
			}
			Transformation transformation = blockDisplay.getTransformation();
			transformation.getTranslation().set(-0.5 * highest, 0, -0.5 * highest);
			transformation.getScale().set(highest);
			blockDisplay.setTransformation(transformation);
			blockDisplay.setBlock(entry.getValue());

			displays.put(entry.getKey(), blockDisplay.getUniqueId());
		}

		up(player);
	}

}
