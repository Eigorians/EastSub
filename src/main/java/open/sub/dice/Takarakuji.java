package open.sub.dice;

import java.util.Random;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.BroadcastUtil;

public class Takarakuji implements CommandExecutor {
	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です。");
			return true;
		}

		Player player = (Player) sender;
		ItemStack itemInHand = player.getInventory().getItemInMainHand();

		if (itemInHand.getType() != Material.DIAMOND) {
			player.sendMessage(ChatColor.RED + "金がないなら 帰れ");
			return true;
		}

		int diamondCount = itemInHand.getAmount();
		if (diamondCount <= 0) {
			player.sendMessage(ChatColor.RED + "ダイヤモンドを1つ以上持って実行してください。");
			return true;
		}

		Random random = new Random();
		double[] probabilities = {
				1.0 / 20_000_000, // 1等
				2.0 / 20_000_000, // 1等の前後賞
				199.0 / 20_000_000, // 1等の組違い賞
				8.0 / 20_000_000, // 2等
				400.0 / 20_000_000, // 3等
				2_000.0 / 20_000_000, // 4等
				20_000.0 / 20_000_000, // 5等
				200_000.0 / 20_000_000, // 6等
				2_000_000.0 / 20_000_000 // 7等
		};
		int[] rewards = { 2000000, 500000, 300, 30000, 3000, 170, 30, 10, 1 };
		String[] prizeNames = { "1等", "1等前後賞", "1等組違い賞", "2等", "3等", "4等", "5等", "6等", "7等" };

		int totalReward = 0;
		int totalMisses = 0;
		int total7thPrize = 0; // 7等の当選回数をカウント
		StringBuilder resultMessage = new StringBuilder(ChatColor.GREEN + "抽選結果:\n");

		for (int i = 0; i < diamondCount; i++) {
			double roll = random.nextDouble();
			double cumulativeProbability = 0.0;
			boolean won = false;

			for (int j = 0; j < probabilities.length; j++) {
				cumulativeProbability += probabilities[j];
				if (roll < cumulativeProbability) {
					totalReward += rewards[j];
					if (j != 8) {
						resultMessage.append(ChatColor.YELLOW).append(prizeNames[j]).append(" - ")
								.append(rewards[j]).append("ダイヤ\n");
					}

					// 7等の場合、カウントを増やす
					if (j == 8) {
						total7thPrize++;
					}

					// 5等以上なら全体通知
					if (j <= 6) {
						String broadcastMessage = ChatColor.GOLD + "[宝くじ] " + ChatColor.AQUA + player.getName() +
								" が " + ChatColor.GREEN + prizeNames[j] + ChatColor.AQUA +
								" を当てました！ (" + rewards[j] + " ダイヤ)";
						BroadcastUtil.broadcastMessage(broadcastMessage);
					}

					won = true;
					break;
				}
			}

			if (!won) {
				totalMisses++;
			}
		}
		itemInHand.setAmount(0);
		// 抽選結果をプレイヤーに送信
		player.sendMessage(resultMessage.toString());

		// 外れ回数を最後に表示

		if (total7thPrize > 0) {
			player.sendMessage(ChatColor.YELLOW + "7等 - " + total7thPrize + "ダイヤ x" + total7thPrize + "回");
		}

		if (totalMisses > 0) {
			player.sendMessage(ChatColor.GRAY + "外れ！ x" + totalMisses);
		}

		// 7等が複数回当たった場合、まとめて表示

		// 報酬メッセージと処理
		if (totalReward > 0) {
			player.sendMessage(ChatColor.AQUA + "合計報酬: " + totalReward + " ダイヤ");
			// ダイヤを返却
			ItemStack rewardDiamonds = new ItemStack(Material.DIAMOND, totalReward);
			if (player.getInventory().addItem(rewardDiamonds).size() > 0) {
				// インベントリが一杯の場合は地面にドロップ
				player.getWorld().dropItemNaturally(player.getLocation(), rewardDiamonds);
			}
		} else {
			player.sendMessage(ChatColor.RED + "全て外れ！w");
		}

		return true;
	}
}
