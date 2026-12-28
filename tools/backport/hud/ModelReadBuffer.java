// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.io.BufferedReader;
import java.io.Reader;

/** Scope only the construction of model readers. Keep Resource.openAsReader
 * and its UTF-8 decoder, including any pack-specific wrappers, in the call chain. */
public final class ModelReadBuffer {
	private static final ThreadLocal<Boolean> opening = new ThreadLocal<>();

	public static BufferedReader open(Object resource, Operation<BufferedReader> original) {
		if (opening.get() != null) return original.call(resource);
		opening.set(Boolean.TRUE);
		try {
			return original.call(resource);
		} finally {
			opening.remove();
		}
	}

	public static BufferedReader wrap(Reader input, Operation<BufferedReader> original) {
		// Gson reads into its own 1024-char buffer. A full read can bypass
		// this smaller buffer. No cap on JSON length or on mark/readAheadLimit.
		return opening.get() != null ? new BufferedReader(input, 512) : original.call(input);
	}

	private ModelReadBuffer() {}
}
