package dev.diorama.waypoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

/**
 * Waypoints other mods put on the map through {@link dev.diorama.api.DioramaWaypoints}, by the
 * mod's own source id. The mod owns them: they aren't saved, and the player can't edit or delete
 * them. Client thread only.
 */
public final class ExternalWaypoints {
	private static final Map<String, List<Waypoint>> BY_SOURCE = new LinkedHashMap<>();

	private ExternalWaypoints() {
	}

	/** Replaces every waypoint of {@code source}. */
	public static void set(String source, List<Waypoint> waypoints) {
		for (Waypoint waypoint : waypoints) {
			waypoint.kind = Waypoint.Kind.EXTERNAL;
			waypoint.folder = source;
		}
		BY_SOURCE.put(source, List.copyOf(waypoints));
	}

	public static void remove(String source) {
		BY_SOURCE.remove(source);
	}

	/** A stable id for a waypoint a mod names by its own id, so hiding it survives updates. */
	public static UUID id(String source, String id) {
		return UUID.nameUUIDFromBytes((source + "/" + id).getBytes(StandardCharsets.UTF_8));
	}

	public static List<Waypoint> in(String dimension) {
		List<Waypoint> out = new ArrayList<>();
		for (List<Waypoint> waypoints : BY_SOURCE.values()) {
			for (Waypoint waypoint : waypoints) {
				if (waypoint.dimension.equals(dimension)) {
					out.add(waypoint);
				}
			}
		}
		return out;
	}
}
