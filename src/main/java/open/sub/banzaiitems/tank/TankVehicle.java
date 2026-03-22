package open.sub.banzaiitems.tank;

import open.sub.banzaiitems.BanzaiEntityManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;

public class TankVehicle {
    private final ArmorStand baseEntity;
    private final ItemDisplay bodyDisplay;
    private final ItemDisplay turretDisplay;
    private final Player pilot;
    private final Interaction interaction;
    private final Slime hitboxSlime;

    private double currentSpeed = 0;
    private float vehicleYaw;

    // --- 追加: クールタイム管理用 ---
    private long nextShootTime = 0;

    public TankVehicle(Location loc, Player pilot) {
        this.pilot = pilot;
        this.vehicleYaw = pilot.getLocation().getYaw();
        this.hitboxSlime = spawnHitboxSlime(loc);
        this.baseEntity = spawnBase(loc);
        this.bodyDisplay = spawnDisplay(loc, "eastcompany:tank_base");
        this.turretDisplay = spawnDisplay(loc, "eastcompany:tank_head");

        this.interaction = loc.getWorld().spawn(loc, Interaction.class, inter -> {
            inter.setInteractionWidth(2f);
            inter.setInteractionHeight(0.9f);
            inter.setResponsive(true);
            inter.setPersistent(false);
        });
        BanzaiEntityManager.addMob(interaction , hitboxSlime);

        baseEntity.addPassenger(hitboxSlime);
        baseEntity.addPassenger(bodyDisplay);
        baseEntity.addPassenger(turretDisplay);
        baseEntity.addPassenger(interaction);
        hitboxSlime.addPassenger(pilot);
    }

    private ArmorStand spawnBase(Location loc) {
        return loc.getWorld().spawn(loc, ArmorStand.class, stand -> {
            stand.setRotation(loc.getYaw(), 0);
            stand.setGravity(true);
            stand.getAttribute(Attribute.MAX_HEALTH).setBaseValue(500);
            stand.setHealth(500);
            stand.setPersistent(false);
            stand.setVisible(false);
            BanzaiEntityManager.addMob(stand,hitboxSlime);
        });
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
            display.setRotation(0 , 0);
            BanzaiEntityManager.addMob(display,hitboxSlime);
        });
    }

    private final TankController controller = new TankController();
    private final TankRenderer renderer = new TankRenderer();

    public void update() {
        controller.update(this);
        renderer.render(this);
    }

    public void remove() {
        if (pilot.getVehicle() != null && pilot.getVehicle().equals(baseEntity)) {
            baseEntity.removePassenger(pilot);
        }
        if (interaction != null) interaction.remove();
        if (bodyDisplay != null) bodyDisplay.remove();
        if (turretDisplay != null) turretDisplay.remove();
        if (baseEntity != null) baseEntity.remove();
        if (hitboxSlime != null) hitboxSlime.remove();
    }

    public boolean isValid() {
        return pilot.isOnline()
                && !pilot.isSneaking()
                && pilot.getVehicle() != null
                && pilot.getVehicle().equals(hitboxSlime)
                && !baseEntity.isDead()
                && !hitboxSlime.isDead();
    }

    // --- 追加: 射撃可否判定 ---
    public boolean canShoot() {
        return System.currentTimeMillis() >= nextShootTime;
    }

    public void setCooldown(long millis) {
        this.nextShootTime = System.currentTimeMillis() + millis;
    }

    // Getter / Setter
    public ArmorStand getBase() { return baseEntity; }
    public Player getPilot() { return pilot; }
    public ItemDisplay getBodyDisplay() { return bodyDisplay; }
    public ItemDisplay getTurretDisplay() { return turretDisplay; }
    public float getVehicleYaw() { return vehicleYaw; }
    public void setVehicleYaw(float yaw) { this.vehicleYaw = yaw; }
    public double getCurrentSpeed() { return currentSpeed; }
    public void setCurrentSpeed(double speed) { this.currentSpeed = speed; }
}