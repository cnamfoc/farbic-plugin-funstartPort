package moe.hinakusoft.funstart.manager;

import com.google.gson.reflect.TypeToken;
import moe.hinakusoft.funstart.util.JsonStore;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShikiMessages {
	private static final Type MAP_TYPE = new TypeToken<Map<String, List<String>>>() {
	}.getType();

	private final Path file;
	private final Map<String, List<String>> messages = new HashMap<>();

	public ShikiMessages(Path directory) {
		file = directory.resolve("shiki-messages.json");
		Map<String, List<String>> loaded = JsonStore.read(file, MAP_TYPE);
		messages.putAll(defaults());
		if (loaded != null) {
			messages.putAll(loaded);
		} else {
			JsonStore.write(file, messages);
		}
	}

	private static Map<String, List<String>> defaults() {
		Map<String, List<String>> map = new HashMap<>();
		map.put("attack", List.of("\u2026\u2026\u554a?", "\u554a?", "\u2026\u2026\u5567\u2026\u2026"));
		map.put("kill", List.of("\u4f60\u53eb\u5524\u4ec0\u4e48?", "\u70e6\u6b7b\u4e86\uff0c\u7ed9\u6211\u95ed\u5634", "\u4f60\u8111\u5b50\u6709\u75c5\u5417", "\u554a? \u4f60\u8111\u5b50\u6709\u75c5\u5417?"));
		map.put("hold", List.of("\u5582?", "\u5582"));
		map.put("damage", List.of("\u8bcb\u6bc1?", "\u95f7\u9a9a\uff0c \u70e6\u4eba", "\u771f\u7684\u597d\u6076\u5fc3", "\u2026\u2026\u55ef\u2026\u2026"));
		map.put("break", List.of("\u2026\u2026\u54c8?", "\u2026\u2026\u2026\u2026"));
		return map;
	}

	public List<String> get(String category) {
		return messages.getOrDefault(category, List.of());
	}
}
