package open.sub.buckshot.utils;

import java.time.Duration;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

public class TitleUtil {
	public static void sendTitle(Player player, String mainTitle, String subTitle, int fadeInTicks, int stayTicks,
			int fadeOutTicks) {
		// Legacy形式（§やChatColor）でパース
		LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
		Component mainTitleComponent = serializer.deserialize(mainTitle != null ? mainTitle : "");
		Component subTitleComponent = serializer.deserialize(subTitle != null ? subTitle : "");

		// タイトル設定：フェードイン、表示時間、フェードアウト（tickをミリ秒に変換）
		Title.Times times = Title.Times.times(
				Duration.ofMillis(fadeInTicks * 50L), // 1tick = 50ms
				Duration.ofMillis(stayTicks * 50L),
				Duration.ofMillis(fadeOutTicks * 50L));
		Title title = Title.title(mainTitleComponent, subTitleComponent, times);

		// プレイヤーにタイトルを送信
		player.showTitle(title);
	}
}
