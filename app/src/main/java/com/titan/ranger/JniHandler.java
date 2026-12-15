package com.titan.ranger;

import android.util.Log;
import org.json.JSONObject;

/** Callback sink the Titan Ranger native library looks up during JNI_OnLoad. */
public class JniHandler {
  private static final String TAG = "RangerJniHandler";
  public static volatile String lastPlayUrl;
  public static volatile String lastProgram;

  private String Callback(String event, String payload) {
    Log.i(TAG, "Callback " + event + " " + (payload == null ? "" : payload.substring(0, Math.min(400, payload.length()))));
    if ("OnPrepareEvent".equals(event) && payload != null) {
      try {
        JSONObject status = new JSONObject(new JSONObject(payload).optString("status"));
        String url = status.optString("play_url");
        if (!url.isEmpty()) {
          lastProgram = status.optString("program");
          lastPlayUrl = url;
        }
      } catch (Throwable t) {
        Log.e(TAG, "OnPrepareEvent parse failed", t);
      }
    }
    return "{\"err\":0,\"res\":\"\"}";
  }
}
