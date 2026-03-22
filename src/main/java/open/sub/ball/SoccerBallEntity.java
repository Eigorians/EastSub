package open.sub.ball;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import open.sub.main.Main;

public class SoccerBallEntity {
	private final ArmorStand base;
	private final List<BlockDisplay> parts = new ArrayList<>();
	private final Map<BlockDisplay, Vector3f> initialOffsets = new HashMap<>();
	private final Quaternionf currentRotation = new Quaternionf();

	private static final float BALL_RADIUS = 0.3f;
	private static final float CENTER_Y = -1.75f; // 全体の中心軸

	public static final String BALL_TAG = "soccer_ball";
	private static final NamespacedKey PART_KEY = new NamespacedKey(Main.getInstance(), "part_id");

	public SoccerBallEntity(ArmorStand existingStand) {
		this.base = existingStand;
		for (Entity passenger : existingStand.getPassengers()) {
			if (passenger instanceof BlockDisplay bd) {
				parts.add(bd);
				bd.setInterpolationDuration(1);
				bd.setInterpolationDelay(0);
				String partId = bd.getPersistentDataContainer().get(PART_KEY, PersistentDataType.STRING);
				if (partId != null) {
					initialOffsets.put(bd, getInitialOffsetById(partId));
				}
			}

		}
	}

	public SoccerBallEntity(Location loc) {
		Location spawnLoc = loc.clone();
		spawnLoc.setYaw(0);
		spawnLoc.setPitch(0);
		this.base = (ArmorStand) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.ARMOR_STAND);
		base.setSilent(true);
		base.setInvisible(true);
		NamespacedKey key = new NamespacedKey(Main.getInstance(), "ball_type");
		base.getPersistentDataContainer().set(key, PersistentDataType.STRING, BALL_TAG);

