package open.sub.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import open.sub.main.Config;
import open.sub.main.Main;

public class OnjChatCommand implements CommandExecutor, TabCompleter {

	private List<UUID> uuids = new ArrayList<>();
	private FileConfiguration config;

	public OnjChatCommand() {
		config = Config.file;

		if (config.isConfigurationSection("players")) {
			for (String key : config.getConfigurationSection("players").getKeys(false)) {
				try {
					uuids.add(UUID.fromString(key));
				} catch (IllegalArgumentException e) {
				}
			}
		}
		Main.getInstance().getServer().getPluginManager().registerEvents(new ChatEvent(this), Main.getInstance());
	}

	public boolean isLunaChatEnabled() {
		Plugin lunaChat = Bukkit.getPluginManager().getPlugin("LunaChat");
		return lunaChat != null && lunaChat.isEnabled();
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("このコマンドはプレイヤーのみ使用可能です。");
			return true;
		}

		if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
			list(sender);
			return true;
		}

		if (!isLunaChatEnabled()) {
			sender.sendMessage("LunaChatが有効ではないため必要ありません");
			return true;
		}

		Player player = (Player) sender;
		UUID uuid = player.getUniqueId();
		String path = "players." + uuid.toString();

		if (config.contains(path)) {
			uuids.remove(uuid);
			config.set(path, null);
			player.sendMessage("おんJ民 除名");
		} else {
			uuids.add(uuid);
			config.set(path, true);
			player.sendMessage("おんJ民 登録");
			for (Player pl : Bukkit.getOnlinePlayers()) {
				pl.sendMessage(player.getName() + "がおんJ民登録");
			}
		}

		Config.saveConfig();
		return true;
	}

	public boolean contains(UUID uuid) {
		return uuids.contains(uuid);
	}

	private void list(CommandSender sender) {
		List<String> names = new ArrayList<>();
		for (UUID uuid : uuids) {
			String name = null;
			Player online = Bukkit.getPlayer(uuid);
			if (online != null && online.isOnline()) {
				name = online.getName();
			} else {
				name = Bukkit.getOfflinePlayer(uuid).getName();
			}
			if (name != null) {
				names.add(name);
			}
		}
		if (names.isEmpty()) {
			sender.sendMessage("おんJ民は現在登録されていません。");
		} else {
			sender.sendMessage(String.join(",", names));
		}
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		if (args.length == 1) {
			List<String> completions = new ArrayList<>();
			if ("list".startsWith(args[0].toLowerCase())) {
				completions.add("list");
			}
			return completions;
		}
		return new ArrayList<>();
	}
}
