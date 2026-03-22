package open.sub.banzaiitems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import open.sub.main.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BanzaiItemUtil {

    public static final NamespacedKey ITEM_ID_KEY = new NamespacedKey(Main.getInstance(), "item_id");
    public static final NamespacedKey BULLETS_KEY = new NamespacedKey(Main.getInstance(), "bullets");

    /**
     * カスタムIDを付与する
     */
    public static void applyTag(ItemStack item, String id) {
        if (item == null) return;
        item.editMeta(meta -> {
            meta.getPersistentDataContainer().set(ITEM_ID_KEY, PersistentDataType.STRING, id);
        });
    }

    /**
     * カスタムIDを取得する
     */
    @Nullable
    public static String getItemId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(ITEM_ID_KEY, PersistentDataType.STRING);
    }

    /**
     * 特定のカスタムアイテムかどうか判定する
     */
    public static boolean isCustomItem(ItemStack item, String id) {
        String tag = getItemId(item);
        return tag != null && tag.equalsIgnoreCase(id);
    }

    /**
     * 弾数を取得する
     */
    public static int getBullets(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer()
                .getOrDefault(BULLETS_KEY, PersistentDataType.INTEGER, 0);
    }

    /**
     * 弾数をセットし、Loreを更新する
     */
    public static void setBullets(ItemStack item, int amount, int maxCapacity) {
        if (item == null) return;

        item.editMeta(meta -> {
            meta.getPersistentDataContainer().set(BULLETS_KEY, PersistentDataType.INTEGER, amount);

            List<Component> lore = meta.lore();
            if (lore == null) lore = new ArrayList<>();

            // 既存の弾数行を削除して新しく追加
            lore.removeIf(line -> line.toString().contains("弾数:"));
            lore.add(Component.text("弾数: ", NamedTextColor.YELLOW)
                    .append(Component.text(amount + " / " + maxCapacity, NamedTextColor.WHITE))
                    .decoration(TextDecoration.ITALIC, false));

            meta.lore(lore);
        });
    }

    /**
     * 弾数を増減させ、新しい値を返す
     * @param item 対象のアイテム
     * @param delta 増減量（+1や-1など）
     * @param maxCapacity その銃の最大装填数
     * @return 更新後の弾数
     */
    public static int updateBullets(ItemStack item, int delta, int maxCapacity) {
        if (item == null || !item.hasItemMeta()) return 0;

        // 現在の弾数を取得
        int current = getBullets(item);

        // 新しい弾数を計算（0 〜 maxCapacity の範囲に収める）
        int next = Math.max(0, Math.min(current + delta, maxCapacity));

        // メタデータとLoreを更新
        setBullets(item, next, maxCapacity);

        return next;
    }
}