package dev.diorama.api;

import dev.diorama.Claims;
import dev.diorama.ExternalClaims;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lets other mods paint their own land claims (guild territories, protections...) on Diorama's
 * maps, like FTB Chunks' claims. Each mod uses its own source id and replaces a dimension's whole
 * set each time. Call on the client thread.
 *
 * <pre>{@code
 * DioramaClaims.set("fireprotections", "minecraft:overworld",
 *     Map.of(ChunkPos.toLong(3, -2), new DioramaClaims.Owner(guildUuid, 0xE5484D, "Pyro")));
 * }</pre>
 */
public final class DioramaClaims {
	private DioramaClaims() {
	}

	/**
	 * Who owns a chunk.
	 *
	 * @param id the same for every chunk of one owner
	 * @param rgb its colour, without alpha
	 */
	public record Owner(UUID id, int rgb, String name) {
	}

	/** Replaces every claim of {@code source} in {@code dimension}; chunks as {@code ChunkPos.toLong}. */
	public static void set(String source, String dimension, Map<Long, Owner> chunks) {
		Map<Long, Claims.Claim> claims = new HashMap<>(chunks.size());
		for (Map.Entry<Long, Owner> entry : chunks.entrySet()) {
			Owner owner = entry.getValue();
			claims.put(entry.getKey(), new Claims.Claim(owner.id(), owner.rgb(), owner.name(), false));
		}
		ExternalClaims.set(source, dimension, claims);
	}

	/** Removes every claim of {@code source}. */
	public static void remove(String source) {
		ExternalClaims.remove(source);
	}
}
