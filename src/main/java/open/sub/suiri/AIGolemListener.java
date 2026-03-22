package open.sub.suiri;

import java.io.IOException;

import org.bukkit.Bukkit;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import open.sub.main.Main;

public class AIGolemListener implements Listener {
	private final Main plugin;
	private final BuildGrokChat grokChat;

	public AIGolemListener(Main plugin, BuildGrokChat grokChat) {
		this.plugin = plugin;
		this.grokChat = grokChat;
		plugin.getServer().getPluginManager().registerEvents(this, plugin);
	}

	@EventHandler
	public void onVillagerDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof IronGolem irongolem) || irongolem.customName() == null) {
			return;
		}
		String name = PlainTextComponentSerializer.plainText().serialize(irongolem.customName());
		if (!name.contains("AI_Golem")) {
			return;
		}
		event.setDamage(0);
	}

	@EventHandler
	public void onVillagerDamage(EntityDamageByEntityEvent event) {

		if (!(event.getEntity() instanceof IronGolem irongolem) || irongolem.customName() == null) {
			return;
		}
		String name = PlainTextComponentSerializer.plainText().serialize(irongolem.customName());
		if (!name.contains("AI_Golem")) {
			return;
		}

		String damagerName = "不明";
		String damageMethod = event.getCause().name();

		if (event.getDamager() instanceof Player player) {
			damagerName = player.getName();
		} else if (event.getDamager() instanceof org.bukkit.entity.Projectile projectile
				&& projectile.getShooter() instanceof Player player) {
			damagerName = player.getName();
			damageMethod = "PROJECTILE_" + projectile.getType().name();
		}
		if (damagerName.equals("不明")) {
			return;
		}

		String message = String.format("%s が %s により %s ダメージを受けた！", irongolem.customName().toString(), damagerName,
				damageMethod);

		plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
			try {
				String response = grokChat.sendGrokRequest("System", message);
				response = response.replace("、", "");
				grokChat.logConversation("System", message, response);
				Bukkit.broadcast(Component.text()
						.append(Component.text("AI >> ", NamedTextColor.AQUA))
						.append(Component.text(response, NamedTextColor.WHITE))
						.build());
			} catch (IOException e) {
				plugin.getLogger().warning("Grok APIエラー: " + e.getMessage());
			}
		});
	}
}