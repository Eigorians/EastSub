package open.sub.banzaiitems.tank;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import open.sub.banzaiitems.BanzaiEntityManager;
import open.sub.banzaiitems.BanzaiItem;
import open.sub.banzaiitems.BanzaiItemUtil;
import open.sub.main.Main;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class TankItem implements BanzaiItem {

    @Override
    public String getId() { return "tank"; }

    @Override
    public String Description() {
        return "§7§l【中戦車（チハ車）】\n" +
                "§f強固な装甲と強力な主砲を兼ね備えた、陸上戦の主役。\n" +
                " \n" +
                "§e・操縦マニュアル:\n" +
                "§6  展開 §f- 地面を§6右クリック§fして車両を召喚・展開します。\n" +
                "§c  主砲発射 §f- 搭乗中に§e左クリック§fで57mm戦車砲を斉射します。\n" +
                " \n" +
                "§c・兵装スペック:\n" +
                "§7  - §e徹甲弾 §7: エンティティ直撃ダメージ§c 20.0§7。敵の戦列を粉砕します。\n" +
                "§7  - §4榴弾威力 §7: 着弾時に TNT と同等の§4爆発(威力4.0)§7を引き起こします。\n" +
                "§7  - §b再装填 §7: 次弾発射まで2秒間の装填時間が必要です。\n" +
                "§7  - §a加害範囲 §7: 爆心から5m以内の敵に、最大§c 25.0§7 の致命的ダメージを与えます。";
    }

    @Override
    public ItemStack create() {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        item.editMeta(meta -> {
            meta.setItemModel(NamespacedKey.fromString("eastcompany:" + getId()));
            meta.displayName(Component.text("戦車", NamedTextColor.WHITE)
                    .decoration(TextDecoration.ITALIC, false));
        });
        BanzaiItemUtil.applyTag(item, getId());
        return item;
    }

    @Override
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        if (player.getVehicle() != null) return;

        Location spawnLoc = event.getClickedBlock().getLocation().add(0.5, 1.0, 0.5);
        spawnLoc.setYaw(player.getLocation().getYaw());

        TankVehicle tank = new TankVehicle(spawnLoc, player);
        TankManager.getInstance().addTank(tank);
    }

    @Override
    public void onLeftClick(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        TankVehicle tank = TankManager.getInstance().getTankByPilot(player);
        if (tank == null) return;

        if (!tank.canShoot()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 2.0f);
            return;
        }
        tank.setCooldown(2000);

        Location muzzleLoc = player.getEyeLocation();
        World world = muzzleLoc.getWorld();

        // 音の演出のみ先に実行
        world.playSound(muzzleLoc, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 0.5f);
        world.playSound(muzzleLoc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.2f, 0.7f);

        var rayTrace = BanzaiEntityManager.rayTrace(player, 100);
        Location targetLoc;
        if (rayTrace != null) {
            targetLoc = rayTrace.getHitPosition().toLocation(world);
        } else {
            targetLoc = muzzleLoc.clone().add(muzzleLoc.getDirection().multiply(100));
        }

        // 弾道アニメーションを開始（ここで着弾時にダメージが発生するようになります）
        animateBullet(muzzleLoc, targetLoc, player);
    }

    private void animateBullet(Location start, Location end, Player source) {
        double speedPerTick = 2.5;
        Vector velocity = end.toVector().subtract(start.toVector()).normalize().multiply(speedPerTick);
        double totalDistance = start.distance(end);

        new BukkitRunnable() {
            Location currentPos = start.clone();
            double traveled = 0;

            @Override
            public void run() {
                for (int i = 0; i < 2; i++) {
                    currentPos.add(velocity.clone().multiply(0.5));
                    traveled += speedPerTick * 0.5;
                    currentPos.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, currentPos, 1, 0.02, 0.02, 0.02, 0);
                }

                // 着弾判定
                if (traveled >= totalDistance || !currentPos.getBlock().isPassable()) {
                    executeExplosion(currentPos, source); // ここで爆発と直撃ダメージを処理
                    this.cancel();
                    return;
                }

                if (traveled > 120) this.cancel();
            }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
    }

    private void executeExplosion(Location loc, Player source) {
        World world = loc.getWorld();

        // 1. 直撃ダメージ処理 (着弾点の極小範囲にいる敵に20ダメージ)
        world.getNearbyEntities(loc, 1.0, 1.0, 1.0).stream()
                .filter(e -> e instanceof LivingEntity && !e.equals(source))
                .map(e -> (LivingEntity) e)
                .findFirst() // 最初の1体にのみ直撃判定
                .ifPresent(victim -> {
                    victim.damage(20.0, source);
                    world.spawnParticle(Particle.EXPLOSION_EMITTER, loc, 1);
                });

        // 2. 実際の爆発を発生
        //world.createExplosion(loc, 4.0F, false, false, source);

        // 3. 爆風(AoE)ダメージ
        dealAoEDamage(loc, source);

        loc.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2.0f, 0.5f);
    }

    private void dealAoEDamage(Location center, Player source) {
        double radius = 5.0;
        double maxDamage = 25.0;

        center.getWorld().getNearbyEntities(center, radius, radius, radius).forEach(entity -> {
            if (entity instanceof LivingEntity victim && !entity.equals(source)) {
                double distance = center.distance(victim.getLocation());

                double damage = maxDamage * (1 - (distance / radius));
                if (damage > 0) {
                    victim.damage(damage, source);
                }
            }
        });
    }
}