package open.sub.banzaiitems.zerofighter;

import open.sub.main.Main;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ZeroManager {
    private static ZeroManager instance;
    private final List<ZeroVehicle> activeFighters = new ArrayList<>();
    private BukkitTask task;

    private ZeroManager() {
    } // シングルトン

    public static ZeroManager getInstance() {
        if (instance == null) instance = new ZeroManager();
        return instance;
    }

    public void addFighter(ZeroVehicle Fighter) {
        activeFighters.add(Fighter);
        // リストに1台目が追加されたらループを開始
        if (task == null) {
            startLoop();
        }
    }

    public ZeroVehicle getFighterByPilot(Player pilot) {
        for (ZeroVehicle Fighter : activeFighters) {
            if (pilot.equals(Fighter.getPilot())) {
                return Fighter;
            }
        }
        return null;
    }

    private void startLoop() {
        task = Main.getInstance().getServer().getScheduler().runTaskTimer(Main.getInstance(), () -> {
            // 誰がいなくなったらタスク自体を破棄
            if (activeFighters.isEmpty()) {
                stopLoop();
                return;
            }

            Iterator<ZeroVehicle> it = activeFighters.iterator();
            while (it.hasNext()) {
                ZeroVehicle Fighter = it.next();

                if (!Fighter.isValid()) {
                    Fighter.triggerFinalExplosion();

                    Fighter.remove();
                    it.remove();
                    continue;
                }

                // 各車両のロジックと描画を実行
                Fighter.update();
            }
        }, 0L, 1L);
    }


    private void stopLoop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
