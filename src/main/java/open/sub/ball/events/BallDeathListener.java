package open.sub.ball.events;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

import open.sub.ball.SoccerBallEntity;
import open.sub.ball.SoccerBallManager;

public class BallDeathListener implements Listener {
	private final NamespacedKey ballKey;

	public BallDeathListener(org.bukkit.plugin.Plugin plugin) {
		this.ballKey = new NamespacedKey(plugin, "ball_type");
	}

	@EventHandler
	public void onEntityDeath(EntityDeathEvent event) {
		if (!(event.getEntity() instanceof ArmorStand stand))
			return;

		String tag = stand.getPersistentDataContainer().get(ballKey, PersistentDataType.STRING);
		if (SoccerBallEntity.BALL_TAG.equals(tag)) {
			event.getDrops().clear();

			SoccerBallManager.removeBall(stand.getUniqueId());
			stand.getPassengers().forEach(org.bukkit.entity.Entity::remove);
		}
	}

}
