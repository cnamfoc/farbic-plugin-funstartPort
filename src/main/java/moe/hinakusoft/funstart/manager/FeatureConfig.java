package moe.hinakusoft.funstart.manager;

import com.google.gson.reflect.TypeToken;
import moe.hinakusoft.funstart.model.FeatureFlag;
import moe.hinakusoft.funstart.util.JsonStore;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class FeatureConfig {
	private static final Type MAP_TYPE = new TypeToken<Map<String, Boolean>>() {
	}.getType();

	private final Path file;
	private final Map<String, Boolean> values = new HashMap<>();

	public FeatureConfig(Path directory) {
		file = directory.resolve("features.json");
		Map<String, Boolean> loaded = JsonStore.read(file, MAP_TYPE);
		if (loaded != null) {
			values.putAll(loaded);
		}
		boolean changed = false;
		for (FeatureFlag flag : FeatureFlag.values()) {
			if (values.putIfAbsent(flag.getKey(), true) == null) {
				changed = true;
			}
		}
		if (changed || loaded == null) {
			save();
		}
	}

	public boolean isEnabled(FeatureFlag flag) {
		return values.getOrDefault(flag.getKey(), true);
	}

	public void setEnabled(FeatureFlag flag, boolean enabled) {
		values.put(flag.getKey(), enabled);
		save();
	}

	public void reload() {
		Map<String, Boolean> loaded = JsonStore.read(file, MAP_TYPE);
		if (loaded == null) {
			return;
		}
		values.clear();
		values.putAll(loaded);
		for (FeatureFlag flag : FeatureFlag.values()) {
			values.putIfAbsent(flag.getKey(), true);
		}
	}

	private void save() {
		JsonStore.write(file, values);
	}
}
