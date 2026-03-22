package open.sub.pachinko;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import open.sub.main.Main;

public class PachinkoShootListener implements Listener {

	// 定数管理
	private static final double GRAVITY_VALUE = 0.015;
	private static final double SLIME_SCALE = 0.15;
	private static final long DESPAWN_TICKS = 25L;
	private static final int WINNING_NUMBER = 5;

	private final PachinkoManager pachinkoManager;
	private final Random rand = new Random();

	public PachinkoShootListener(PachinkoManager pachinkoManager) {
		this.pachinkoManager = pachinkoManager;
	}

	@EventHandler
	public void onRightClick(PlayerInteractEntityEvent event) {
		// メインハンドのみ処理
		if (event.getHand() == EquipmentSlot.OFF_HAND)
			return;

		Entity clicked = event.getRightClicked();
		if (!pachinkoManager.isPachinkoPart(clicked))
			return;

		Location baseLoc = pachinkoManager.getBaseLocation(clicked);
		String parentIdStr = pachinkoManager.getParentId(clicked);

		if (baseLoc == null || parentIdStr == null)
			return;

		// イベントキャンセルとカウントアップ
		event.setCancelled(true);

		UUID machineId = UUID.fromString(parentIdStr);
		shootBall(baseLoc, machineId);
	}

	private void shootBall(Location baseLoc, UUID machineId) {
		// ベクトル計算
		Vector facing = baseLoc.getDirection().normalize();
		Vector up = new Vector(0, 1, 0);
		Vector right = facing.clone().crossProduct(up).normalize();
		Vector left = right.clone().multiply(-1);

		// スポーン位置の計算
		Location spawnLoc = baseLoc.clone()
				.add(right.multiply(0.25))
				.add(0, 1.01, 0)
				.add(facing.multiply(-0.05));

		// 乱数によるパワー決定 (-4 ~ 5)
		final int num = rand.nextInt(10) - 4;
		double powerX = 0.006 + (num * 0.01);

		spawnLoc.getWorld().spawn(spawnLoc, Slime.class, slime -> {
			configureSlime(slime, machineId);

			// 初速度の設定
			Vector velocity = left.clone().multiply(powerX)
					.add(new Vector(0, 0.13, 0))
					.add(baseLoc.getDirection().multiply(0.015));
			slime.setVelocity(velocity);

			// 発射音
			spawnLoc.getWorld().playSound(spawnLoc, Sound.ENTITY_CHICKEN_EGG, 0.5f, 2.0f);

			// 当たり判定と削除のスケジュール
			Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
				if (!slime.isValid())
					return;

				if (num == WINNING_NUMBER) {
					processWin(slime, machineId, facing);
				}
				slime.remove();
			}, DESPAWN_TICKS);
		});
	}

	/**
	 * スライム（玉）の属性設定
	 */
	private void configureSlime(Slime slime, UUID machineId) {
		pachinkoManager.markAsPachinkoPart(slime, machineId);

		slime.setSize(1);
		slime.setSilent(true);
		slime.setCollidable(false);

		// 属性の設定 (1.20.x以降のAttribute対応)
		if (slime.getAttribute(Attribute.GRAVITY) != null) {
			slime.getAttribute(Attribute.GRAVITY).setBaseValue(GRAVITY_VALUE);
		}
		if (slime.getAttribute(Attribute.MOVEMENT_SPEED) != null) {
			slime.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0.0);
		}
		if (slime.getAttribute(Attribute.SCALE) != null) {
			slime.getAttribute(Attribute.SCALE).setBaseValue(SLIME_SCALE);
		}
	}

	private void processWin(Entity slime, UUID machineId, Vector facing) {
		Entity parent = Bukkit.getEntity(machineId);
		if (parent == null)
			return;

		Frog frog = pachinkoManager.getFrog(parent);
		if (frog == null)
			return;

		// カエルを玉の方向へ向かせる
		Location frogLoc = frog.getLocation();
		Vector direction = slime.getLocation().toVector().subtract(frogLoc.toVector());
		frogLoc.setDirection(direction);
		frog.teleport(frogLoc);
		pachinkoManager.incrementSpinCount(slime);
		// ターゲット設定と演出
		frog.getWorld().spawnParticle(Particle.HEART, frog.getLocation().add(0, 0.5, 0), 5, 0.3, 0.3, 0.3, 0);
		frog.setTarget(slime instanceof org.bukkit.entity.LivingEntity ? (org.bukkit.entity.LivingEntity) slime : null);
		frog.getWorld().playSound(frog.getLocation(), Sound.ENTITY_FROG_HURT, 1f, 1f);
		// 攻撃アニメーションのトリガー（実際にはダメージは通らない設定が多い）
		frog.attack(slime);

		List<Material> slotItems = List.of(
				Material.DIAMOND, Material.GOLD_INGOT, Material.IRON_INGOT,
				Material.EMERALD, Material.NETHERITE_INGOT, Material.COAL,
				Material.LAPIS_LAZULI, Material.REDSTONE, Material.COPPER_INGOT);

		// スロットインスタンスを生成（centerLocは台のパネル中央付近のLocation）
		PachinkoSlotMachine slot = new PachinkoSlotMachine(pachinkoManager,
				pachinkoManager.getBaseLocation(frog).clone().add(0, 1.5, 0).add(facing.multiply(-0.4)), machineId);
		slot.startSlotSequence(slotItems);
	}
}