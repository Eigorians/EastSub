package open.sub.pachinko;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.kyori.adventure.text.Component;

public class Pachinko_Command implements CommandExecutor {

	private final PachinkoManager pachinkoManager;
	private UUID currentMachineId;

	public Pachinko_Command(PachinkoManager pachinkoManager) {
		this.pachinkoManager = pachinkoManager;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
			@NotNull String[] args) {
		if (!(sender instanceof Player player))
			return true;

		// 1. 基準位置の調整
		Location loc = player.getLocation();
		loc.setYaw(Math.round(loc.getYaw() / 90f) * 90f);
		loc.setPitch(0);
		loc.setX(loc.getBlockX() + 0.5);
		loc.setZ(loc.getBlockZ() + 0.5);

		// 2. 本体と当たり判定の生成
		ArmorStand baseArmor = loc.getWorld().spawn(loc, ArmorStand.class, as -> {
			as.setGravity(false);
			as.setInvulnerable(true);
			as.setInvisible(true);
			currentMachineId = as.getUniqueId();
		});
		pachinkoManager.markAsPachinkoPart(baseArmor, currentMachineId);

		loc.getWorld().spawn(loc, Interaction.class, i -> {
			i.setInteractionWidth(1f);
			i.setInteractionHeight(2.0f);
			pachinkoManager.markAsPachinkoPart(i, currentMachineId);
		});

		// 3. パーツ生成 (TextDisplayとFrogは後でManagerにセットアップするため変数に受ける)
		TextDisplay td = addTextDisplay(loc, new Vector(0, 1.7, 0.26));
		Frog frog = addFrog(loc, Frog.Variant.WARM, new Vector(-0.275, 1, -0.15));

		frog.setPersistent(true);

		// 4. 装飾一括生成
		buildDecorations(loc);

		// 5. マネージャーで最終紐付け
		pachinkoManager.setupPachinko(baseArmor, td, frog);

		return true;
	}

	/**
	 * 相対座標からスポーン位置を計算する共通ロジック
	 */
	private Location calculateSpawnLocation(Location baseLoc, Vector relativePos) {
		Vector forward = baseLoc.getDirection().normalize();
		double radians = Math.toRadians(baseLoc.getYaw());
		Vector right = new Vector(-Math.cos(radians), 0, -Math.sin(radians));

		Vector finalOffset = right.multiply(relativePos.getX())
				.add(new Vector(0, relativePos.getY(), 0))
				.add(forward.multiply(relativePos.getZ()));

		Location spawnLoc = baseLoc.clone().add(finalOffset);
		spawnLoc.setYaw(baseLoc.getYaw());
		spawnLoc.setPitch(0);
		return spawnLoc;
	}

	private void addDecoration(Location baseLoc, Material material, Vector3f scale, Vector relativePos) {
		Location spawnLoc = calculateSpawnLocation(baseLoc, relativePos);
		baseLoc.getWorld().spawn(spawnLoc, BlockDisplay.class, display -> {
			display.setBlock(material.createBlockData());

			// 中心補正
			Vector3f translation = new Vector3f(scale.x / -2f, scale.y / -2f, scale.z / -2f);
			display.setTransformation(new Transformation(translation, new Quaternionf(), scale, new Quaternionf()));
			display.setBrightness(new Display.Brightness(15, 15));
			pachinkoManager.markAsPachinkoPart(display, currentMachineId);
		});
	}

	private TextDisplay addTextDisplay(Location baseLoc, Vector relativePos) {
		Location spawnLoc = calculateSpawnLocation(baseLoc, relativePos);
		return baseLoc.getWorld().spawn(spawnLoc, TextDisplay.class, td -> {
			td.setBillboard(Display.Billboard.FIXED);
			td.setBackgroundColor(org.bukkit.Color.fromARGB(0, 0, 0, 0));
			td.text(Component.text("0"));
			td.getTransformation().getScale().set(0.7f, 0.7f, 0.7f);
			pachinkoManager.markAsPachinkoPart(td, currentMachineId);
		});
	}

	private Frog addFrog(Location baseLoc, Frog.Variant variant, Vector relativePos) {
		Location spawnLoc = calculateSpawnLocation(baseLoc, relativePos);
		return baseLoc.getWorld().spawn(spawnLoc, Frog.class, frog -> {
			frog.setVariant(variant);
			frog.setGravity(false);
			frog.setSilent(true);
			frog.setCollidable(false);
			frog.getAttribute(Attribute.SCALE).setBaseValue(0.2);
			frog.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0);
			pachinkoManager.markAsPachinkoPart(frog, currentMachineId);
		});
	}

	private void buildDecorations(Location loc) {
		addDecoration(loc, Material.NETHERITE_BLOCK, new Vector3f(0.7f, 2f, 0.3f), new Vector(0, 1, -0.35));
		addDecoration(loc, Material.MAGMA_BLOCK, new Vector3f(0.7f, 1f, 0.4f), new Vector(0, 0.5, 0));
		addDecoration(loc, Material.EMERALD_BLOCK, new Vector3f(0.7f, 0.3f, 0.4f), new Vector(0, 1.85, 0));
		addDecoration(loc, Material.GLASS, new Vector3f(0.7f, 0.7f, 0.4f), new Vector(0, 1.35, 0));
		addDecoration(loc, Material.GOLD_BLOCK, new Vector3f(0.15f, 2f, 0.7f), new Vector(0.425, 1, -0.15));
		addDecoration(loc, Material.GOLD_BLOCK, new Vector3f(0.15f, 2f, 0.7f), new Vector(-0.425, 1, -0.15));
		addDecoration(loc, Material.IRON_BLOCK, new Vector3f(1f, 1f, 0.3f), new Vector(0, 0.5, 0.35));
		addDecoration(loc, Material.AMETHYST_BLOCK, new Vector3f(0.1f, 1f, 0.1f), new Vector(0.45, 1.5, 0.25));
		addDecoration(loc, Material.AMETHYST_BLOCK, new Vector3f(0.1f, 1f, 0.1f), new Vector(-0.45, 1.5, 0.25));
		addDecoration(loc, Material.WHITE_STAINED_GLASS, new Vector3f(0.55f, 0.2f, 0.1f), new Vector(0, 1.85, 0.25));
		addDecoration(loc, Material.WHITE_CONCRETE, new Vector3f(0.55f, 0.2f, 0.05f), new Vector(0, 1.85, 0.2));
		addDecoration(loc, Material.SMOKER, new Vector3f(0.1f, 0.1f, 0.1f), new Vector(0.25, 1.05, -0.05));
	}
}