package open.sub.senkou;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import open.sub.main.Main;

public class SenkoCommand implements CommandExecutor, TabCompleter {

	private final Main plugin;

	public SenkoCommand(Main plugin) {
		this.plugin = plugin;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

		if (args.length == 0 || args[0].equalsIgnoreCase("top")) {
			showTopRanking(sender);
			return true;
		}

		if (args[0].equalsIgnoreCase("history")) {
			int limit = 15;
			if (args.length >= 2) {
				try {
					limit = Integer.parseInt(args[1]);
				} catch (NumberFormatException e) {
					sender.sendMessage(Component.text("数値を入力してください！", NamedTextColor.RED));
					return true;
				}
			}
			showHistory(sender, limit);
			return true;
		}

		sender.sendMessage(Component.text("/senko top または /senko history [件数]", NamedTextColor.YELLOW));
		return true;
	}

	private void showTopRanking(CommandSender sender) {
		List<Map<?, ?>> top = plugin.getConfig().getMapList("top");
		if (top.isEmpty()) {
			sender.sendMessage(Component.text("トップ記録がありません！", NamedTextColor.RED));
			return;
		}

		sender.sendMessage(Component.text("=== 線香花火 最長記録 TOP10 ===", NamedTextColor.GOLD));
		int rank = 1;
		for (Map<?, ?> entry : top) {
			String name = (String) entry.get("player");
			double seconds = ((Number) entry.get("seconds")).doubleValue();
			sender.sendMessage(Component.text(
					String.format("%d位: %s - %.1f 秒", rank++, name, seconds),
					NamedTextColor.GREEN));
		}
	}

	private void showHistory(CommandSender sender, int limit) {
		List<Map<?, ?>> records = plugin.getConfig().getMapList("records");
		if (records.isEmpty()) {
			sender.sendMessage(Component.text("記録が見つかりません！", NamedTextColor.RED));
			return;
		}

		sender.sendMessage(Component.text(String.format("=== 全体の最新%d件の記録 ===", limit), NamedTextColor.AQUA));

		// 最新(limit)件を取得
		List<Map<?, ?>> recent = records.subList(Math.max(0, records.size() - limit), records.size());
		int count = 1;
		for (Map<?, ?> entry : recent) {
			String name = (String) entry.get("player");
			double seconds = ((Number) entry.get("seconds")).doubleValue();
			sender.sendMessage(Component.text(
					String.format("%d: %s - %.1f 秒", count++, name, seconds),
					NamedTextColor.WHITE));
		}
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
		List<String> completions = new ArrayList<>();

		if (args.length == 1) {
			// 第一引数は "top" と "history" の候補を出す
			String partial = args[0].toLowerCase();
			if ("top".startsWith(partial)) {
				completions.add("top");
			}
			if ("history".startsWith(partial)) {
				completions.add("history");
			}
		} else if (args.length == 2) {
			// 2番目の引数は数字なので何も補完しない（もしくは候補として数字の例を返してもよい）
			// ここでは補完しない空リストを返す
		}

		return completions;
	}
}
