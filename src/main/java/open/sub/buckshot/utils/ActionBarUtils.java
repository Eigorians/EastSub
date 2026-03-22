package open.sub.buckshot.utils;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class ActionBarUtils {
	public static void sendActionBar(Player player, String s) {
		LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
		Component message = serializer.deserialize(s);

		player.sendActionBar(message);
	}
}
