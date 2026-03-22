package open.sub.buckshot.utils;

import org.bukkit.Bukkit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class BroadcastUtil {
	public static void broadcastMessage(String message) {
		LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
		Component component = serializer.deserialize(message != null ? message : "");
		Bukkit.getServer().sendMessage(component);
	}
}
