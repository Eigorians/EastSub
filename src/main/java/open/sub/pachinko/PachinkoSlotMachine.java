package open.sub.pachinko;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;

import open.sub.main.Main;

public class PachinkoSlotMachine {

	private final PachinkoManager pachinkoManager;
	private final Location centerBase;
	private final UUID machineId;

	// この台に関連する実行中の全タスクを保持
	private final List<BukkitTask> runningTasks = new ArrayList<>();

	public PachinkoSlotMachine(PachinkoManager manager, Location centerBase, UUID machineId) {
		this.pachinkoManager = manager;
		this.centerBase = centerBase;
		this.machineId = machineId;
	}

	public void startSlotSequence(List<Material> items) {
		BukkitTask mainTask = new BukkitRunnable() {
			int index = 0;

			@Override
			public void run() {
				if (index >= items.size()) {
					this.cancel();
					return;
				}
				spawnSlidingItem(items.get(index));
				index++;
			}
		}.runTaskTimer(Main.getInstance(), 0L, 2L);

		runningTasks.add(mainTask);
	}

	private void spawnSlidingItem(Material material) {
		ItemDisplay display = centerBase.getWorld().spawn(centerBase, ItemDisplay.class, entity -> {
			entity.setItemStack(new ItemStack(material));
			Transformation tf = entity.getTransformation();
			tf.getScale().set(0.12f);
			tf.getTranslation().set(0.3f, 0, 0);
			entity.setTransformation(tf);
			entity.setInterpolationDuration(10);
			entity.setInterpolationDelay(0);
			pachinkoManager.registerSlotItem(entity, machineId);
		});

		// 移動タスク
		BukkitTask moveTask = new BukkitRunnable() {
			@Override
			public void run() {
				if (display.isValid()) {
					Transformation tf = display.getTransformation();
					tf.getTranslation().set(-0.3f, 0, 0);
					display.setTransformation(tf);
				}
			}
		}.runTaskLater(Main.getInstance(), 1L);

		// 削除タスク
		BukkitTask removeTask = new BukkitRunnable() {
			@Override
			public void run() {
				if (display.isValid()) {
					display.remove();
					pachinkoManager.cleanUpActiveSlots();
				}
			}
		}.runTaskLater(Main.getInstance(), 11L);

		runningTasks.add(moveTask);
		runningTasks.add(removeTask);
	}

	/**
	 * 台が壊された時に呼び出し、未実行のタスクをすべて止める
	 */
	public void cancelAllTasks() {
		for (BukkitTask task : runningTasks) {
			try {
				task.cancel();
			} catch (Exception ignored) {
			}
		}
		runningTasks.clear();
	}
}