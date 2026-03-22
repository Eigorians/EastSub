package open.sub.suiri;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class AIGolem implements CommandExecutor {

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player))
			return true;
		Player player = (Player) sender;
		Location loc = player.getLocation();

		// 村人を召喚（カスタム名と職業を設定）
		IronGolem ironGolem = (IronGolem) loc.getWorld().spawnEntity(loc, EntityType.IRON_GOLEM);
		ironGolem.customName(
				Component.text("AI_Golem", NamedTextColor.YELLOW));
		ironGolem.setCustomNameVisible(true);

		player.sendMessage(Component.text("AI村人を召喚したで！", NamedTextColor.GREEN));
		return true;
	}
}