		setupParts();
	}

	// SoccerBallEntity.java 内に追加

	public void teleportSync(Location loc) {
		// 1. 全パーツの補完を一時的に0（即時反映）にする
		for (BlockDisplay part : parts) {
			part.setInterpolationDuration(0);
		}

		// 2. 本体をテレポート
		base.teleport(loc);

		// 3. 1tick後に補完設定を元に戻す（これを行わないと回転がカクカクになる）
		org.bukkit.Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
			for (BlockDisplay part : parts) {
				if (part.isValid()) {
					part.setInterpolationDuration(1);
				}
			}
		}, 1L);
	}

	private void setupParts() {
		// 基点コア
		createPart(Material.WHITE_CONCRETE, "core", new Vector3f(0, -1.75f, 0), new Vector3f(0.29f, 0.29f, 0.29f));

		// 上面
		createPart(Material.BLACK_CONCRETE, "up1", new Vector3f(0.10f, -1.65f, 0.10f), new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "up2", new Vector3f(-0.10f, -1.65f, 0.10f), new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "up3", new Vector3f(0.10f, -1.65f, -0.10f), new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "up4", new Vector3f(-0.10f, -1.65f, -0.10f),
				new Vector3f(0.1f, 0.1f, 0.1f));

		// 下面
		createPart(Material.BLACK_CONCRETE, "down1", new Vector3f(0.10f, -1.85f, 0.10f),
				new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "down2", new Vector3f(-0.10f, -1.85f, 0.10f),
				new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "down3", new Vector3f(0.10f, -1.85f, -0.10f),
				new Vector3f(0.1f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "down4", new Vector3f(-0.10f, -1.85f, -0.10f),
				new Vector3f(0.1f, 0.1f, 0.1f));

		// 白軸
		createPart(Material.WHITE_CONCRETE, "ax_y", new Vector3f(0, -1.75f, 0), new Vector3f(0.2f, 0.4f, 0.2f));
		createPart(Material.WHITE_CONCRETE, "ax_x", new Vector3f(0, -1.75f, 0), new Vector3f(0.4f, 0.2f, 0.2f));
		createPart(Material.WHITE_CONCRETE, "ax_z", new Vector3f(0, -1.75f, 0), new Vector3f(0.2f, 0.2f, 0.4f));

		// 黒軸 (0.41f で表面に露出)
		createPart(Material.BLACK_CONCRETE, "bx_y", new Vector3f(0, -1.75f, 0), new Vector3f(0.1f, 0.41f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "bx_x", new Vector3f(0, -1.75f, 0), new Vector3f(0.41f, 0.1f, 0.1f));
		createPart(Material.BLACK_CONCRETE, "bx_z", new Vector3f(0, -1.75f, 0), new Vector3f(0.1f, 0.1f, 0.41f));
	}

	private void createPart(Material material, String id, Vector3f offset, Vector3f scale) {
		BlockDisplay display = base.getWorld().spawn(base.getLocation(), BlockDisplay.class);
		display.setBlock(material.createBlockData());
		display.getPersistentDataContainer().set(PART_KEY, PersistentDataType.STRING, id);

		Vector3f centeredOffset = new Vector3f(offset.x - scale.x / 2, offset.y - scale.y / 2, offset.z - scale.z / 2);

		Transformation t = display.getTransformation();
		t.getTranslation().set(centeredOffset);
		t.getScale().set(scale);
		display.setTransformation(t);
		display.setInterpolationDuration(1);

		base.addPassenger(display);
		parts.add(display);
		initialOffsets.put(display, centeredOffset);
	}

	private Vector3f getInitialOffsetById(String id) {
		switch (id) {
		case "core":
			return new Vector3f(-0.145f, -1.895f, -0.145f);
		case "up1":
			return new Vector3f(0.05f, -1.7f, 0.05f);
		case "up2":
			return new Vector3f(-0.15f, -1.7f, 0.05f);
		case "up3":
			return new Vector3f(0.05f, -1.7f, -0.15f);
		case "up4":
			return new Vector3f(-0.15f, -1.7f, -0.15f);
		case "down1":
			return new Vector3f(0.05f, -1.9f, 0.05f);
		case "down2":
			return new Vector3f(-0.15f, -1.9f, 0.05f);
		case "down3":
			return new Vector3f(0.05f, -1.9f, -0.15f);
		case "down4":
			return new Vector3f(-0.15f, -1.9f, -0.15f);
		case "ax_y":
			return new Vector3f(-0.1f, -1.95f, -0.1f);
		case "ax_x":
			return new Vector3f(-0.2f, -1.85f, -0.1f);
		case "ax_z":
			return new Vector3f(-0.1f, -1.85f, -0.2f);
		case "bx_y":
			return new Vector3f(-0.05f, -1.955f, -0.05f);
		case "bx_x":
			return new Vector3f(-0.205f, -1.8f, -0.05f);
		case "bx_z":
			return new Vector3f(-0.05f, -1.8f, -0.205f);
		default:
			return new Vector3f(0, CENTER_Y, 0);
		}
	}

	public void resetTransformation() {
		currentRotation.identity();
		for (BlockDisplay part : parts) {
			Vector3f initialPos = initialOffsets.get(part);
			if (initialPos == null)
				continue;
			Transformation trans = part.getTransformation();
			trans.getTranslation().set(initialPos);
			trans.getLeftRotation().identity();
			part.setTransformation(trans);
		}
	}

	public void rotate(Vector velocity) {
		double speed = velocity.length();
		if (speed < 0.01)
			return;

		Vector3f moveDir = new Vector3f((float) velocity.getX(), 0, (float) velocity.getZ()).normalize();
		// 直感的な前回転 (上 x 進行方向 = 右方向の回転軸)
		Vector3f axis = new Vector3f(0, 1, 0).cross(moveDir).normalize();
		float angle = (float) (speed / BALL_RADIUS);

		currentRotation.premul(new Quaternionf().setAngleAxis(angle, axis.x, axis.y, axis.z));
		Vector3f ballCenter = new Vector3f(0, CENTER_Y, 0);

		for (BlockDisplay part : parts) {
			Vector3f initialPos = initialOffsets.get(part);
			if (initialPos == null)
				continue;
			Transformation trans = part.getTransformation();

			// 公転：中心を軸に位置を回転
			Vector3f relativePos = new Vector3f(initialPos).sub(ballCenter);
			currentRotation.transform(relativePos);
			trans.getTranslation().set(ballCenter.x + relativePos.x, ballCenter.y + relativePos.y,
					ballCenter.z + relativePos.z);

			// 自転：パーツ自体の向きを回転
			trans.getLeftRotation().set(currentRotation);
			part.setTransformation(trans);
		}
	}

	public void remove() {
		parts.forEach(BlockDisplay::remove);
		base.remove();
	}

	public ArmorStand getBase() {
		return base;
	}
}