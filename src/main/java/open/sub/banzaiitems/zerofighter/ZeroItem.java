package open.sub.banzaiitems.zerofighter;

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
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public class ZeroItem implements BanzaiItem {

    private final int MAX_AMMO = 10;

    @Override
    public String getId() { return "zero_fighter"; }

    @Override
    public String Description() {
        return "§f§l【零式艦上戦闘機（ゼロ戦）】\n" +
                "§720mm機銃の火力を極限まで高めた改修モデル。\n" +
                " \n" +
                "§c・航空掃射 §f- §e左クリック§fで§c両翼20mm機銃§fを掃射します。\n" +
                "§7  (1回のクリックで高速10連射を実行)";
    }

    @Override
    public ItemStack create() {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        item.editMeta(meta -> {
            meta.setItemModel(NamespacedKey.fromString("eastcompany:" + getId()));
            meta.displayName(Component.text("ゼロ戦", NamedTextColor.WHITE)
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

        ZeroVehicle fighter = new ZeroVehicle(spawnLoc, player);
        fighter.setAmmo(MAX_AMMO);
        ZeroManager.getInstance().addFighter(fighter);

        updateActionBar(player, MAX_AMMO);
    }

    @Override
    public void onLeftClick(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ZeroVehicle fighter = ZeroManager.getInstance().getFighterByPilot(player);
        if (fighter == null) return;

        int currentAmmo = fighter.getAmmo();
        if (currentAmmo <= 0) {
            player.sendActionBar(Component.text("§4§l【弾薬枯渇】特攻せよ [SHIFTで爆発]"));
            player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 0.6f, 0.5f);
            return;
        }

        if (!fighter.canShoot()) return;

        fighter.setAmmo(currentAmmo - 1);
        fighter.setCooldown(2000);
        updateActionBar(player, fighter.getAmmo());

        new BukkitRunnable() {
            int shots = 0;
            boolean leftWing = true;

            @Override
            public void run() {
                // プレイヤーが降りたり死んだりしたら停止
                if (shots >= 10 || !player.isInsideVehicle()) {
                    this.cancel();
                    return;
                }

                fireMachineGun(player, leftWing);
                leftWing = !leftWing;
                shots++;
            }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
    }

    private void updateActionBar(Player player, int ammo) {
        StringBuilder bar = new StringBuilder("§c§l20mm機銃: ");
        for (int i = 0; i < MAX_AMMO; i++) {
            bar.append(i < ammo ? "§e▮" : "§7▯");
        }
        player.sendActionBar(Component.text(bar.toString()));
    }

    private void fireMachineGun(Player player, boolean left) {
        Location eyeLoc = player.getEyeLocation();
        World world = eyeLoc.getWorld();

        // 翼の位置計算
        Vector direction = eyeLoc.getDirection();
        Vector sideOffset = new Vector(-direction.getZ(), 0, direction.getX()).normalize().multiply(left ? 1.5 : -1.5);
        Location muzzleLoc = eyeLoc.clone().add(sideOffset).subtract(0, 0.4, 0);

        // 音響
        world.playSound(muzzleLoc, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 1.2f, 1.5f);
        world.playSound(muzzleLoc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.7f, 1.2f);

        // --- BanzaiEntityManager を使用したレイトレース ---
        // 射程100ブロックで計算。自分や機体本体を自動除外
        RayTraceResult result = BanzaiEntityManager.rayTrace(player, 100);
        Location targetLoc;

        if (result != null) {
            targetLoc = result.getHitPosition().toLocation(world);

            // 当たったのがエンティティの場合
            if (result.getHitEntity() != null) {
                // BanzaiEntityManager のロジックで最終的な攻撃対象を取得
                Entity rawTarget = result.getHitEntity();
                Entity finalTarget = BanzaiEntityManager.getValidAttackTarget(rawTarget);

                if (finalTarget instanceof LivingEntity living) {
                    living.damage(4.0, player);
                    living.setNoDamageTicks(0);
                }
            }

            // 着弾演出
            world.spawnParticle(Particle.LAVA, targetLoc, 2, 0.1, 0.1, 0.1, 0.1);
        } else {
            // 何も当たらなかった場合は射程限界地点を終点にする
            targetLoc = muzzleLoc.clone().add(direction.multiply(100));
        }

        drawBulletTracer(muzzleLoc, targetLoc);
    }

    private void drawBulletTracer(Location start, Location end) {
        double distance = start.distance(end);
        Vector direction = end.toVector().subtract(start.toVector()).normalize();

        for (double i = 1; i < distance; i += 3.0) {
            Location point = start.clone().add(direction.clone().multiply(i));
            start.getWorld().spawnParticle(Particle.FLAME, point, 1, 0, 0, 0, 0.02);
            if (i % 6 == 0) {
                start.getWorld().spawnParticle(Particle.SMOKE, point, 1, 0, 0, 0, 0.01);
            }
        }
    }
}