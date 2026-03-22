package open.sub.chat;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ClickEvent.Action;
import net.md_5.bungee.api.chat.TextComponent;
import open.sub.main.Config;
import open.sub.main.Main;

public class ChatEvent implements Listener {
	OnjChatCommand onjChatCommand;

	public ChatEvent(OnjChatCommand onjChatCommand) {
		this.onjChatCommand = onjChatCommand;
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onChat(AsyncChatEvent event) {
		Player player = event.getPlayer();
		// メッセージをプレーンテキストに変換
		String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());

		// リンク検出
		if (plainMessage.startsWith("http://") || plainMessage.startsWith("https://")
				|| plainMessage.startsWith("www.")) {
			sendClickableMessage(player.getName(), plainMessage);
			return;
		}

		// メッセージをComponent形式で構築
		Component message = Component.text()
				.append(Component.text("<" + player.getName() + "> "))
				.append(event.message())
				.build();

		// 同期処理のためにメインスレッドで実行
		Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
			if (onjChatCommand.contains(player.getUniqueId())) {
				for (Player pl : Bukkit.getOnlinePlayers()) {
					pl.sendMessage(message);
				}
			} else {
				for (Player pl : Bukkit.getOnlinePlayers()) {
					if (onjChatCommand.contains(pl.getUniqueId())) {
						pl.sendMessage(message);
					}
				}
			}
		})
		;
	}

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		UUID uuid = player.getUniqueId();
		String path = "playerslogin." + uuid;

		FileConfiguration config = Config.file;

		// 初ログイン判定
		if (!config.contains(path)) {
			player.sendMessage(ChatColor.GREEN + "【初ログイン時ログ】おんJ民なら/onjchatを入力🧐登録しないとチャットが使えないよ😨");
			config.set(path + ".name", player.getName());
			config.set(path + ".firstJoin", System.currentTimeMillis());
		}

		config.set(path + ".lastJoin", System.currentTimeMillis());

		Config.saveConfig();
	}

	@EventHandler
	public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
		String message = event.getMessage();
		Player sender = event.getPlayer();

		// コマンド部分と引数に分解
		String[] args = message.split(" ", 3);
		if (args.length < 3)
			return; // /tell [player] [message] なので最低3つ必要

		String command = args[0].toLowerCase();
		String targetName = args[1];
		String msg = args[2];

		// /tell, /msg, /w の場合
		if (command.equals("/tell") || command.equals("/msg") || command.equals("/w")) {
			Player target = Bukkit.getPlayerExact(targetName);
			if (target == null)
				return;

			// URL判定
			if (msg.startsWith("http://") || msg.startsWith("https://") || msg.startsWith("www.")) {

				sendClickableMessage(sender.getName(), msg, sender);
				sendClickableMessage(sender.getName(), msg, target);
			}
		}
	}

	private void sendClickableMessage(String name, String url, Player... players) {
		TextComponent message = new TextComponent();

		TextComponent nameComponent = new TextComponent("[" + name + "] ");
		nameComponent.setColor(ChatColor.WHITE);

		TextComponent urlComponent = new TextComponent(url);
		urlComponent.setColor(ChatColor.YELLOW);
		urlComponent.setUnderlined(true);
		urlComponent.setClickEvent(new ClickEvent(Action.OPEN_URL, url));

		message.addExtra(nameComponent);
		message.addExtra(urlComponent);

		if (players == null || players.length == 0) {
			// 引数なしの場合は全プレイヤーに送信
			for (Player player : Bukkit.getOnlinePlayers()) {
				player.spigot().sendMessage(message);
			}
		} else {
			// 指定されたプレイヤーに送信
			for (Player player : players) {
				if (player != null && player.isOnline()) {
					player.spigot().sendMessage(message);
				}
			}
		}
	}

}
