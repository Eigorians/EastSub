package open.sub.banzaiitems;

import open.sub.banzaiitems.ouka.OukaItem;
import open.sub.banzaiitems.tank.TankItem;
import open.sub.banzaiitems.zerofighter.ZeroItem;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class BanzaiItemRegistry {

    public static final Map<String, BanzaiItem> ITEMS = new HashMap<>();

    static {
        register(new TankItem());
        register(new ZeroItem()); // 追加！
        register(new OukaItem()); // 追加！
        // 今後 register(new Ammo65Item()); のように追加していける
    }

    private static void register(BanzaiItem item) {
        ITEMS.put(item.getId(), item);
    }

    public static ItemStack getItemStack(String id){
        return ITEMS.get(id).create();
    }

    /**
     * ItemStackから対応するBanzaiItemを取得する
     */
    public static BanzaiItem get(ItemStack item) {
        String id = BanzaiItemUtil.getItemId(item);
        if (id == null) return null;
        return ITEMS.get(id.toLowerCase());
    }

    public static Collection<BanzaiItem> getAllItems() {
        return ITEMS.values();
    }

    public static Set<String> getAllIds() {
        return ITEMS.keySet();
    }

    public static @NotNull BanzaiItem getRandomItem() {
        // 1. リスト化（Mapの値だけ取り出す）
        List<BanzaiItem> randomPool = ITEMS.values().stream()
                .filter(BanzaiItem::israndom_item) // ランダム対象のみ
                .toList();

        // 2. 万が一の空チェック（防御的プログラミング）
        if (randomPool.isEmpty()) {
            throw new IllegalStateException("ランダム対象のアイテムが一つも登録されていません！");
        }

        // 3. 取得（ここまできたら絶対にnullはありえない）
        int index = ThreadLocalRandom.current().nextInt(randomPool.size());
        return randomPool.get(index);
    }
}