// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.io.*;
import java.lang.reflect.InvocationTargetException;

/** Exercise the packaged redirect without starting a game or a mixin environment. */
public final class ModelReaderChecks extends ModelReaderMixin {
	private static final class TrackingReader extends FilterReader {
		private final boolean failClose;
		int closes;
		TrackingReader(String text, boolean failClose) {
			super(new StringReader(text));
			this.failClose = failClose;
		}
		@Override public void close() throws IOException {
			closes++;
			super.close();
			if (failClose) throw new IOException("close");
		}
	}
	public static void main(String[] args) throws Exception {
		var read = ModelReaderMixin.class.getDeclaredMethod("mcopt$readAndClose", Gson.class, Reader.class, Class.class);
		read.setAccessible(true);
		var gson = new Gson();
		var self = new ModelReaderChecks();
		for (boolean valid : new boolean[]{true, false}) {
			for (boolean failClose : new boolean[]{true, false}) {
				var source = new TrackingReader(valid ? "{\"loader\":\"example:model\"}" : "{", failClose);
				try {
					var json = (JsonObject) read.invoke(self, gson, source, JsonObject.class);
					if (!valid || failClose || !"example:model".equals(json.get("loader").getAsString()))
						throw new AssertionError("Model or error changed");
				} catch (InvocationTargetException error) {
					Throwable cause = error.getCause();
					if (valid ? !failClose || !(cause instanceof IOException)
						: !(cause instanceof JsonSyntaxException) || cause.getSuppressed().length != (failClose ? 1 : 0))
						throw error;
				}
				if (source.closes != 1) throw new AssertionError("Reader closed " + source.closes + " times");
			}
		}
		System.out.println("Passed model parsing, failure and close checks");
	}
}
