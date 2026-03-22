package open.sub.buckshot;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import open.sub.main.Config;
import open.sub.main.Main;

public class BuckShotManager {

	public static BuckShot game;
	private static final Map<World, Location> centerLocations = new HashMap<>();
	public Scoreboard scoreboard;
	public static double damage = 5.0;
	public static int bulletsize = 7;
	public static BuckShotItems buckShotItems = new BuckShotItems();

	public BuckShotManager(
			Main m) {

		ScoreboardManager manager = Bukkit.getScoreboardManager();
		if (manager != null) {
			scoreboard = manager.getMainScoreboard();
		}
		if (scoreboard != null) {
			Team team = scoreboard.getTeam("buckshot");
			if (team != null) {
				team.unregister();
			}
		}
		BuckshotCommand buckshotCommand = new BuckshotCommand(this);
		m.getCommand("buckshot").setExecutor(buckshotCommand);
		m.getServer().getPluginManager().registerEvents(new BuckShotEvent(), m);
		m.getServer().getPluginManager().registerEvents(new BuckShotItemEvent(), m);
		m.getCommand("buckshot").setTabCompleter(buckshotCommand);
		Location location = Config.file.getLocation("buckshot.center");
		if (location != null && location.getWorld() != null) {
			centerLocations.put(location.getWorld(), location);
		}
	}

	public static Location getcenter() {
		if (game.world != null) {
			return centerLocations.get(game.world);
		}
		return null;
	}

	public static BuckShot getGame() {
		return game;
	}

	public static void setGame(Team team, World world) {
		if (game != null) {
			game.endGame();
		}
		game = new BuckShot(team, world);

	}

	public static void endGame() {
		if (game != null) {
			game.endGame();
		}
		game = null;
	}

	public static void setCenterLocation(World world, Location location) {
		centerLocations.put(world, location);
	}

	public static Location getCenterLocation(World world) {
		return centerLocations.get(world);
	}

	public static void clearCenterLocation(World world) {
		centerLocations.remove(world);
	}
}