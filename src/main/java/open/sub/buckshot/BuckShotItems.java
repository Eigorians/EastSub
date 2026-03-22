package open.sub.buckshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import open.sub.main.Main;

public class BuckShotItems {

	private final List<ItemStack> items = new ArrayList<>();

	public BuckShotItems() {
		initializeItems();
	}

	private void initializeItems() {
		createItem(
				Material.ENCHANTED_BOOK,
				Component.text("エンチャントの本", NamedTextColor.RED),
				Component.text("次に撃つ弾の威力が倍になる", NamedTextColor.GRAY),
				null);
		createItem(
				Material.SPYGLASS,
				Component.text("スコープ", NamedTextColor.YELLOW),
				Component.text("次に装弾されている弾を確認できる", NamedTextColor.GRAY),
				null);
		createItem(
				Material.POTION,
				Component.text("ポーション", NamedTextColor.GREEN),
				Component.text("体力を" + BuckShotManager.damage + "回復する", NamedTextColor.GRAY),
				PotionType.HEALING);
		createItem(
				Material.POTION,
				Component.text("期限切れの薬", NamedTextColor.RED),
				Component.text(
						"体力を50％で" + (BuckShotManager.damage * 2) + "回復、50％で" + BuckShotManager.damage + "ダメージを受ける",
						NamedTextColor.GRAY),
				PotionType.POISON);
		createItem(
				Material.PAPER,
				Component.text("メモの切れ端", NamedTextColor.AQUA),
				Component.text("ランダムで何発目かの弾を実包か空包か教えてくれる", NamedTextColor.GRAY),
				null);
		createItem(
				Material.LEAD,
				Component.text("手錠", NamedTextColor.DARK_RED),
				Component.text("一人のプレイヤーの動きを拘束する", NamedTextColor.GRAY),
				null);
		createItem(
				Material.DROPPER,
				Component.text("ドロッパー", NamedTextColor.DARK_RED),
				Component.text("装填された次の弾を取り出し確認する", NamedTextColor.GRAY),
				null);
	}

	private void createItem(Material material, Component name, Component lore, PotionType potionType) {
		if (material == null || name == null || lore == null) {
			throw new IllegalArgumentException("マテリアル、名前、またはLoreがnullです。");
		}

		ItemStack item = new ItemStack(material);
		ItemMeta meta = item.getItemMeta();
		if (meta == null) {
			throw new IllegalStateException("ItemMetaの取得に失敗しました。");
		}

		meta.displayName(name);
		List<Component> loreList = new ArrayList<>();
		loreList.add(lore);
		meta.lore(loreList);

		if (material == Material.POTION && potionType != null && meta instanceof PotionMeta) {
			PotionMeta potionMeta = (PotionMeta) meta;
			potionMeta.setBasePotionType(potionType);
			item.setItemMeta(potionMeta);
		} else {
			item.setItemMeta(meta);
		}

		setMeta(item);
		items.add(item);
	}

	public List<ItemStack> getItems() {
		return new ArrayList<>(items); // 防御的コピー
	}

	public static ItemStack setMeta(ItemStack item) {
		if (item == null) {
			throw new IllegalArgumentException("アイテムがnullです。");
		}
		ItemMeta meta = item.getItemMeta();
		if (meta == null) {
			throw new IllegalStateException("ItemMetaの取得に失敗しました。");
		}
		NamespacedKey key = new NamespacedKey(Main.getInstance(), "BuckShot");
		meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, "BuckShot");
		item.setItemMeta(meta);
		return item;
	}

	public List<ItemStack> getRandomItems(int count) {
		if (count < 0) {
			throw new IllegalArgumentException("アイテム数は0以上でなければなりません。");
		}
		count = Math.min(count, items.size());
		List<ItemStack> shuffledItems = new ArrayList<>(items);
		Collections.shuffle(shuffledItems);
		return new ArrayList<>(shuffledItems.subList(0, count));
	}

	public List<ItemStack> getItem(int count) {

		if (count < 0) {
			throw new IllegalArgumentException("アイテム数は0以上でなければなりません。");
		}
		if (count > items.size()) {
			count = items.size(); // 要求数がリストサイズを超える場合は最大サイズに制限
		}

		List<ItemStack> shuffledItems = new ArrayList<>(items);
		Collections.shuffle(shuffledItems);

		return new ArrayList<>(shuffledItems.subList(0, count));
	}

	public static void removeBuckShotItems(Player player) {
		if (player == null) {
			throw new IllegalArgumentException("プレイヤーがnullです。");
		}

		for (int i = 0; i < player.getInventory().getSize(); i++) {
			ItemStack item = player.getInventory().getItem(i);
			if (item != null && item.hasItemMeta()) {
				ItemMeta meta = item.getItemMeta();
				if (meta != null) {
					if (checkCrossbow(meta) || isBuckShotItem(item)) {
						player.getInventory().setItem(i, null);
					}
				}
			}
		}
	}

	public static boolean checkCrossbow(ItemMeta meta) {
		if (meta == null || !meta.hasDisplayName()) {
			return false;
		}
		Component displayName = meta.displayName();
		String plainText = PlainTextComponentSerializer.plainText().serialize(displayName);
		boolean isRed = displayName.color() != null && displayName.color().equals(NamedTextColor.RED);
		boolean startsWithCrossbow = plainText.startsWith("【クロスボウ】");
		return isRed && startsWithCrossbow;
	}

	public static boolean isBuckShotItem(ItemStack item) {
		if (item == null || !item.hasItemMeta()) {
			return false;
		}
		ItemMeta meta = item.getItemMeta();
		if (meta == null) {
			return false;
		}
		NamespacedKey key = new NamespacedKey(Main.getInstance(), "BuckShot");
		return meta.getPersistentDataContainer().has(key, PersistentDataType.STRING)
				&& "BuckShot".equals(meta.getPersistentDataContainer().get(key, PersistentDataType.STRING));
	}
}