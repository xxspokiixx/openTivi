# R8 rules for TiviPlayer / OpenTivi parity build
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# JNI native bindings (libmpv / MpvRx / JniHandler)
-keepclasseswithmembernames class * {
    native <methods>;
}

# Media3 FFmpeg audio extension (called from libffmpegJNI.so)
-keep,includedescriptorclasses class androidx.media3.decoder.ffmpeg.** {
    native <methods>;
}
-keep, includedescriptorclasses class androidx.media3.decoder.ffmpeg.FfmpegAudioDecoder {
  private java.nio.ByteBuffer growOutputBuffer(androidx.media3.decoder.SimpleDecoderOutputBuffer, int);
}

# Activity entry point and Application (launched by manifest / Android OS)
-keep class com.example.MainActivity { *; }
-keep class com.example.OpenTiviApplication { *; }

# Room, Media3, Coil and Compose ship consumer keep rules via their AARs.
-dontwarn org.jetbrains.annotations.**
