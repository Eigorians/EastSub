package open.sub.buckshot.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;

import open.sub.buckshot.BuckShotItems;
import open.sub.buckshot.BuckShotManager;

public class ItemDisplayAbovePlayer {
	private final Map<UUID, List<ItemDisplay>> playerDisplays = new HashMap<>();
	private final Map<UUID, List<ItemStack>> playerLastInventory = new HashMap<>();

	public void updateItemDisplays(Player player) {
		UUID playerId = player.getUniqueId();
		List<ItemDisplay> displays = playerDisplays.getOrDefault(playerId, new ArrayList<>());
		List<ItemStack> currentItems = new ArrayList<>();
		ItemStack heldItem = player.getInventory().getItemInMainHand();
		Location center = BuckShotManager.getcenter(); // 中心位置
		double offsetY = 3.0; // 頭上の高さ
		double spacing = 0.5; // アイテム間隔

		// ワールドチェック
		if (!player.getWorld().equals(center.getWorld())) {
			return; // 異なるワールドの場合は処理をスキップ
		}

		// インベントリ取得
		for (ItemStack item : player.getInventory().getContents()) {
			if (item != null && !item.getType().isAir() && BuckShotItems.isBuckShotItem(item)
					&& !item.getType().equals(Material.ARROW)) {
				currentItems.add(item.clone());
			}
		}

		// インベントリ変更チェック
		List<ItemStack> lastItems = playerLastInventory.getOrDefault(playerId, new ArrayList<>());
		boolean inventoryChanged = !areInventoriesEqual(currentItems, lastItems);

		if (inventoryChanged) {
			// 既存の表示をクリア
			for (ItemDisplay display : displays) {
				display.remove();
			}
			displays.clear();

			// 中心への方向ベクトルを計算
			Location playerLoc = player.getLocation();
			Vector direction = center.toVector().subtract(playerLoc.toVector()).setY(0).normalize();
			Vector perpendicular = new Vector(-direction.getZ(), 0, direction.getX()).normalize();

			// アイテムを頭上に配置
			double startOffset = -(currentItems.size() - 1) * spacing / 2.0;
			for (int i = 0; i < currentItems.size(); i++) {
				ItemStack item = currentItems.get(i);
				ItemDisplay display = player.getWorld().spawn(playerLoc, ItemDisplay.class, d -> {
					d.setItemStack(item);
					d.setPersistent(true);
					d.setBillboard(Billboard.CENTER);
					Transformation transformation = d.getTransformation();
					transformation.getScale().set(0.5f);
					d.setTransformation(transformation);
					d.setGlowing(heldItem != null && heldItem.equals(item));
				});

				double offset = startOffset + (i * spacing);
				Vector offsetVector = perpendicular.clone().multiply(offset);
				Location displayLoc = playerLoc.clone().add(0, offsetY, 0).add(offsetVector);
				display.teleport(displayLoc);
				displays.add(display);
			}
			playerDisplays.put(playerId, displays);
		} else {
			// 表示を移動し発光を更新
			Vector direction = center.toVector().subtract(player.getLocation().toVector()).setY(0).normalize();
			Vector perpendicular = new Vector(-direction.getZ(), 0, direction.getX()).normalize();
			double startOffset = -(displays.size() - 1) * spacing / 2.0;

			for (int i = 0; i < displays.size(); i++) {
				ItemDisplay display = displays.get(i);
				double offset = startOffset + (i * spacing);
				Vector offsetVector = perpendicular.clone().multiply(offset);
				Location displayLoc = player.getLocation().clone().add(0, offsetY, 0).add(offsetVector);
				display.teleport(displayLoc);
				ItemStack displayItem = display.getItemStack();
				display.setGlowing(heldItem != null && displayItem != null && heldItem.equals(displayItem)); // 修正
			}
		}

		// インベントリ保存
		playerLastInventory.put(playerId, currentItems);
	}

	public void removeAll() {
		for (List<ItemDisplay> displays : playerDisplays.values()) {
			for (ItemDisplay display : displays) {
				display.remove();
			}
		}
		playerDisplays.clear();
		playerLastInventory.clear();
	}

	public void removePlayer(Player player) {
		UUID playerId = player.getUniqueId();
		List<ItemDisplay> displays = playerDisplays.getOrDefault(playerId, new ArrayList<>());
		for (ItemDisplay display : displays) {
			display.remove();
		}
		playerDisplays.remove(playerId);
		playerLastInventory.remove(playerId);
	}

	private boolean areInventoriesEqual(List<ItemStack> inv1, List<ItemStack> inv2) {
		if (inv1.size() != inv2.size()) {
			return false;
		}
		for (int i = 0; i < inv1.size(); i++) {
			ItemStack item1 = inv1.get(i);
			ItemStack item2 = inv2.get(i);
			if (item1 == null && item2 == null) {
				continue;
			}
			if (item1 == null || item2 == null || !item1.equals(item2)) {
				return false;
			}
		}
		return true;
	}
}