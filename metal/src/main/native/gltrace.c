// SPDX-License-Identifier: Apache-2.0
// Opt-in crash diagnosis. LWJGL can abort via JNI FatalError before a Java exception
// or a Minecraft crash report exists. Observe first native resolution only. Never
// redirect functions, manufacture GL capabilities or inspect method arguments.
#include <jni.h>
#include <jvmti.h>
#include <fcntl.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

static jvmtiEnv *trace;

static void releaseString(jvmtiEnv *ti, char *s) {
	if (s) (*ti)->Deallocate(ti, (unsigned char *)s);
}

static char *ownerName(jvmtiEnv *ti, JNIEnv *env, jmethodID method) {
	jclass owner = NULL;
	char *name = NULL;
	if ((*ti)->GetMethodDeclaringClass(ti, method, &owner) == JVMTI_ERROR_NONE) {
		(*ti)->GetClassSignature(ti, owner, &name, NULL);
		(*env)->DeleteLocalRef(env, owner);
	}
	return name;
}

static void JNICALL observeBind(jvmtiEnv *ti, JNIEnv *env, jthread thread, jmethodID method,
		void *address, void **replacement) {
	if (!env || !thread) return;
	char *owner = ownerName(ti, env, method);
	const char prefix[] = "Lorg/lwjgl/opengl/";
	if (!owner || strncmp(owner, prefix, sizeof(prefix) - 1)) {
		releaseString(ti, owner);
		return;
	}
	char *name = NULL;
	(*ti)->GetMethodName(ti, method, &name, NULL, NULL);
	jvmtiFrameInfo stack[40];
	jint n = 0;
	jvmtiError err = (*ti)->GetStackTrace(ti, thread, 0, 40, stack, &n);
	char path[128];
	snprintf(path, sizeof(path), "logs/mcopt-gl-%d.log", getpid());
	// One open/close per newly resolved GL native. The C stream is flushed before
	// entering the LWJGL function even when the process aborts immediately after it.
	int fd = open(path, O_CREAT | O_WRONLY | O_APPEND | O_CLOEXEC | O_NOFOLLOW, 0600);
	FILE *out = fd < 0 ? NULL : fdopen(fd, "a");
	if (!out && fd >= 0) close(fd);
	if (!out) out = stderr;
	flockfile(out);
	fprintf(out, "%lld [mcopt] resolving %s.%s (JVMTI stack status %d)\n",
		(long long)time(NULL), owner, name ? name : "?", (int)err);
	if (!err) for (jint i = 0; i < n; ++i) {
		char *cls = ownerName(ti, env, stack[i].method), *call = NULL;
		(*ti)->GetMethodName(ti, stack[i].method, &call, NULL, NULL);
		fprintf(out, "  %s.%s @ %lld\n", cls ? cls : "?", call ? call : "?", (long long)stack[i].location);
		releaseString(ti, cls);
		releaseString(ti, call);
	}
	fflush(out);
	funlockfile(out);
	if (out != stderr) fclose(out);
	releaseString(ti, name);
	releaseString(ti, owner);
}

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
	JNIEnv *env = NULL;
	if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_8) != JNI_OK) return JNI_ERR;
	jclass flag = (*env)->FindClass(env, "java/lang/Boolean");
	if (!flag) return JNI_ERR;
	jmethodID get = (*env)->GetStaticMethodID(env, flag, "getBoolean", "(Ljava/lang/String;)Z");
	if (!get) return JNI_ERR;
	jstring key = (*env)->NewStringUTF(env, "mcopt.metal.traceGL");
	if (!key) return JNI_ERR;
	jboolean enabled = (*env)->CallStaticBooleanMethod(env, flag, get, key);
	if ((*env)->ExceptionCheck(env)) return JNI_ERR;
	if (!enabled) return JNI_VERSION_1_8;
	jvmtiEnv *ti = NULL;
	if ((*vm)->GetEnv(vm, (void **)&ti, JVMTI_VERSION_1_2) != JNI_OK) {
		fprintf(stderr, "[mcopt] GL resolution trace unavailable (JVMTI)\n");
		return JNI_VERSION_1_8;
	}
	jvmtiCapabilities caps = {0};
	caps.can_generate_native_method_bind_events = 1;
	jvmtiEventCallbacks callbacks = {0};
	callbacks.NativeMethodBind = observeBind;
	jvmtiError err = (*ti)->AddCapabilities(ti, &caps);
	if (!err) err = (*ti)->SetEventCallbacks(ti, &callbacks, sizeof(callbacks));
	if (!err) err = (*ti)->SetEventNotificationMode(ti, JVMTI_ENABLE, JVMTI_EVENT_NATIVE_METHOD_BIND, NULL);
	if (err) {
		fprintf(stderr, "[mcopt] GL resolution trace unavailable (JVMTI error %d)\n", (int)err);
		(*ti)->DisposeEnvironment(ti);
	} else {
		trace = ti;
		fprintf(stderr, "[mcopt] GL resolution trace enabled, logs/mcopt-gl-%d.log\n", getpid());
	}
	return JNI_VERSION_1_8;
}

JNIEXPORT void JNICALL JNI_OnUnload(JavaVM *vm, void *reserved) {
	if (trace) (*trace)->DisposeEnvironment(trace);
	trace = NULL;
}
