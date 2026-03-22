package open.sub.dice;

import java.util.Random;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.BroadcastUtil;
import open.sub.main.Main;

public class RollDiceTask extends BukkitRunnable {
	private static final float DECAY_FACTOR = 0.98f; // 速度の減衰係数
	private static final float MIN_SPEED = 0.05f; // 停止判定の最小速度
	private static final float MIN_ROTATION_SPEED = 0.02f; // 回転の最小速度
	private static final float BOUNCE_MULTIPLIER = 0.7f; // バウンド時の速度変化率
	private static final float RANDOMNESS_FACTOR = 0.3f; // ランダム性の係数

	private final ItemDisplay itemDisplay;
	private Vector velocity;
	private int ticks = 0;
	private Quaternionf rotation = new Quaternionf();
	private float rotationSpeed = 0.5f; // 初期回転速度
	private boolean b = true;
	private String message = "";
	private Color color = Color.WHITE;
	private boolean cancel = false;
	private final Player player;
	private final Random random = new Random();

	public RollDiceTask(ItemDisplay itemDisplay, Vector initialVelocity, Player player) {
		this.player = player;
		this.itemDisplay = itemDisplay;
		Main.getInstance().getDisplays().add(itemDisplay);
		itemDisplay.setGlowing(true);
		itemDisplay.setGlowColorOverride(Color.WHITE);
		this.velocity = initialVelocity;
		// ランダムな初期回転を設定
		this.rotation = new Quaternionf().rotateXYZ((float) (Math.random() * 2 * Math.PI),
				(float) (Math.random() * 2 * Math.PI), (float) (Math.random() * 2 * Math.PI));
	}

	@Override
	public void run() {
		if (ticks >= 200) { // 10秒後に止める
			itemDisplay.remove();
			this.cancel();
			return;
		}

		try {
			if (!cancel) {
				// 現在の位置
				Location currentLocation = itemDisplay.getLocation().clone().add(velocity);
				currentLocation.setPitch(0);
				currentLocation.setYaw(0);

				// サイコロの接触方向の確認
				Block blockBelow = currentLocation.clone().add(0, -0.8, 0).getBlock(); // サイコロの下の中心
				Block blockAbove = currentLocation.clone().add(0, 0.8, 0).getBlock(); // サイコロの上の中心
				Block blockLeft = currentLocation.clone().add(-0.8, 0, 0).getBlock(); // サイコロの左
				Block blockRight = currentLocation.clone().add(0.8, 0, 0).getBlock(); // サイコロの右
				Block blockFront = currentLocation.clone().add(0, 0, -0.8).getBlock(); // サイコロの前
				Block blockBack = currentLocation.clone().add(0, 0, 0.8).getBlock(); // サイコロの後

				boolean bounced = false;

				Vector newVelocity = velocity.clone();

				if (!blockBelow.getType().isAir() && velocity.getY() < 0) {
					newVelocity.setY(-velocity.getY() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}
				if (!blockAbove.getType().isAir() && velocity.getY() > 0) {
					newVelocity.setY(-velocity.getY() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}
				if (!blockLeft.getType().isAir() && velocity.getX() < 0) {
					newVelocity.setX(-velocity.getX() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}
				if (!blockRight.getType().isAir() && velocity.getX() > 0) {
					newVelocity.setX(-velocity.getX() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}
				if (!blockFront.getType().isAir() && velocity.getZ() < 0) {
					newVelocity.setZ(-velocity.getZ() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}
				if (!blockBack.getType().isAir() && velocity.getZ() > 0) {
					newVelocity.setZ(-velocity.getZ() * BOUNCE_MULTIPLIER
							* (1 + random.nextFloat() * RANDOMNESS_FACTOR - RANDOMNESS_FACTOR / 2));
					bounced = true;
				}

				// 減衰処理
				if (bounced) {
					newVelocity.multiply(0.9);
					velocity.copy(newVelocity); // 反発処理後の速度を適用
				} else {
					// 重力の加速度
					velocity.add(new Vector(0, -0.1, 0));
				}

				if (velocity.length() < MIN_SPEED && rotationSpeed == 0) {
					cancel = true;
				}

				// 回転アニメーションの更新
				rotationSpeed *= 0.95; // 回転速度の減衰
				if (rotationSpeed < MIN_ROTATION_SPEED) {
					if (b) {
						b = false;

						Quaternionf finalRotation = itemDisplay.getTransformation().getLeftRotation();
						Vector3f eulerAngles = finalRotation.getEulerAnglesXYZ(new Vector3f());

						// 各オイラー角を最も近い90度の倍数に丸める
						float roundedX = (float) (Math.round(eulerAngles.x / (Math.PI / 2)) * (Math.PI / 2));
						float roundedY = (float) (Math.round(eulerAngles.y / (Math.PI / 2)) * (Math.PI / 2));
						float roundedZ = (float) (Math.round(eulerAngles.z / (Math.PI / 2)) * (Math.PI / 2));

						Quaternionf adjustedRotation = new Quaternionf().rotateXYZ(roundedX, roundedY,
								roundedZ);
						Transformation adjustedTransformation = new Transformation(new Vector3f(), adjustedRotation,
								new Vector3f(2, 2, 2), new Quaternionf());
						itemDisplay.setTransformation(adjustedTransformation);
						itemDisplay.setInterpolationDelay(0);
						itemDisplay.setInterpolationDuration(10);

						// サイコロの面に応じた色を設定
						String highestFace = DiceUtils.getHighestFacePositionAsString(eulerAngles, adjustedRotation, 2);
						message = DiceUtils.getHighestFacePositionAsString(eulerAngles, adjustedRotation, 2);
						color = DiceUtils.getFaceColor(highestFace);
						rotationSpeed = 0;
						if (message.equals("5")) {
							currentLocation.setY(currentLocation.getY() + 0.5);
							itemDisplay.teleport(currentLocation);
						}
					}
				} else {
					rotation.rotateXYZ(rotationSpeed, rotationSpeed, rotationSpeed);
					Transformation transformation = new Transformation(new Vector3f(), rotation, new Vector3f(2, 2, 2),
							new Quaternionf());
					itemDisplay.setTransformation(transformation);
					itemDisplay.setInterpolationDelay(0);
					itemDisplay.setInterpolationDuration(1);
				}
				itemDisplay.teleport(currentLocation);

				// 速度の減衰
				velocity.multiply(DECAY_FACTOR); // 空気抵抗をシミュレート

				// 速度が非常に低くなった場合、停止させる
				if (velocity.length() < MIN_SPEED && rotationSpeed == 0) {
					ChatColor chatColor = ColorUtils.toChatColor(color);
					if (Main.getInstance().isBroadcastEnabled()) {
						BroadcastUtil.broadcastMessage(player.getName() + ": " + chatColor + message);
					} else {
						player.sendMessage(chatColor + message);
					}
					cancel = true;
					itemDisplay.setGlowColorOverride(color);
					cancel = true;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		ticks++;
	}

	double roundToNearestHalf(double value) {
		value = Math.round(value);
		return value + 0.5;
	}
}
