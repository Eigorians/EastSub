package open.sub.ball.events;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import open.sub.ball.SoccerBallEntity;

public class BallHoldListener implements Listener {
	private final NamespacedKey ballKey;

	public BallHoldListener(Plugin plugin) {
		this.ballKey = new NamespacedKey(plugin, "ball_type");
	}

	@EventHandler
	public void onRightClick(PlayerInteractAtEntityEvent event) {
		if (event.getHand() != EquipmentSlot.HAND)
			return;

		if (!(event.getRightClicked() instanceof ArmorStand stand))
			return;

		String tag = stand.getPersistentDataContainer().get(ballKey, PersistentDataType.STRING);
		if (!SoccerBallEntity.BALL_TAG.equals(tag))
			return;

		UUID ballUuid = stand.getUniqueId();

		// 動いているかどうかの判定
		boolean isMoving = stand.getVelocity().length() > 0.01 || BallKickListener.isBallTask(ballUuid);

		if (!isMoving) {
			return;
		}

		// 1. 移動タスクを停止
		BallKickListener.stopBallTask(ballUuid);

		// 2. ターゲット座標（足元の少し先）を計算
		Location ballLoc = stand.getLocation();
		Location playerLoc = event.getPlayer().getLocation();

		// プレイヤーの向きを取得（垂直方向は無視して水平方向のみ）
		Vector direction = playerLoc.getDirection().setY(0);
		if (direction.lengthSquared() > 0) {
			direction.normalize();
		}

		// 足元から前方0.8ブロックの位置を目標地点にする
		Location targetLoc = playerLoc.clone().add(direction.multiply(0.8));

		// 3. ボールからターゲットへのベクトルを計算
		Vector velocityToPlayer = targetLoc.toVector().subtract(ballLoc.toVector());

		// ターゲットとの距離が近すぎないかチェックして速度を設定
		double distance = velocityToPlayer.length();
		if (distance > 0.1) {
			velocityToPlayer.normalize().multiply(0.3); // 吸い寄せ速度
			velocityToPlayer.setY(0.1); // 少し浮かせる
		} else {
			velocityToPlayer = new Vector(0, 0, 0); // すでに足元なら停止
		}

		stand.setVelocity(velocityToPlayer);

		// 4. エフェクトと後処理
		stand.getWorld().playSound(
				stand.getLocation(),
				Sound.BLOCK_ANVIL_STEP,
				1.0f, // 音量は1.0f(最大)で十分響きます。30fは減衰距離の設定になります
				1.1f);
		stand.setFallDistance(0);
		event.setCancelled(true);
	}

	public static void releaseHold(java.util.UUID ballUuid) {
	}

}