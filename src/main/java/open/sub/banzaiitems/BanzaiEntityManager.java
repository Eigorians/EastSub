package open.sub.banzaiitems;

import open.sub.main.Main;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.UUID;

public class BanzaiEntityManager {
    private static NamespacedKey tagKey;
    private static NamespacedKey ownerKey;
    private static NamespacedKey isRealKey;

    /**
     * プラグイン起動時に一度だけ呼び出してキーを初期化する
     */
    public static void init(Main plugin) {
        tagKey = new NamespacedKey(plugin, "banzai_entity");
        ownerKey = new NamespacedKey(plugin, "banzai_owner_uuid");
        isRealKey = new NamespacedKey(plugin, "banzai_is_real");
    }

    /**
     * 管理対象エンティティとして登録する
     * @param entity 対象エンティティ
     * @param isThrough trueなら攻撃がすり抜ける(Ignored)、falseなら攻撃が当たる(Real)
     */
    public static void addMob(Entity entity, boolean isThrough) {
        if (entity == null) return;

        var pdc = entity.getPersistentDataContainer();
        // 共通の管理タグを付与
        pdc.set(tagKey, PersistentDataType.BYTE, (byte) 1);

        if (isThrough) {
            // スルー設定：他のフラグを削除して「タグのみ」の状態にする
            pdc.remove(isRealKey);
            pdc.remove(ownerKey);
        } else {
            // 当たり判定あり設定
            pdc.set(isRealKey, PersistentDataType.BYTE, (byte) 1);
            pdc.remove(ownerKey);
        }
    }
    /**
     * 身代わり用（本体にダメージを飛ばすパーツなど）として登録
     */
    public static void addMob(Entity entity, Entity owner) {
        if (entity == null || owner == null) return;
        var pdc = entity.getPersistentDataContainer();
        pdc.set(tagKey, PersistentDataType.BYTE, (byte) 1);
        pdc.set(ownerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        pdc.remove(isRealKey); // 前の「実体フラグ」が残っていたら消しておく
    }

    /**
     * 管理対象かつ、通常の実体（そのまま攻撃が当たる敵）として登録
     */

    /**
     * 銃撃計算用のターゲット判定
     * @return ダメージを受けるべき個体（スルー対象ならnull）
     */
    public static Entity getValidAttackTarget(Entity entity) {
        if (entity == null || entity.isDead()) return null;

        if (entity instanceof Player && ((Player) entity).getGameMode() == GameMode.SPECTATOR) {
            return null;
        }

        var pdc = entity.getPersistentDataContainer();
        if (pdc.has(tagKey, PersistentDataType.BYTE)) {

            // 実体フラグがあれば本人を返す
            if (pdc.has(isRealKey, PersistentDataType.BYTE)) {
                return entity;
            }

            // OwnerがいればOwnerを返す
            String ownerUuidStr = pdc.get(ownerKey, PersistentDataType.STRING);
            if (ownerUuidStr != null) {
                Entity owner = Bukkit.getEntity(UUID.fromString(ownerUuidStr));
                return (owner != null && !owner.isDead()) ? owner : null;
            }

            // それ以外（タグのみ）はスルー
            return null;
        }

        return entity;
    }

    public static Entity getTargetInSight(Entity source, double range) {
        World world = source.getWorld();

        // 1. 物理的なレイキャストを実行（流体は無視、エンティティを対象）
        RayTraceResult result = world.rayTraceEntities(
                source.getLocation().add(0, source.getHeight() * 0.85, 0), // 目線の高さ付近から
                source.getLocation().getDirection(),                     // 視線方向
                range,
                0.5,                                                     // 判定の太さ（マージン）
                (entity) -> !entity.equals(source)                       // 自分自身は除外
        );

        if (result == null || result.getHitEntity() == null) {
            return null;
        }

        // 2. 当たったエンティティを BanzaiEntityManager のロジックでフィルタリング
        return getValidAttackTarget(result.getHitEntity());
    }

    /**
     * 管理タグ付きエンティティを全掃除
     */
    public static void removeAllBanzaiEntities() {
        Bukkit.getWorlds().forEach(world -> {
            world.getEntities().stream()
                    .filter(e -> e.getPersistentDataContainer().has(tagKey, PersistentDataType.BYTE))
                    .forEach(Entity::remove);
        });
    }

    public static RayTraceResult rayTrace(Entity source, double range) {
        World world = source.getWorld();
        Location start = (source instanceof LivingEntity le) ? le.getEyeLocation() : source.getLocation();
        Vector dir = start.getDirection();

        // 1. 壁判定
        RayTraceResult blockHit = world.rayTraceBlocks(start, dir, range, FluidCollisionMode.NEVER, true);
        double maxDist = (blockHit != null) ? blockHit.getHitPosition().distance(start.toVector()) : range;

        // 2. エンティティ判定
        RayTraceResult entityHit = world.rayTraceEntities(
                start, dir, maxDist, 0.2,
                (target) -> {
                    // 自分自身は除外
                    if (target.equals(source)) return false;

                    // --- 修正：搭乗機体とその構成パーツを全て除外 ---
                    if (source instanceof Player player) {
                        Entity currentVehicle = player.getVehicle();
                        if (currentVehicle != null) {
                            // 1. 自分が直接乗っているもの (Slime) を除外
                            if (target.equals(currentVehicle)) return false;

                            // 2. 乗り物の「親」 (ArmorStand) を取得
                            Entity rootVehicle = currentVehicle.getVehicle() != null
                                    ? currentVehicle.getVehicle()
                                    : currentVehicle;

                            // 親自体を除外
                            if (target.equals(rootVehicle)) return false;

                            // 3. 親に乗っている「兄弟パーツ」 (Interaction, Display等) を全て除外
                            if (rootVehicle.getPassengers().contains(target)) return false;

                            // 4. (念のため) 兄弟パーツがさらに持っている子も除外
                            for (Entity sibling : rootVehicle.getPassengers()) {
                                if (sibling.getPassengers().contains(target)) return false;
                            }
                        }
                    }

                    // Banzaiの判定ロジックを適用
                    return getValidAttackTarget(target) != null;
                }
        );

        return (entityHit != null) ? entityHit : blockHit;
    }
}