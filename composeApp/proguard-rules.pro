# R8 / ProGuard rules for the Neo Mambí IA Chat release build.
#
# Each section documents *why* the rule exists so future maintainers don't
# remove a load-bearing keep by accident. Tested with R8 in full mode
# (minify + shrink + obfuscate) on AGP 9.x / Kotlin 2.x.

# ─── Stack traces ───────────────────────────────────────────────────
# Keep enough info that Crashlytics can deobfuscate stack traces using the
# mapping file AGP uploads automatically.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exceptions
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# ─── Kotlin Serialization ───────────────────────────────────────────
# Compiler-plugin generates `$serializer` companions accessed via reflection
# from kotlinx.serialization core. R8 strips them without these rules and
# everything that uses Json.encodeToString / decodeFromString throws at
# runtime — covers `ChatMessage`, `NmiacEnvelope`, `MessageStats`, etc.
-keep,includedescriptorclasses class com.neomambi.iachat.**$$serializer { *; }
-keepclassmembers class com.neomambi.iachat.** {
    *** Companion;
}
-keepclasseswithmembers class com.neomambi.iachat.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.neomambi.iachat.** { *; }

# Navigation Compose: `@Serializable data object Route.Chat` etc. live in
# the app package, already covered above. Also keep the navigation library
# helpers it generates from picking up Route classes via reflection.
-keep class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**

# ─── Koin ───────────────────────────────────────────────────────────
# `viewModelOf(::ChatViewModel)` and `singleOf(::Foo)` resolve the
# constructor by function reference. R8 keeps reflection-touched
# constructors fine, but obfuscation can rename a constructor's parameters
# and confuse Koin's parameter resolution when it falls back to type
# matching. Keeping VMs verbatim is the safest, smallest scope.
-keep class com.neomambi.iachat.ui.**.*ViewModel { <init>(...); }
-keep class com.neomambi.iachat.di.** { *; }

# ─── Room ───────────────────────────────────────────────────────────
# Room ships consumer rules — entities, DAOs, and TypeConverters stay.
# Nothing to add here.

# ─── Ktor (OkHttp engine) ───────────────────────────────────────────
# OkHttp pulls in optional providers (Conscrypt, GraalVM, BouncyCastle)
# we don't use. Suppress the resulting -warning spam without keeping them.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ktor-utils logging optional dep
-dontwarn org.slf4j.**

# ─── Firebase ───────────────────────────────────────────────────────
# Firebase ships consumer rules. Nothing to add.

# ─── Native bridges (LiteRT-LM, MediaPipe, TFLite) ──────────────────
# JNI loads these classes by their fully-qualified name. If R8 renames
# them the native side can't find the Java half and the engine crashes
# at `nativeCreateEngine`.
-keep class com.google.ai.edge.litertlm.** { *; }
-keep class com.google.android.gms.tflite.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class org.tensorflow.lite.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
# MediaPipe AAR references optional proto/AutoValue classes that aren't
# shipped in the dependency — they only matter for profiling / graph
# templates we don't use. Suppress the missing-class warnings R8 emits.
-dontwarn com.google.auto.value.extension.memoized.Memoized
-dontwarn com.google.mediapipe.proto.**

# ─── PDFBox-Android ─────────────────────────────────────────────────
# Apache PDFBox port uses reflection for fonts, encodings, and stream
# parsers. The dependency also references desktop-only JVM packages that
# don't exist on Android — those are dead code at runtime but R8 still
# emits -warnings without these suppressions.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn javax.naming.**
-dontwarn javax.imageio.**
-dontwarn java.awt.**
-dontwarn org.apache.commons.logging.**

# ─── Coil 3 / Coroutines / DataStore / kotlinx.datetime ────────────
# All of these ship working consumer rules. Nothing to add — leaving these
# comments so future audits know they were considered.

# ─── App-specific reflective bits ──────────────────────────────────
# Sealed result types whose discriminant is used by switch (when) clauses
# stay safe under R8, but their nested classes can lose names that show up
# in Crashlytics. Keep enums + sealed type discriminators readable.
-keepclassmembers enum com.neomambi.iachat.** { *; }
