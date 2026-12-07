// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.bindings;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;

/** One class-loader-owned copy of the backend. The JVM serializes initialization on first native use. */
public final class MetalLibrary {
	private MetalLibrary() {}

	/** Resolve a typed handle once, so upstream's invokeExact callers retain their primitive signatures. */
	public static MethodHandle bind(String name, Class<?> result, Class<?>... parameters) {
		try {
			return MethodHandles.publicLookup().findStatic(MetalCalls.class, name, MethodType.methodType(result, parameters));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Invalid libmcmetal binding " + name, e);
		}
	}

	static void load() {
		String resource = "/natives/libmcmetal.dylib";
		try (InputStream in = MetalLibrary.class.getResourceAsStream(resource)) {
			if (in == null) throw new IllegalStateException("Missing " + resource + " in the Metal Shaders JAR");
			Path directory = Files.createTempDirectory("mcmetal");
			Path library = directory.resolve("libmcmetal.dylib");
			directory.toFile().deleteOnExit();
			library.toFile().deleteOnExit();
			Files.copy(in, library);
			System.load(library.toAbsolutePath().toString());
		} catch (IOException e) {
			throw new IllegalStateException("Cannot extract " + resource, e);
		}
	}
}
