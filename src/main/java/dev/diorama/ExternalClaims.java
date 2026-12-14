package dev.diorama;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Claims other mods hand over through {@link dev.diorama.api.DioramaClaims}, by source and
 * dimension id. They reach {@link Claims} when the player is in that dimension, as differences
 * from what was applied before. Client thread only.
 */
public final class ExternalClaims {
	/** Takes in one chunk's claim, or null to clear it. */
	interface Sink {
		void put(int chunkX, int chunkZ, Claims.Claim claim);
	}

	private static final Map<String, Map<String, Map<Long, Claims.Claim>>> BY_SOURCE = new LinkedHashMap<>();
	private static final Map<String, Map<Long, Claims.Claim>> APPLIED = new HashMap<>();
	private static final Set<String> DIRTY = new HashSet<>();

	private ExternalClaims() {
	}

	public static void set(String source, String dimension, Map<Long, Claims.Claim> chunks) {
		BY_SOURCE.computeIfAbsent(source, s -> new HashMap<>()).put(dimension, Map.copyOf(chunks));
		DIRTY.add(dimension);
	}

	public static void remove(String source) {
		Map<String, Map<Long, Claims.Claim>> dimensions = BY_SOURCE.remove(source);
		if (dimensions != null) {
			DIRTY.addAll(dimensions.keySet());
		}
	}

	public static boolean any() {
		return !BY_SOURCE.isEmpty() || !APPLIED.isEmpty();
	}

	/** Brings {@code dimension}'s claims up to date, if any source changed them. */
	static void apply(String dimension, Sink sink) {
		if (!DIRTY.remove(dimension)) {
			return;
		}
		Map<Long, Claims.Claim> wanted = new HashMap<>();
		for (Map<String, Map<Long, Claims.Claim>> dimensions : BY_SOURCE.values()) {
			wanted.putAll(dimensions.getOrDefault(dimension, Map.of()));
		}
		Map<Long, Claims.Claim> had = APPLIED.getOrDefault(dimension, Map.of());
		for (Long chunk : had.keySet()) {
			if (!wanted.containsKey(chunk)) {
				sink.put((int) (long) chunk, (int) (chunk >> 32), null);
			}
		}
		for (Map.Entry<Long, Claims.Claim> entry : wanted.entrySet()) {
			if (!entry.getValue().equals(had.get(entry.getKey()))) {
				sink.put((int) (long) entry.getKey(), (int) (entry.getKey() >> 32), entry.getValue());
			}
		}
		if (wanted.isEmpty()) {
			APPLIED.remove(dimension);
		} else {
			APPLIED.put(dimension, wanted);
		}
	}

	/** The claims were dropped (leaving a server): apply everything again next time. */
	static void forgetApplied() {
		APPLIED.clear();
		DIRTY.clear();
		for (Map<String, Map<Long, Claims.Claim>> dimensions : BY_SOURCE.values()) {
			DIRTY.addAll(dimensions.keySet());
		}
	}
}
