// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.io.*;
import java.lang.reflect.InvocationTargetException;

/** Exercise the packaged readers without starting a game or a mixin environment. */
public final class ModelReaderChecks extends ModelReaderMixin {
	private interface Parse {
		Object invoke(Reader source) throws ReflectiveOperationException;
	}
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
		check(source -> read.invoke(self, gson, source, JsonObject.class));
		var obj = ObjReaderMixin.class.getDeclaredMethod("mcopt$readMarker", Reader.class);
		obj.setAccessible(true);
		var resolver = new ObjReaderMixin() {};
		check(source -> obj.invoke(resolver, source));
		var slot = SlotReaderMixin.class.getDeclaredMethod("mcopt$readSlot", Gson.class, Reader.class,
			Class.class, Operation.class);
		slot.setAccessible(true);
		var slots = new SlotReaderMixin() {};
		check(source -> {
			Operation<Object> original = params -> {
				if (params.length != 3 || params[0] != gson || params[1] != source || params[2] != JsonObject.class)
					throw new AssertionError("Slot parser arguments changed");
				return gson.fromJson(source, JsonObject.class);
			};
			return slot.invoke(slots, gson, source, JsonObject.class, original);
		});
		System.out.println("Passed model, OBJ and slot parsing, failure and close checks");
	}
	private static void check(Parse parse) throws Exception {
		for (boolean valid : new boolean[]{true, false}) {
			for (boolean failClose : new boolean[]{true, false}) {
				var source = new TrackingReader(valid ? "{\"loader\":\"example:model\"}" : "{", failClose);
				try {
					var json = (JsonObject) parse.invoke(source);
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
	}
}
