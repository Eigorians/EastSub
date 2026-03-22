package open.sub.main;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import open.sub.dice.DiceUtils;

public class Config {

	public static Config config;

	static Main m;

	public static FileConfiguration file;

	public Config(Main m) {
		config = this;
		Config.m = m;
		m.saveDefaultConfig();
		file = m.getConfig();
		getdice();
	}

	public static void getdice() {
		try {
			ItemStack head = (ItemStack) Config.load("head");
			DiceUtils.dice = head;
		} catch (Exception e) {
			DiceUtils.dice = new ItemStack(Material.PLAYER_HEAD);
		}
	}

	public static void setconfig(String path, Object value) {
		file.set(path, value);
		saveConfig();
		return;
	}

	public static Object load(String path) {
		return file.get(path);
	}

	public static void saveObject(Object obj, String filePath) {
		try {
			try (ObjectOutputStream oos = new ObjectOutputStream(
					new FileOutputStream(Main.getInstance().getDataFolder() + "/" + filePath))) {
				oos.writeObject(obj);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static Object loadObject(String filePath) {
		try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
			Object loadedObject = ois.readObject();
			System.out.println("Object loaded successfully!");
			return loadedObject;
		} catch (IOException | ClassNotFoundException e) {
			e.printStackTrace();
			return null;
		}
	}

	public static void saveConfig() {
		m.saveConfig();
	}

	public static String getString(String path, String def) {
		String result = file.getString(path);
		return result != null ? result : def;
	}

	public static int getInt(String path, int def) {
		return file.contains(path) ? file.getInt(path) : def;
	}

	public static boolean getBoolean(String path, boolean def) {
		return file.contains(path) ? file.getBoolean(path) : def;
	}

	public static double getDouble(String path, double def) {
		return file.contains(path) ? file.getDouble(path) : def;
	}

	public static long getLong(String path, long def) {
		return file.contains(path) ? file.getLong(path) : def;
	}

	public static ItemStack getItemStack(String path, ItemStack def) {
		ItemStack result = file.getItemStack(path);
		return result != null ? result : def;
	}

	public static List<String> getStringList(String path) {
		if (file.contains(path)) {
			return file.getStringList(path);
		}
		return new ArrayList<>();
	}

	@SuppressWarnings("unchecked")
	public static <T> T getObject(String path, Class<T> clazz, T def) {
		Object obj = file.get(path);
		if (clazz.isInstance(obj)) {
			return (T) obj;
		}
		return def;
	}

}
