package open.sub.banzaiitems.zerofighter;

import open.sub.banzaiitems.BanzaiEntityManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;

public class ZeroVehicle {
    private final ArmorStand baseEntity;
    private final ItemDisplay bodyDisplay;
    private final ItemDisplay propellerDisplay;
    private final Player pilot;
    private final Interaction interaction;
    private final Slime hitboxSlime;

    private double currentSpeed = 0;
    private float vehicleYaw;

    // --- 追加: 武装管理用 ---
    private int ammo = 5; // 初期残弾数
    private long nextShootTime = 0; // クールタイム管理用

    public ZeroVehicle(Location loc, Player pilot) {
        this.pilot = pilot;
        this.vehicleYaw = pilot.getLocation().getYaw();
        this.hitboxSlime = spawnHitboxSlime(loc);
        this.baseEntity = spawnBase(loc);
        this.bodyDisplay = spawnDisplay(loc, "eastcompany:zero_fighter_base");
        this.propellerDisplay = spawnDisplay(loc, "eastcompany:zero_fighter_propeller");

        this.interaction = loc.getWorld().spawn(loc, Interaction.class, inter -> {
            inter.setInteractionWidth(2f);
            inter.setInteractionHeight(1.4f);
            inter.setResponsive(true);
            inter.setPersistent(false);
        });
        BanzaiEntityManager.addMob(interaction , hitboxSlime);

        baseEntity.addPassenger(bodyDisplay);
        baseEntity.addPassenger(propellerDisplay);
        baseEntity.addPassenger(interaction);
        baseEntity.addPassenger(hitboxSlime);
        hitboxSlime.addPassenger(pilot);
        pilot.getLocation().setYaw(0);
    }

    private ArmorStand spawnBase(Location loc) {
        return loc.getWorld().spawn(loc, ArmorStand.class, stand -> {
            stand.setRotation(loc.getYaw(), 0);
            stand.setGravity(true);
            stand.setPersistent(false);
            stand.setVisible(false);
            BanzaiEntityManager.addMob(stand, hitboxSlime);
        });
    }

    public boolean isonGround(){
        return !baseEntity.getLocation().add(0,-1,0).getBlock().getType().isAir();
    }

    private Slime spawnHitboxSlime(Location loc) {
        return loc.getWorld().spawn(loc, Slime.class, slime -> {
            slime.setSize(1); // 戦闘機のサイズに合わせて調整（2〜4程度）
            slime.setInvisible(true);
            slime.setAI(false);
            slime.setSilent(true);
            slime.getAttribute(Attribute.MAX_HEALTH).setBaseValue(100);
            slime.setHealth(100);

            slime.setPersistent(false);
            // 管理用に登録
            BanzaiEntityManager.addMob(slime, true);
        });
    }

    private ItemDisplay spawnDisplay(Location loc, String modelKey) {
        return loc.getWorld().spawn(loc, ItemDisplay.class, display -> {
            ItemStack item = new ItemStack(Material.NETHERITE_BLOCK);
            item.editMeta(meta -> meta.setItemModel(org.bukkit.NamespacedKey.fromString(modelKey)));
            display.setItemStack(item);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setPersistent(false);
            display.setViewRange(150);
            display.setRotation(0, 0);
            BanzaiEntityManager.addMob(display, hitboxSlime);
        });
    }

    private final ZeroController controller = new ZeroController();
    private final ZeroRenderer renderer = new ZeroRenderer();

    public void update() {
        controller.update(this);
        renderer.render(this);
    }

    public void remove() {
        triggerFinalExplosion();
        if (pilot.getVehicle() != null && pilot.getVehicle().equals(baseEntity)) {
            baseEntity.removePassenger(pilot);
        }
        if (interaction != null) interaction.remove();
        if (bodyDisplay != null) bodyDisplay.remove();
        if (baseEntity != null) baseEntity.remove();
        if (hitboxSlime != null) hitboxSlime.remove();
        if (propellerDisplay != null) propellerDisplay.remove();
    }

    public void triggerFinalExplosion() {
        Location loc = baseEntity.getLocation();
        if (loc.getWorld() == null) return;
    }

    public boolean isValid() {
        return pilot.isOnline()
                && !pilot.isSneaking()
                && pilot.getVehicle() != null
                && pilot.getVehicle().equals(hitboxSlime)
                && !baseEntity.isDead()
                && !propellerDisplay.isDead()
                && !hitboxSlime.isDead();
    }

    // --- 武装関連メソッド ---
    public ItemDisplay getPropellerDisplay() { return propellerDisplay; }
    public boolean canShoot() {
        return System.currentTimeMillis() >= nextShootTime;
    }

    public void setCooldown(long millis) {
        this.nextShootTime = System.currentTimeMillis() + millis;
    }

    public int getAmmo() {
        return ammo;
    }

    public void setAmmo(int ammo) {
        this.ammo = Math.max(0, ammo); // 0未満にならないよう制限
    }

    // Getter / Setter
    public ArmorStand getBase() { return baseEntity; }
    public Player getPilot() { return pilot; }
    public ItemDisplay getBodyDisplay() { return bodyDisplay; }
    public float getVehicleYaw() { return vehicleYaw; }
    public void setVehicleYaw(float yaw) { this.vehicleYaw = yaw; }
    public double getCurrentSpeed() { return currentSpeed; }
    public void setCurrentSpeed(double speed) { this.currentSpeed = speed; }
}