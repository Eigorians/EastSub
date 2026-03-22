package open.sub.pachinko;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;

public class PachinkoManager {

	private final NamespacedKey IS_PART_KEY;
	private final NamespacedKey PARENT_ID_KEY;
	private final NamespacedKey SPIN_COUNT_KEY;
	private final NamespacedKey DISPLAY_ENTITY_ID_KEY;
	private final NamespacedKey FROG_ENTITY_ID_KEY;

	// 現在稼働中のスロットアイテムを管理するリスト
	private final List<ItemDisplay> activeSlotItems = new ArrayList<>();

	public PachinkoManager(JavaPlugin plugin) {
		this.IS_PART_KEY = new NamespacedKey(plugin, "is_pachinko_part");
		this.PARENT_ID_KEY = new NamespacedKey(plugin, "pachinko_parent_id");
		this.SPIN_COUNT_KEY = new NamespacedKey(plugin, "pachinko_spin_count");
		this.DISPLAY_ENTITY_ID_KEY = new NamespacedKey(plugin, "pachinko_display_id");
		this.FROG_ENTITY_ID_KEY = new NamespacedKey(plugin, "pachinko_frog_id");
	}

	// --- スロット管理機能 ---

	public void registerSlotItem(ItemDisplay display, UUID parentId) {
		markAsPachinkoPart(display, parentId);
		activeSlotItems.add(display);
	}

	public void cleanUpActiveSlots() {
		activeSlotItems.removeIf(display -> !display.isValid());
	}

	public void removeSlotsForMachine(UUID parentId) {
		Iterator<ItemDisplay> it = activeSlotItems.iterator();
		while (it.hasNext()) {
			ItemDisplay display = it.next();
			String idStr = display.getPersistentDataContainer().get(PARENT_ID_KEY, PersistentDataType.STRING);
			if (idStr != null && idStr.equals(parentId.toString())) {
				display.remove();
				it.remove();
			}
		}
	}

	public void removeAllSlots() {
		for (ItemDisplay display : activeSlotItems) {
			if (display.isValid())
				display.remove();
		}
		activeSlotItems.clear();
	}

	// --- セットアップ・ユーティリティ ---

	public void setupPachinko(Entity base, TextDisplay display, org.bukkit.entity.Frog frog) {
		setupPachinko(base, display);
		markAsPachinkoPart(frog, base.getUniqueId());
		base.getPersistentDataContainer().set(FROG_ENTITY_ID_KEY, PersistentDataType.STRING,
				frog.getUniqueId().toString());
	}

	public void setupPachinko(Entity base, TextDisplay display) {
		markAsPachinkoPart(base, base.getUniqueId());
		markAsPachinkoPart(display, base.getUniqueId());
		base.getPersistentDataContainer().set(DISPLAY_ENTITY_ID_KEY, PersistentDataType.STRING,
				display.getUniqueId().toString());
		updateDisplayText(base);
	}

	public org.bukkit.entity.Frog getFrog(Entity entity) {
		Entity parent = getParentEntity(entity);
		if (parent == null)
			return null;
		String frogUuidStr = parent.getPersistentDataContainer().get(FROG_ENTITY_ID_KEY, PersistentDataType.STRING);
		if (frogUuidStr == null)
			return null;
		Entity frog = Bukkit.getEntity(UUID.fromString(frogUuidStr));
		return (frog instanceof org.bukkit.entity.Frog f) ? f : null;
	}

	public void markAsPachinkoPart(Entity entity, UUID parentId) {
		entity.getPersistentDataContainer().set(IS_PART_KEY, PersistentDataType.BYTE, (byte) 1);
		entity.getPersistentDataContainer().set(PARENT_ID_KEY, PersistentDataType.STRING, parentId.toString());
		entity.setInvulnerable(true);
		entity.setPersistent(true);
	}

	public void incrementSpinCount(Entity entity) {
		Entity parent = getParentEntity(entity);
		if (parent == null)
			return;
		int current = getSpinCount(parent);
		parent.getPersistentDataContainer().set(SPIN_COUNT_KEY, PersistentDataType.INTEGER, current + 1);
		updateDisplayText(parent);
	}

	public int getSpinCount(Entity entity) {
		Entity parent = getParentEntity(entity);
		if (parent == null)
			return 0;
		Integer count = parent.getPersistentDataContainer().get(SPIN_COUNT_KEY, PersistentDataType.INTEGER);
		return (count != null) ? count : 0;
	}

	public void updateDisplayText(Entity parent) {
		String displayUuidStr = parent.getPersistentDataContainer().get(DISPLAY_ENTITY_ID_KEY,
				PersistentDataType.STRING);
		if (displayUuidStr == null)
			return;
		Entity displayEntity = Bukkit.getEntity(UUID.fromString(displayUuidStr));
		if (displayEntity instanceof TextDisplay textDisplay) {
			int count = getSpinCount(parent);
			textDisplay.text(Component.text("§e" + count));
		}
	}

	public boolean isPachinkoPart(Entity entity) {
		return entity != null && entity.getPersistentDataContainer().has(IS_PART_KEY, PersistentDataType.BYTE);
	}

	public Entity getParentEntity(Entity entity) {
		if (!isPachinkoPart(entity))
			return null;
		String parentIdStr = entity.getPersistentDataContainer().get(PARENT_ID_KEY, PersistentDataType.STRING);
		if (parentIdStr == null)
			return entity;
		return Bukkit.getEntity(UUID.fromString(parentIdStr));
	}

	public String getParentId(Entity entity) {
		if (entity == null)
			return null;
		String parentIdStr = entity.getPersistentDataContainer().get(PARENT_ID_KEY, PersistentDataType.STRING);
		if (parentIdStr != null)
			return parentIdStr;
		if (isPachinkoPart(entity))
			return entity.getUniqueId().toString();
		return null;
	}

	public Location getBaseLocation(Entity entity) {
		Entity parent = getParentEntity(entity);
		return (parent != null) ? parent.getLocation() : null;
	}
}