// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.util.LinkedHashMap;

/**
 * Render-thread cache scoped to one BlazePrograms. Resource reloads assign new
 * shader names even to identical preprocessed GLSL. Only share the immutable
 * SPIR-V input to reflection. Bindings, layouts and Metal handles remain local
 * to each link. Change the key if compilation options become configurable.
 */
final class BlazeStageCache {
	private record Key(SpirvStage.Type type, String glsl) {
		long bytes(SpirvStage stage) {
			return 2L * glsl.length() + stage.spv().remaining();
		}
	}

	private final LinkedHashMap<Key, SpirvStage> stages = new LinkedHashMap<>(128, .75f, true);
	private final int maxEntries, maxBytes;
	private long used;

	BlazeStageCache(int maxEntries, int maxBytes) {
		this.maxEntries = maxEntries;
		this.maxBytes = maxBytes;
	}

	SpirvStage compile(SpirvStage.Type type, String name, String source) {
		var key = new Key(type, source);
		var stage = stages.get(key);
		if (stage != null) return stage;
		// Keep compiler diagnostics specific to the requesting ID. Failures
		// propagate before insertion and never evict a working stage.
		stage = SpirvStage.compile(type, name, source);
		long bytes = key.bytes(stage);
		if (bytes > maxBytes || maxEntries <= 0) return stage;
		var it = stages.entrySet().iterator();
		while (used + bytes > maxBytes || stages.size() >= maxEntries) {
			var oldest = it.next();
			used -= oldest.getKey().bytes(oldest.getValue());
			it.remove();
		}
		stages.put(key, stage);
		used += bytes;
		return stage;
	}

	void clear() {
		stages.clear();
		used = 0;
	}
}
