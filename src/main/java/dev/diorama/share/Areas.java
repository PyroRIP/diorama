package dev.diorama.share;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Revealed areas: shapes an operator drew on the map, by dimension, that every player sees mapped
 * from the start. In a dimension with any, the map shows only them while the player stands inside
 * one: walking to the edge doesn't map what's past it. Each shape is its corners in blocks,
 * {@code x0, z0, x1, z1, ...}. Shared by the server, which keeps them, and the client.
 */
public final class Areas {
	private Areas() {
	}

	/** Whether a point is inside a shape (even-odd rule). */
	public static boolean contains(int[] shape, double x, double z) {
		boolean inside = false;
		int n = shape.length / 2;
		for (int i = 0, j = n - 1; i < n; j = i++) {
			double xi = shape[2 * i], zi = shape[2 * i + 1];
			double xj = shape[2 * j], zj = shape[2 * j + 1];
			if ((zi > z) != (zj > z) && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
				inside = !inside;
			}
		}
		return inside;
	}

	public static boolean contains(List<int[]> shapes, double x, double z) {
		for (int[] shape : shapes) {
			if (contains(shape, x, z)) {
				return true;
			}
		}
		return false;
	}

	/** Whether any of a chunk is in the shapes: its middle, a corner, or a shape's corner inside it. */
	public static boolean chunkInside(List<int[]> shapes, int chunkX, int chunkZ) {
		int x0 = chunkX << 4;
		int z0 = chunkZ << 4;
		double[][] probes = {{x0 + 8, z0 + 8}, {x0, z0}, {x0 + 16, z0}, {x0, z0 + 16}, {x0 + 16, z0 + 16}};
		for (int[] shape : shapes) {
			for (double[] probe : probes) {
				if (contains(shape, probe[0], probe[1])) {
					return true;
				}
			}
			for (int i = 0; i + 1 < shape.length; i += 2) {
				if (shape[i] >> 4 == chunkX && shape[i + 1] >> 4 == chunkZ) {
					return true;
				}
			}
		}
		return false;
	}

	/** The message the server sends with every area: {@link ShareProtocol#AREAS}, then each dimension's shapes. */
	static byte[] encode(Map<String, List<int[]>> areas) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			out.writeByte(ShareProtocol.AREAS);
			out.writeShort(areas.size());
			for (Map.Entry<String, List<int[]>> entry : areas.entrySet()) {
				out.writeUTF(entry.getKey());
				out.writeShort(entry.getValue().size());
				for (int[] shape : entry.getValue()) {
					out.writeShort(shape.length);
					for (int value : shape) {
						out.writeInt(value);
					}
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.toByteArray();
	}

	/** Reads what {@link #encode} wrote, after its first byte. */
	static Map<String, List<int[]>> decode(DataInputStream in) throws IOException {
		Map<String, List<int[]>> areas = new LinkedHashMap<>();
		int dimensions = in.readUnsignedShort();
		for (int d = 0; d < dimensions; d++) {
			String dimension = in.readUTF();
			int count = in.readUnsignedShort();
			List<int[]> shapes = new ArrayList<>(count);
			for (int s = 0; s < count; s++) {
				int[] shape = new int[in.readUnsignedShort()];
				for (int i = 0; i < shape.length; i++) {
					shape[i] = in.readInt();
				}
				shapes.add(shape);
			}
			areas.put(dimension, shapes);
		}
		return areas;
	}
}
