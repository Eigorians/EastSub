package open.sub.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import net.md_5.bungee.api.ChatColor;

public class Transformation implements CommandExecutor, TabCompleter {

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です。");
			return true;
		}

		Player player = (Player) sender;
		Savelocations savelocations = Blockevent.generate(player.getUniqueId());

		if (args.length > 0) {
			String arg = args[0];

			switch (arg) {
			case "scale":
				if (args.length > 1) {
					try {
						double d = Double.valueOf(args[1]);

						if (d <= 20) {
							savelocations.scale = d;
							savelocations.update(player);
							player.sendMessage(ChatColor.GREEN + "スケールが " + args[1] + " に設定されました。");
						} else {
							player.sendMessage(ChatColor.RED + "スケールの値は20未満である必要があります。");
							return false;
						}
					} catch (NumberFormatException e) {
						player.sendMessage(ChatColor.RED + "無効な数値です。");
						return false;
					}
				} else {
					player.sendMessage(ChatColor.RED + "スケールの値を指定してください。");
					return false;
				}
				break;

			case "kotei":
				// roundyawのトグル
				savelocations.kotei = !savelocations.kotei;
				savelocations.update(player);
				player.sendMessage(
						ChatColor.GREEN + "roundyaw が " + (savelocations.kotei ? "固定有効" : "固定無効") + " に設定されました。");
				break;
			case "remove":
				int i = 0;
				for (Entity entity : player.getWorld().getEntities()) {
					if (entity instanceof BlockDisplay) {
						if (entity.customName() == null) {
							entity.remove();
							i++;
						}
					}
				}
				player.sendMessage("削除 :" + i + "個");
				break;
			case "facing":
				if (args.length > 1) {
					String direction = args[1].toLowerCase();
					float yaw = 0;

					switch (direction) {
					case "south":
						yaw = 0;
						break;
					case "west":
						yaw = 90;
						break;
					case "north":
						yaw = 180;
						break;
					case "east":
						yaw = -90;
						break;
					default:
						player.sendMessage(ChatColor.RED + "無効な方向です。'south', 'west', 'north', 'east'のいずれかを指定してください。");
						return false;
					}
					savelocations.yaw = yaw;
					savelocations.update(player);
					player.sendMessage(ChatColor.GREEN + "方向が " + direction + " に設定されました。");
				} else {
					player.sendMessage(ChatColor.RED + "方向を指定してください（例: 'south', 'west', 'north', 'east'）。");
					return false;
				}
				break;

			case "hide":
				savelocations.hide = !savelocations.hide;
				savelocations.update(player);
				player.sendMessage(ChatColor.GREEN + (savelocations.hide ? "非表示に設定されました。" : "表示に設定されました。"));
				break;

			case "canseefromyou":
				savelocations.canseefromyou = !savelocations.canseefromyou;
				savelocations.update(player);
				player.sendMessage(
						ChatColor.GREEN + (savelocations.canseefromyou ? "自分に見えるように設定されました。" : "視認不可能に設定されました。"));
				break;

			case "nametag":
				if (player.isOp()) {
					savelocations.nametag = !savelocations.nametag;
					player.sendMessage(
							ChatColor.GREEN + (savelocations.nametag ? "ネームタグ表示に設定されました" : "ネームタグ非表示に設定されました。"));
					savelocations.update(player);
				}
				break;

			case "setY":
				if (args.length > 1) {
					try {
						double y = Double.parseDouble(args[1]);

						if (y >= -50 && y <= 50) {
							savelocations.setY = y;
							savelocations.update(player);
							player.sendMessage(ChatColor.GREEN + "高さが " + args[1] + " に設定されました。");
						} else {
							player.sendMessage(ChatColor.RED + "高さの値は-50から50の範囲である必要があります。");
							return false;
						}
					} catch (NumberFormatException e) {
						player.sendMessage(ChatColor.RED + "無効な数値です。");
						return false;
					}
				} else {
					player.sendMessage(ChatColor.RED + "高さの値を指定してください。");
					return false;
				}
				break;

			case "sign":
				if (savelocations.isready()) {
					player.sendMessage("看板を右クリックで設定");
					Blockevent.players.add(player.getUniqueId());
				}
				break;
			case "toggle":
				UUID uuid = player.getUniqueId();
				if (Blockevent.on_off.contains(uuid)) {
					Blockevent.on_off.remove(uuid);
				} else {
					Blockevent.on_off.add(uuid);
				}
				break;

			default:
				player.sendMessage(ChatColor.RED + "無効な引数です。");
				return false;
			}

			Blockevent.map.put(player.getUniqueId(), savelocations);
		} else {
			player.sendMessage(ChatColor.RED + "引数を指定してください。");
			return false;
		}

		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if (!(sender instanceof Player)) {
			return null;
		}

		List<String> completions = new ArrayList<>();

		if (args.length == 1) {
			// 第一引数の候補
			List<String> commands = Arrays.asList("sign", "remove", "scale", "facing", "hide", "nametag",
					"canseefromyou",
					"setY",
					"kotei", "toggle");
			for (String cmd : commands) {
				if (cmd.startsWith(args[0].toLowerCase())) {
					completions.add(cmd);
				}
			}
		} else if (args.length == 2) {
			if (args[0].equalsIgnoreCase("facing")) {
				// facingの候補
				List<String> directions = Arrays.asList("south", "west", "north", "east");
				for (String dir : directions) {
					if (dir.startsWith(args[1].toLowerCase())) {
						completions.add(dir);
					}
				}
			}
		}

		return completions;
	}

}
