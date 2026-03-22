package open.sub.buckshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

import net.kyori.adventure.text.format.NamedTextColor;
import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.TitleUtil;
import open.sub.main.Config;

public class BuckshotCommand implements CommandExecutor, TabCompleter {

	private final BuckShotManager manager;

	public BuckshotCommand(BuckShotManager buckShotManager) {
		this.manager = buckShotManager;
	}

	private Team createOrResetTeam(String teamName) {
		if (manager.scoreboard == null) {
			throw new IllegalStateException("スコアボードが初期化されていません。");
		}
		Team team = manager.scoreboard.getTeam(teamName);
		if (team != null) {
			team.unregister();
		}
		team = manager.scoreboard.registerNewTeam(teamName);
		team.color(NamedTextColor.GRAY);
		return team;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です。");
			return true;
		}
		Player player = (Player) sender;

		if (args.length < 1) {
			sendHelpMessage(sender);
			return true;
		}

		String subCommand = args[0].toLowerCase();
		switch (subCommand) {
		case "create":
			BuckShotManager.endGame();
			if (args.length < 2) {
				sender.sendMessage(ChatColor.RED + "使い方: /buckshot create [player1] [player2] ...");
				return true;
			}
			try {
				Team team = createOrResetTeam("Buckshot");
				for (int i = 1; i < args.length; i++) {
					Player target = Bukkit.getPlayerExact(args[i]);
					if (target != null && target.isOnline()) {
						if (!team.hasEntry(target.getName())) {
							team.addEntry(target.getName());
							sender.sendMessage(ChatColor.GREEN + target.getName() + " をBuckshotチームに追加しました。");
						} else {
							sender.sendMessage(ChatColor.GRAY + target.getName() + " は既にチームにいます。");
						}
					} else {
						sender.sendMessage(ChatColor.YELLOW + args[i] + " はオンラインではありません。");
					}
				}
			} catch (IllegalStateException e) {
				sender.sendMessage(ChatColor.RED + e.getMessage());
				return true;
			}
			break;

		case "start":
			BuckShotManager.endGame();
			if (manager.scoreboard == null) {
				sender.sendMessage(ChatColor.RED + "スコアボードが初期化されていません。");
				return true;
			}
			Team buckshot = manager.scoreboard.getTeam("Buckshot");
			if (buckshot == null || buckshot.getEntries().isEmpty()) {
				sender.sendMessage(ChatColor.RED + "Buckshotチームが存在しないか、プレイヤーがいません。");
				return true;
			}
			if (buckshot.getEntries().size() < 2) {
				sender.sendMessage(ChatColor.RED + "最低2人以上のプレイヤーが必要です。");
				return true;
			}
			sender.sendMessage(ChatColor.GOLD + "=== Buckshot 試合開始！ ===");
			for (String entry : buckshot.getEntries()) {
				Player pl = Bukkit.getPlayerExact(entry);
				if (pl != null && pl.isOnline()) {
					TitleUtil.sendTitle(player, ChatColor.GOLD + "BuckShot 開始！", ChatColor.GRAY + "生き残れ！", 10, 70, 20);
					pl.playSound(pl.getLocation(), Sound.AMBIENT_CAVE, 1.0f, 0.1f);
				}
			}
			BuckShotManager.setGame(buckshot, player.getWorld());
			break;

		case "center":
			Location playerLoc = player.getLocation();
			// ブロックの中心に調整（X, Zは整数、Yはブロックの中心）
			Location center = new Location(
					playerLoc.getWorld(),
					playerLoc.getBlockX() + 0.5,
					playerLoc.getBlockY() + 0.5,
					playerLoc.getBlockZ() + 0.5);
			Config.setconfig("buckshot.center", center);
			BuckShotManager.setCenterLocation(player.getWorld(), center);
			player.sendMessage(ChatColor.GREEN + "中心座標をブロックの中心に設定しました: " +
					String.format("X: %.2f, Y: %.2f, Z: %.2f", center.getX(), center.getY(), center.getZ()));
			break;

		case "end":
			BuckShotManager.endGame();
			if (manager.scoreboard == null) {
				return true;
			}
			Team endTeam = manager.scoreboard.getTeam("Buckshot");
			if (endTeam != null) {
				endTeam.unregister();
			}
			break;

		default:
			sendHelpMessage(sender);
			break;
		}
		return true;
	}

	private void sendHelpMessage(CommandSender sender) {
		sender.sendMessage(ChatColor.RED + "使い方: /buckshot <create|start|center|end>");
		sender.sendMessage(ChatColor.YELLOW + "  create [player1] [player2] ... - チームを作成");
		sender.sendMessage(ChatColor.YELLOW + "  start - ゲームを開始");
		sender.sendMessage(ChatColor.YELLOW + "  center - 中心座標を設定");
		sender.sendMessage(ChatColor.YELLOW + "  end - ゲームを終了");
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		List<String> completions = new ArrayList<>();
		if (args.length == 1) {
			completions.addAll(Arrays.asList("create", "start", "center", "end"));
		} else if (args.length >= 2) {
			for (Player player : Bukkit.getOnlinePlayers()) {
				completions.add(player.getName());
			}
		}
		return completions;
	}
}