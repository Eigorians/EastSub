package open.sub.banzaiitems.tank;

import open.sub.main.Main;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TankManager {
    private static TankManager instance;
    private final List<TankVehicle> activeTanks = new ArrayList<>();
    private BukkitTask task;

    private TankManager() {} // シングルトン

    public static TankManager getInstance() {
        if (instance == null) instance = new TankManager();
        return instance;
    }

    public void addTank(TankVehicle tank) {
        activeTanks.add(tank);
        // リストに1台目が追加されたらループを開始
        if (task == null) {
            startLoop();
        }
    }

    public TankVehicle getTankByPilot(Player pilot) {
        for (TankVehicle tank : activeTanks) {
            // TankVehicle側で操縦者を保持している想定（例: tank.getPilot()）
            if (pilot.equals(tank.getPilot())) {
                return tank;
            }
        }
        return null;
    }

    private void startLoop() {
        task = Main.getInstance().getServer().getScheduler().runTaskTimer(Main.getInstance(), () -> {
            // 誰がいなくなったらタスク自体を破棄
            if (activeTanks.isEmpty()) {
                stopLoop();
                return;
            }

            Iterator<TankVehicle> it = activeTanks.iterator();
            while (it.hasNext()) {
                TankVehicle tank = it.next();

                if (!tank.isValid()) {
                    tank.remove();
                    it.remove();
                    continue;
                }

                // 各車両のロジックと描画を実行
                tank.update();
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