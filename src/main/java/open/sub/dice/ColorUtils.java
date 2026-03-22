package open.sub.dice;

import org.bukkit.Color;

import net.md_5.bungee.api.ChatColor;

public class ColorUtils {
	public static ChatColor toChatColor(Color color) {
		if (color.equals(Color.AQUA)) {
			return ChatColor.AQUA;
		} else if (color.equals(Color.BLACK)) {
			return ChatColor.BLACK;
		} else if (color.equals(Color.BLUE)) {
			return ChatColor.BLUE;
		} else if (color.equals(Color.FUCHSIA)) {
			return ChatColor.LIGHT_PURPLE;
		} else if (color.equals(Color.GRAY)) {
			return ChatColor.GRAY;
		} else if (color.equals(Color.GREEN)) {
			return ChatColor.GREEN;
		} else if (color.equals(Color.LIME)) {
			return ChatColor.GREEN;
		} else if (color.equals(Color.MAROON)) {
			return ChatColor.DARK_RED;
		} else if (color.equals(Color.NAVY)) {
			return ChatColor.DARK_BLUE;
		} else if (color.equals(Color.OLIVE)) {
			return ChatColor.YELLOW;
		} else if (color.equals(Color.ORANGE)) {
			return ChatColor.GOLD;
		} else if (color.equals(Color.PURPLE)) {
			return ChatColor.DARK_PURPLE;
		} else if (color.equals(Color.RED)) {
			return ChatColor.RED;
		} else if (color.equals(Color.SILVER)) {
			return ChatColor.GRAY;
		} else if (color.equals(Color.TEAL)) {
			return ChatColor.DARK_AQUA;
		} else if (color.equals(Color.WHITE)) {
			return ChatColor.WHITE;
		} else if (color.equals(Color.YELLOW)) {
			return ChatColor.YELLOW;
		}
		return ChatColor.WHITE; // デフォルト
	}
}
