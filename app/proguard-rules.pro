# R8 rules for TiviPlayer / OpenTivi parity build
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# JNI native bindings (libmpv / MpvRx / JniHandler)
-keepclasseswithmembernames class * {
    native <methods>;
}

# Titan Ranger native library resolves JniHandler by name in JNI_OnLoad; removing it
# aborts the process with "java_class == null in call to GetMethodID".
-keep class com.titan.ranger.JniHandler { *; }
-keep class com.titan.ranger.NativeJni { *; }

# libtorrent4j SWIG JNI resolves classes and SwigDirector_* static callbacks by name from
# native swig_module_init; stripping them fails with NoSuchMethodError on session start.
-keep class org.libtorrent4j.** { *; }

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

# JustPlayer bundled Media3 decoder extensions (AV1, IAMF, MPEG-H), loaded by
# DefaultRenderersFactory via reflection and JNI.
-keep class androidx.media3.decoder.av1.** { *; }
-keep class androidx.media3.decoder.iamf.** { *; }
-keep class androidx.media3.decoder.mpegh.** { *; }

# Room, Media3, Coil and Compose ship consumer keep rules via their AARs.
-dontwarn org.jetbrains.annotations.**
