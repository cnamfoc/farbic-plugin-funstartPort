package moe.hinakusoft.funstart.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import moe.hinakusoft.funstart.FunstartMod;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JsonStore {
	public static final Gson GSON = new GsonBuilder()
		.setPrettyPrinting()
		.disableHtmlEscaping()
		.create();

	private JsonStore() {
	}

	public static <T> T read(Path file, Class<T> type) {
		return read(file, (Type) type);
	}

	public static <T> T read(Path file, Type type) {
		if (!Files.isRegularFile(file)) {
			return null;
		}
		try {
			String json = Files.readString(file, StandardCharsets.UTF_8);
			return GSON.fromJson(json, type);
		} catch (Exception e) {
			FunstartMod.LOGGER.warn("Failed to read {}", file, e);
			return null;
		}
	}

	public static boolean write(Path file, Object value) {
		try {
			Path parent = file.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(file, GSON.toJson(value), StandardCharsets.UTF_8);
			return true;
		} catch (IOException e) {
			FunstartMod.LOGGER.warn("Failed to write {}", file, e);
			return false;
		}
	}
}
