package dev.diorama.share;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.diorama.Diorama;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The server's revealed areas ({@link Areas}), kept in {@code config/diorama-areas.json}. Changed
 * by operators with {@code /diorama-area}; any thread may read them.
 */
final class RevealedAreas {
	static final String FILE = "diorama-areas.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;
	private volatile Map<String, List<int[]>> areas;

	private RevealedAreas(Path file, Map<String, List<int[]>> areas) {
		this.file = file;
		this.areas = areas;
	}

	static RevealedAreas load(Path configFolder) {
		Path file = configFolder.resolve(FILE);
		Map<String, List<int[]>> areas = new LinkedHashMap<>();
		if (Files.exists(file)) {
			try {
				Map<String, List<int[]>> read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),
					new TypeToken<LinkedHashMap<String, List<int[]>>>() {
					}.getType());
				if (read != null) {
					read.forEach((dimension, shapes) -> areas.put(dimension, new ArrayList<>(shapes)));
				}
			} catch (IOException | JsonParseException e) {
				Diorama.LOGGER.warn("Couldn't read the revealed areas in {}; starting with none", file, e);
			}
		}
		return new RevealedAreas(file, areas);
	}

	Map<String, List<int[]>> all() {
		return this.areas;
	}

	List<int[]> in(String dimension) {
		return this.areas.getOrDefault(dimension, List.of());
	}

	boolean any(String dimension) {
		return !this.in(dimension).isEmpty();
	}

	synchronized void add(String dimension, int[] shape) {
		Map<String, List<int[]>> next = this.copy();
		next.computeIfAbsent(dimension, d -> new ArrayList<>()).add(shape);
		this.replace(next);
	}

	/** Removes the {@code index}th area of a dimension, counting from 0; false if there's none. */
	synchronized boolean remove(String dimension, int index) {
		Map<String, List<int[]>> next = this.copy();
		List<int[]> shapes = next.get(dimension);
		if (shapes == null || index < 0 || index >= shapes.size()) {
			return false;
		}
		shapes.remove(index);
		if (shapes.isEmpty()) {
			next.remove(dimension);
		}
		this.replace(next);
		return true;
	}

	synchronized void clear(String dimension) {
		Map<String, List<int[]>> next = this.copy();
		next.remove(dimension);
		this.replace(next);
	}

	private Map<String, List<int[]>> copy() {
		Map<String, List<int[]>> copy = new LinkedHashMap<>();
		this.areas.forEach((dimension, shapes) -> copy.put(dimension, new ArrayList<>(shapes)));
		return copy;
	}

	private void replace(Map<String, List<int[]>> next) {
		this.areas = next;
		try {
			Files.createDirectories(this.file.getParent());
			Files.writeString(this.file, GSON.toJson(next), StandardCharsets.UTF_8);
		} catch (IOException e) {
			Diorama.LOGGER.warn("Couldn't save the revealed areas to {}", this.file, e);
		}
	}
}
