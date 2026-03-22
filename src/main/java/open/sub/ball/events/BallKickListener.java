package open.sub.ball.events;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import open.sub.ball.SoccerBallEntity;
import open.sub.ball.SoccerBallManager;

public class BallKickListener implements Listener {

	// ==========================================
	//            物理パラメータ設定
	// ==========================================
	private static final double BOUNCE_WALL = 0.75;
	private static final double BOUNCE_GROUND = 0.45;

	private static final double FRICTION_AIR = 0.992;
	private static final double FRICTION_GROUND = 0.88;

	private static final double GRAVITY = 0.045;
	private static final double STOP_THRESHOLD = 0.015;
	private static final double BALL_RADIUS = 0.35;
	// ==========================================

	private final NamespacedKey ballKey;
	private final Plugin plugin;
	private final Map<UUID, Integer> clickCountMap = new HashMap<>();
	private final static Map<UUID, BukkitTask> activeBallTasks = new HashMap<>();

	public BallKickListener(Plugin plugin) {
		this.plugin = plugin;
		this.ballKey = new NamespacedKey(plugin, "ball_type");
	}

	@EventHandler
	public void onKick(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof ArmorStand stand) || !(event.getDamager() instanceof Player player))
			return;

		String tag = stand.getPersistentDataContainer().get(ballKey, PersistentDataType.STRING);
		if (!SoccerBallEntity.BALL_TAG.equals(tag))
			return;

		if (player.getGameMode() == GameMode.CREATIVE) {
			SoccerBallManager.getOrCreateBall(stand).remove();
			event.setCancelled(true);
			return;
		}

		event.setCancelled(true);
		UUID ballUuid = stand.getUniqueId();
		UUID playerUuid = player.getUniqueId();

		if (activeBallTasks.containsKey(ballUuid)) {
			activeBallTasks.get(ballUuid).cancel();
		}

		SoccerBallEntity ball = SoccerBallManager.getOrCreateBall(stand);
		ball.resetTransformation();

		stand.getWorld().playSound(stand.getLocation(), Sound.BLOCK_ANVIL_STEP, 30f, 1.5f);
		clickCountMap.put(playerUuid, 0);

		BukkitTask task = new BukkitRunnable() {
			int ticks = 0;
			Vector velocity = null;

			@Override
			public void run() {
				if (!stand.isValid()) {
					cleanup();
					return;
				}

				if (ticks < 5) {
					int clicks = clickCountMap.getOrDefault(playerUuid, 0);
					double basePower = 0.3 + (clicks * 0.4);

					// --- パワー減衰ロジック ---
					// MinecraftのPitch: 水平=0, 真下=90, 真上=-90
					float pitch = player.getLocation().getPitch();
					double powerMultiplier = 1.0;

					if (pitch > 0) {
						// 下を向くほど減衰 (例: 90度で約0.1倍まで低下)
						powerMultiplier = Math.max(0.1, 1.0 - (pitch / 100.0));
					}

					double finalPower = basePower * powerMultiplier;

					// 視線方向に基づく基本ベクトル
					velocity = player.getLocation().getDirection().multiply(finalPower);

					if (pitch > 0) {
						velocity.setY(0);
					} else {
						velocity.setY(velocity.getY() + (0.22 * powerMultiplier));
					}
				}

				if (velocity != null) {
					// 物理演算（プレイヤー情報を渡してゴール判定を可能にする）
					if (applyAdvancedPhysics(stand, velocity, player)) {
						cleanup(); // ゴールした場合はタスク終了
						return;
					}

					if (ball != null) {
						ball.rotate(velocity);
					}

					boolean onGround = isSolid(stand.getLocation().clone().add(0, -0.1, 0));
					if (onGround && velocity.length() < STOP_THRESHOLD && ticks >= 5) {
						stand.setVelocity(new Vector(0, 0, 0));
						cleanup();
						return;
					}

					stand.setVelocity(velocity);
				}

				if (ticks > 300) {
					cleanup();
					return;
				}
				ticks++;
			}

			private void cleanup() {
				activeBallTasks.remove(ballUuid);
				clickCountMap.remove(playerUuid);
				if (stand.isValid())
					stand.setFallDistance(0);
				this.cancel();
			}
		}.runTaskTimer(plugin, 0L, 1L);

		activeBallTasks.put(ballUuid, task);
	}

	/**
	 * 物理演算処理
	 * @return ゴールした場合は true を返す
	 */
	private boolean applyAdvancedPhysics(ArmorStand stand, Vector velocity, Player shooter) {
		Location loc = stand.getLocation();

		// --- 1. 壁判定 (X軸) ---
		Location nextX = loc.clone().add(velocity.getX() + (velocity.getX() > 0 ? BALL_RADIUS : -BALL_RADIUS), 0.5, 0);
		if (isSolid(nextX)) {
			if (isGlass(nextX.getBlock())) {
				handleGoal(stand, shooter, nextX.getBlock());
				return true;
			}
			velocity.setX(-velocity.getX() * BOUNCE_WALL);
			playBounceSound(nextX);
		}

		// --- 2. 壁判定 (Z軸) ---
		Location nextZ = loc.clone().add(0, 0.5, velocity.getZ() + (velocity.getZ() > 0 ? BALL_RADIUS : -BALL_RADIUS));
		if (isSolid(nextZ)) {
			if (isGlass(nextZ.getBlock())) {
				handleGoal(stand, shooter, nextZ.getBlock());
				return true;
			}
			velocity.setZ(-velocity.getZ() * BOUNCE_WALL);
			playBounceSound(nextZ);
		}

		// --- 3. 重力 ---
		velocity.setY(velocity.getY() - GRAVITY);

		// --- 4. 床・天井判定 ---
		double floorOffset = velocity.getY() < 0 ? -0.1 : 1.2;
		Location floorLoc = loc.clone().add(0, velocity.getY() + floorOffset, 0);

		if (isSolid(floorLoc)) {
			if (isGlass(floorLoc.getBlock())) {
				handleGoal(stand, shooter, floorLoc.getBlock());
				return true;
			}
			velocity.setY(-velocity.getY() * BOUNCE_GROUND);
			if (Math.abs(velocity.getY()) < 0.05)
				velocity.setY(0);
			velocity.setX(velocity.getX() * FRICTION_GROUND);
			velocity.setZ(velocity.getZ() * FRICTION_GROUND);

			if (Math.abs(velocity.getY()) > 0.1)
				playBounceSound(floorLoc);
		} else {
			velocity.multiply(FRICTION_AIR);
		}

		return false;
	}

	private void handleGoal(ArmorStand stand, Player shooter, Block glassBlock) {
		SoccerBallEntity ball = SoccerBallManager.getOrCreateBall(stand);

		// 慣性を消す
		stand.setVelocity(new Vector(0, 0, 0));
		stand.setFallDistance(0);

		if (ball != null) {
			// 回転をリセット
			ball.resetTransformation();

			// 修正ポイント: 同期テレポートを呼び出す
			Location targetLoc = shooter.getLocation().add(0, 0.5, 0);
			ball.teleportSync(targetLoc);
		}

		// 演出（音など）
		Location goalLoc = glassBlock.getLocation().add(0.5, 0.5, 0.5);
		goalLoc.getWorld().playSound(goalLoc, Sound.ENTITY_PLAYER_LEVELUP, 2.0f, 1.2f);
		goalLoc.getWorld().playSound(goalLoc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 2.0f, 1.5f);
	}

	private boolean isGlass(Block block) {
		return block.getType().name().contains("GLASS");
	}

	private void playBounceSound(Location loc) {
		Block block = loc.getBlock();
		if (block.getType().isAir())
			return;

		SoundGroup group = block.getBlockSoundGroup();
		float pitch = 1.0f + (float) (Math.random() * 0.4);
		loc.getWorld().playSound(loc, group.getStepSound(), 1.0f, pitch);
	}

	private boolean isSolid(Location loc) {
		return loc.getBlock().getType().isSolid();
	}

	@EventHandler
	public void onAnimation(PlayerAnimationEvent event) {
		if (event.getAnimationType() == PlayerAnimationType.ARM_SWING) {
			clickCountMap.computeIfPresent(event.getPlayer().getUniqueId(), (k, v) -> v + 1);
		}
	}

	public static void stopBallTask(@NotNull UUID ballUuid) {
		if (activeBallTasks.containsKey(ballUuid)) {
			activeBallTasks.get(ballUuid).cancel();
			activeBallTasks.remove(ballUuid);
		}
	}

	public static boolean isBallTask(@NotNull UUID ballUuid) {
		return activeBallTasks.containsKey(ballUuid);
	}
}