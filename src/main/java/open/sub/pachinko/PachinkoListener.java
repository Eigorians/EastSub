package open.sub.pachinko;

import java.util.UUID;

import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class PachinkoListener implements Listener {

	private final PachinkoManager pachinkoManager;

	public PachinkoListener(PachinkoManager pachinkoManager) {
		this.pachinkoManager = pachinkoManager;
	}

	@EventHandler
	public void onPachinkoBreak(EntityDamageByEntityEvent event) {
		Entity clicked = event.getEntity();

		// パチンコパーツでない場合は何もしない
		if (!pachinkoManager.isPachinkoPart(clicked)) {
			return;
		}

		// 1. 殴ったのがプレイヤーでクリエイティブか確認
		if (!(event.getDamager() instanceof Player player) || player.getGameMode() != GameMode.CREATIVE) {
			// クリエイティブ以外は破壊不可
			event.setCancelled(true);
			return;
		}

		// 2. 親IDを取得
		String parentIdStr = pachinkoManager.getParentId(clicked);
		if (parentIdStr == null)
			return;

		UUID parentId = UUID.fromString(parentIdStr);

		// 3. 演出中のスロットアイテムを一括削除（Manager経由）
		pachinkoManager.removeSlotsForMachine(parentId);

		// 4. 周囲の同じ親IDを持つエンティティ（本体、カエル、TextDisplay）を削除
		// 5ブロック以内を探索
		for (Entity nearby : clicked.getNearbyEntities(5, 5, 5)) {
			if (parentIdStr.equals(pachinkoManager.getParentId(nearby))) {
				nearby.remove();
			}
		}

		// 5. 最後に自分自身を削除（clickedが親そのものやパーツの一部であるため）
		clicked.remove();

		player.sendMessage("§c[Pachinko] §f台を一括撤去しました。");
		event.setCancelled(true);
	}
}