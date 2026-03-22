package open.sub.buckshot.utils;

import java.time.Duration;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.md_5.bungee.api.ChatColor;
import open.sub.main.Main;

public class MessageSender {

	public static void sendOneByOne(Player player, String message, boolean useTitle) {
		new BukkitRunnable() {
			int index = 0;
			StringBuilder displayed = new StringBuilder();

			@Override
			public void run() {
				if (index >= message.length()) {
					if (useTitle) {
						player.resetTitle(); // タイトルをクリア
					}
					cancel(); // タスク終了
					return;
				}

				char currentChar = message.charAt(index);
				if (currentChar != '/') {
					displayed.append(currentChar);
				}

				if (useTitle) {
					MiniMessage miniMessage = MiniMessage.miniMessage();
					Component mainTitle = miniMessage.deserialize(message.replace('&', '<').replace("§", "<"));

					Component subTitle = Component.empty();

					Title.Times times = Title.Times.times(
							Duration.ofMillis(0), // フェードイン
							Duration.ofMillis(3000), // 表示時間（60tick）
							Duration.ofMillis(4000) // フェードアウト（80tick）
					);
					Title title = Title.title(mainTitle, subTitle, times);

					player.showTitle(title);
				} else {
					// チャットで1文字ずつ表示
					player.sendMessage(ChatColor.translateAlternateColorCodes('&', displayed.toString()));
				}

				index++;

				if (currentChar == '/') {
					this.getTaskId(); // 次の実行を遅延
					new BukkitRunnable() {
						@Override
						public void run() {
							// ディレイ後の次の文字へ
						}
					}.runTaskLater(Main.getInstance(), 20L);
				}
			}
		}.runTaskTimer(Main.getInstance(), 0L, 5L); // 0.25秒（5tick）ごとに実行
	}
}