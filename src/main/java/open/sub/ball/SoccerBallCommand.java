package open.sub.ball;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter; // 追加
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import open.sub.main.Main;

public class SoccerBallCommand implements CommandExecutor, TabCompleter { // TabCompleterを実装

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player player)) {
			sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です.");
			return true;
		}

		if (args.length > 0 && args[0].equalsIgnoreCase("remove")) {
			int count = 0;
			NamespacedKey ballKey = new NamespacedKey(Main.getInstance(), "ball_type");

			// マネージャーのキャッシュとワールド上の実体を両方掃除
			for (Entity entity : player.getWorld().getEntities()) {
				if (entity instanceof ArmorStand stand) {
					String tag = stand.getPersistentDataContainer().get(ballKey, PersistentDataType.STRING);
					if (SoccerBallEntity.BALL_TAG.equals(tag)) {
						SoccerBallManager.getOrCreateBall(stand).remove();
						count++;
					}
				}
			}
			SoccerBallManager.clearCache();
			player.sendMessage(ChatColor.GREEN + "すべてのサッカーボールを削除しました (" + count + "個).");
			return true;
		}

		// ボール生成
		SoccerBallEntity ball = new SoccerBallEntity(player.getLocation());
		SoccerBallManager.registerBall(ball);
		player.sendMessage(ChatColor.GREEN + "サッカーボールを生成しました.");
		return true;
	}

	// --- タブ補完のロジック ---
	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		List<String> completions = new ArrayList<>();

		if (args.length == 1) {
			// 最初の引数として "remove" を提案
			completions.add("remove");

			// 入力中の文字に一致するものだけに絞り込む (例: r まで打ったら remove だけ出る)
			return completions.stream()
					.filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
					.collect(Collectors.toList());
		}

		return new ArrayList<>(); // 2つ目以降の引数は何もしない
	}
}