package open.sub.buckshot.utils;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import open.sub.main.Main;

public class DisplayUtil {
	private TextDisplay display;

	// コンストラクタでプラグインインスタンスを受け取る

	// 基本的なディスプレイ生成
	public void createDisplay(Location location) {
		Location l = location.clone();
		l.setY(location.getY() + 0.5);
		display = location.getWorld().spawn(l, TextDisplay.class);
		display.setBillboard(Billboard.CENTER);
		Transformation transformation = display.getTransformation();
		transformation.getScale().set(2);
		display.setTransformation(transformation);
	}

	// メッセージ付きディスプレイ生成
	public void createDisplay(Location location, String message) {
		display = location.getWorld().spawn(location, TextDisplay.class);
		display.text(Component.text(message));
	}

	public void setMessageNodelay(int bullet, Component message) {
		if (display != null) {
			Component prefix = Component.text("残り:", NamedTextColor.YELLOW)
					.append(Component.text(bullet + "発", NamedTextColor.DARK_RED))
					.append(Component.text("[", NamedTextColor.WHITE));
			Component suffix = Component.text("]", NamedTextColor.WHITE);

			display.text(prefix.append(message).append(suffix));
		}
	}

	public void setMessage(int bullet, Component message) {
		if (display == null || display.isDead()) {
			return;
		}

		// プレフィックスとサフィックスを定義
		Component prefix = Component.text("残り:", NamedTextColor.YELLOW)
				.append(Component.text(bullet + "発", NamedTextColor.DARK_RED))
				.append(Component.text("[", NamedTextColor.WHITE));
		Component suffix = Component.text("]", NamedTextColor.WHITE);

		// メッセージをプレーンテキストに変換
		String plainMessage = PlainTextComponentSerializer.plainText().serialize(message);
		int messageLength = plainMessage.length();

		// アニメーション用のタスク
		new BukkitRunnable() {
			int index = 0;

			@Override
			public void run() {
				if (display == null || display.isDead()) {
					cancel();
					return;
				}

				// メッセージ全体を表示して終了
				if (index >= messageLength) {
					display.text(prefix.append(message).append(suffix));
					display.getWorld().playSound(display.getLocation(), Sound.BLOCK_IRON_DOOR_CLOSE, 3.0F, 2.0F);
					cancel();
					return;
				}

				// 部分メッセージを表示
				display.getWorld().playSound(display.getLocation(), Sound.ITEM_FLINTANDSTEEL_USE, 3.0F, 0.6F);
				String partialText = plainMessage.substring(0, index + 1);
				display.text(prefix.append(Component.text(partialText)).append(suffix));
				index++;
			}
		}.runTaskTimer(JavaPlugin.getPlugin(Main.class), 0L, 5L); // 0.25秒間隔
	}

	// NEW: テキストのスケール（拡大縮小）を設定
	public void setScale(float scaleX, float scaleY, float scaleZ) {
		if (display != null) {
			Transformation transformation = display.getTransformation();
			transformation.getScale().set(scaleX, scaleY, scaleZ);
			display.setTransformation(transformation);
		}
	}

	// NEW: 背景色の設定
	public void setBackgroundColor(Color color) {
		if (display != null) {
			display.setBackgroundColor(color);
		}
	}

	// NEW: テキストの透明度を設定（0.0f ～ 1.0f）
	public void setTextOpacity(float opacity) {
		if (display != null) {
			display.setTextOpacity((byte) (opacity * 255));
		}
	}

	// NEW: フェードアウトアニメーション（透明度を徐々に下げる）
	public void setRotation(float yaw, float pitch) {
		if (display != null) {
			Transformation transformation = display.getTransformation();
			transformation.getLeftRotation().setAngleAxis((float) Math.toRadians(yaw), 0, 1, 0);
			transformation.getRightRotation().setAngleAxis((float) Math.toRadians(pitch), 1, 0, 0);
			display.setTransformation(transformation);
		}
	}

	// NEW: ディスプレイを削除
	public void remove() {
		if (display != null && display.isValid()) {
			display.remove();
			display = null;
		}
	}

	// NEW: ディスプレイが有効か確認
	public boolean isValid() {
		return display != null && display.isValid();
	}

	// NEW: 現在のディスプレイを取得
	public TextDisplay getDisplay() {
		return display;
	}
}