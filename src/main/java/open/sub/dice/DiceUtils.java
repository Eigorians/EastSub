package open.sub.dice;

import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class DiceUtils {

	public static ItemStack dice;

	public static Vector3f[] getDiceFacePositions(Vector3f center, Quaternionf rotation, float size) {
		Vector3f[] facePositions = new Vector3f[6];
		float halfSize = size / 2;
		// サイコロの面のオフセット（中心から面まで）
		Vector3f[] offsets = new Vector3f[] {
				new Vector3f(0, 0, halfSize), // 前面
				new Vector3f(0, 0, -halfSize), // 背面
				new Vector3f(halfSize, 0, 0), // 右面
				new Vector3f(-halfSize, 0, 0), // 左面
				new Vector3f(0, halfSize, 0), // 上面
				new Vector3f(0, -halfSize, 0) // 底面
		};

		// 各面の中心位置を計算
		for (int i = 0; i < 6; i++) {
			Vector3f offset = offsets[i];
			Vector3f rotatedOffset = new Vector3f(offset).rotate(rotation);
			facePositions[i] = new Vector3f(center).add(rotatedOffset);
		}

		return facePositions;
	}

	public static String getHighestFacePositionAsString(Vector3f center, Quaternionf rotation, float size) {
		Vector3f[] facePositions = getDiceFacePositions(center, rotation, size);
		Vector3f highestPosition = facePositions[0];
		int highestIndex = 0;

		for (int i = 1; i < facePositions.length; i++) {
			if (facePositions[i].y > highestPosition.y) {
				highestPosition = facePositions[i];
				highestIndex = i;
			}
		}

		// 各面の名前
		String[] faceNames = new String[] {
				"6", // 前面
				"1", // 背面
				"3", // 右面
				"4", // 左面
				"5", // 上面
				"2" // 底面
		};

		return faceNames[highestIndex];
	}

	public static Color getFaceColor(String faceName) {
		switch (faceName) {
		case "6":
			return Color.PURPLE;
		case "1":
			return Color.RED;
		case "3":
			return Color.GREEN;
		case "4":
			return Color.YELLOW;
		case "5":
			return Color.NAVY;
		case "2":
			return Color.AQUA;
		default:
			return Color.WHITE;
		}
	}
}
