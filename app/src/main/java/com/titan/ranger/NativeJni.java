package com.titan.ranger;

/**
 * Minimal host for the Titan Ranger native entry point used by VOD xugar.
 * The native library registers Call through JNI_OnLoad against this exact class.
 */
public final class NativeJni {
  static {
    System.loadLibrary("ranger-jni");
    System.loadLibrary("c++_shared");
  }

  private NativeJni() {}

  private native String Call(String command, String payload);

  private static final NativeJni INSTANCE = new NativeJni();

  public static String call(String command, String payload) {
    return INSTANCE.Call(command, payload);
  }
}
