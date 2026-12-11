package dev.diorama.api;

import dev.diorama.waypoint.ExternalWaypoints;
import dev.diorama.waypoint.Waypoint;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Lets other mods show their own waypoints (guild homes, quest spots...) on Diorama's minimap, map
 * and in the world. Each mod uses its own source id and replaces its whole list each time; the
 * player can't edit or delete them. Call on the client thread.
 *
 * <pre>{@code
 * DioramaWaypoints.set("pyroguilds", List.of(
 *     new DioramaWaypoints.Marker("home", "Guild home", 120, 64, -40, "minecraft:overworld", 0xFFE5484D, null)));
 * }</pre>
 */
public final class DioramaWaypoints {
	private DioramaWaypoints() {
	}

	/**
	 * A waypoint.
	 *
	 * @param id the mod's own id for it, unique within its source
	 * @param dimension dimension id, e.g. {@code minecraft:overworld}
	 * @param argb its colour, with alpha
	 * @param icon a Diorama waypoint icon id to show instead of the initials, or null
	 */
	public record Marker(String id, String name, int x, int y, int z, String dimension, int argb, @Nullable String icon) {
	}

	/** Replaces every waypoint of {@code source} with {@code markers}. */
	public static void set(String source, List<Marker> markers) {
		List<Waypoint> waypoints = new ArrayList<>(markers.size());
		for (Marker marker : markers) {
			Waypoint waypoint = new Waypoint(marker.name(), marker.x(), marker.y(), marker.z(), marker.dimension(), marker.argb());
			waypoint.id = ExternalWaypoints.id(source, marker.id());
			if (marker.icon() != null) {
				waypoint.icon = marker.icon();
			}
			waypoints.add(waypoint);
		}
		ExternalWaypoints.set(source, waypoints);
	}

	/** Removes every waypoint of {@code source}. */
	public static void remove(String source) {
		ExternalWaypoints.remove(source);
	}
}
