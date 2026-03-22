package open.sub.dice;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import net.md_5.bungee.api.ChatColor;
import open.sub.main.Main;

public class Textevent implements Listener {

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onPlayerInteract(PlayerInteractEvent event) {
		if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
			Block clickedBlock = event.getClickedBlock();
			if (clickedBlock != null && clickedBlock.getType() == Material.STONE_BUTTON) {
				Location loc = clickedBlock.getLocation();
				loc.setY(loc.getY() - 1);
				Block attachedBlock = loc.getBlock();
				if (attachedBlock.getType() == Material.GLASS) {
					for (BlockFace face : BlockFace.values()) {
						Block adjacentBlock = attachedBlock.getRelative(face);
						if (adjacentBlock.getState() instanceof Sign) {
							Sign sign = (Sign) adjacentBlock.getState();
							Player player = event.getPlayer();
							String message = ChatColor.WHITE + "[" + ChatColor.GREEN + "スゴロク" + ChatColor.WHITE + "] ";

							Block blockBelow = attachedBlock.getRelative(BlockFace.DOWN);
							if (blockBelow.getType().toString().endsWith("_CONCRETE")) {
								String colorName = blockBelow.getType().toString().split("_")[0];
								ChatColor color = getColorFromConcrete(colorName);
								message = message + color + "";
								for (String s : sign.getLines()) {
									message = message + s + " ";
								}
								if (Main.getInstance().isBroadcastEnabled()) {
									Bukkit.broadcastMessage(player.getName() + ">" + message);
								} else {
									player.sendMessage(message);
								}
								if (color == ChatColor.RED || color == ChatColor.GREEN || color == ChatColor.BLUE
										|| color == ChatColor.YELLOW) {
									Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + player.getName()
											+ " [\"\",{\"text\":\"(\",\"underlined\":true},{\"text\":\"\\u3084\\u308a\\u307e\\u3059\",\"underlined\":true,\"color\":\"dark_green\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/dice yes\"}},{\"text\":\"!\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/dice yes\"}},{\"text\":\" /\"},{\"text\":\" \",\"underlined\":true,\"color\":\"dark_red\"},{\"text\":\"\\u3084\\u308a\\u307e\\u305b\\u3093\",\"underlined\":true,\"color\":\"dark_red\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/dice no\"}},{\"text\":\")\",\"underlined\":true,\"color\":\"dark_red\"}]");
									player.sendMessage(ChatColor.RED + "できない場合は元のマスに戻る");
								}
							}
						}
					}
				}
			}
		}
	}

	private ChatColor getColorFromConcrete(String colorName) {
		switch (colorName.toUpperCase()) {
		case "WHITE":
			return ChatColor.WHITE;
		case "ORANGE":
			return ChatColor.GOLD;
		case "MAGENTA":
			return ChatColor.LIGHT_PURPLE;
		case "LIGHT_BLUE":
			return ChatColor.AQUA;
		case "YELLOW":
			return ChatColor.YELLOW;
		case "LIME":
			return ChatColor.GREEN;
		case "PINK":
			return ChatColor.LIGHT_PURPLE;
		case "GRAY":
			return ChatColor.DARK_GRAY;
		case "LIGHT_GRAY":
			return ChatColor.GRAY;
		case "CYAN":
			return ChatColor.DARK_AQUA;
		case "PURPLE":
			return ChatColor.DARK_PURPLE;
		case "BLUE":
			return ChatColor.BLUE;
		case "BROWN":
			return ChatColor.GOLD;
		case "GREEN":
			return ChatColor.DARK_GREEN;
		case "RED":
			return ChatColor.RED;
		case "BLACK":
			return ChatColor.BLACK;
		default:
			return ChatColor.WHITE;
		}
	}
}
