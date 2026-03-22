package open.sub.ball;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.entity.ArmorStand;

public class SoccerBallManager {
	private static final Map<UUID, SoccerBallEntity> ballMap = new HashMap<>();

	public static void registerBall(SoccerBallEntity ball) {
		ballMap.put(ball.getBase().getUniqueId(), ball);
	}

	public static SoccerBallEntity getOrCreateBall(ArmorStand stand) {
		if (ballMap.containsKey(stand.getUniqueId())) {
			return ballMap.get(stand.getUniqueId());
		}
		SoccerBallEntity newBall = new SoccerBallEntity(stand);
		registerBall(newBall);
		return newBall;
	}

	// 現在管理中のすべてのボールを取得
	public static Collection<SoccerBallEntity> getAllBalls() {
		return ballMap.values();
	}

	public static void removeBall(UUID uuid) {
		ballMap.remove(uuid);
	}

	public static void clearCache() {
		ballMap.clear(); // コメントアウトを外して有効化
	}
}