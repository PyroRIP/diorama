package dev.diorama.share;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** The revealed areas ({@link Areas}) the server this client is on has. Client thread only. */
public final class ClientAreas {
	private static Map<String, List<int[]>> areas = Map.of();

	private ClientAreas() {
	}

	static void receive(DataInputStream in) throws IOException {
		areas = Areas.decode(in);
	}

	static void clear() {
		areas = Map.of();
	}

	/** The revealed areas of a dimension. */
	public static List<int[]> in(String dimension) {
		return areas.getOrDefault(dimension, List.of());
	}

	public static boolean any() {
		return !areas.isEmpty();
	}

	/**
	 * Whether a chunk stays off the map: the dimension has revealed areas, the player stands in one,
	 * and the chunk is outside them all. From outside, the player maps as usual.
	 */
	public static boolean outsideFromInside(String dimension, double x, double z, int chunkX, int chunkZ) {
		List<int[]> shapes = areas.get(dimension);
		if (shapes == null || shapes.isEmpty() || !Areas.contains(shapes, x, z)) {
			return false;
		}
		return !Areas.chunkInside(shapes, chunkX, chunkZ);
	}
}
