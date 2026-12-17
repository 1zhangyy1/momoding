# Tink references errorprone annotations that aren't shipped at runtime
-dontwarn com.google.errorprone.annotations.**

# [T-android-vad-jni-keep / GH#250] RealTimeCutVAD's C++ layer calls back into
# VADWrapper BY NAME through JNI (GetMethodID "onVoiceStart" / "onVoiceEnd" /
# "onVoiceDidContinue"). Those three are PRIVATE Java methods with no Java-side
# caller, so R8 sees them as dead and renames them — verified in the shipped
# 1.12 release dex, where they had become b()V / c()V / d()V and the `callback`
# field was removed outright. The native lookup then fails with
#
#   java.lang.NoSuchMethodError: no non-static method
#   "Lio/codeconcept/realtimecutvadlibrary/VADWrapper;.onVoiceStart()V"
#
# thrown from processAudio (a native method), which is exactly the reported
# crash: every release user who tapped the mic got "Voice detection failed"
# before any STT provider was even contacted.
#
# proguard-android-optimize.txt keeps `native` method DECLARATIONS and @Keep,
# but nothing protects an ordinary Java method that only native code invokes.
#
# Kept whole rather than member-scoped: the library is five classes, so the
# size cost is negligible, whereas a narrow rule that missed a member the
# native side also touches (the `vadInstance` handle, for one) would degrade
# into a subtler runtime failure.
#
# NOTE FOR VERIFICATION: debug builds don't minify, so this bug is invisible
# there. Any change here must be checked against an assembleRelease APK.
-keep class io.codeconcept.realtimecutvadlibrary.** { *; }

# momoding: Rhino (momoding-android scripts). It reflects over its own classes and reaches for
# java.beans / javax.script, which Android does not have and the scripts never use.
-keep class org.mozilla.javascript.** { *; }
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**

# momoding: the resident phone shell is started by name with app_process (app.momoding.phone.ShellServer)
-keep class app.momoding.phone.ShellServer { public static void main(java.lang.String[]); }

# WebRTC native callbacks look up the SDK classes and methods by name.
-keep class org.webrtc.** { *; }
-keep class org.jni_zero.** { private static <methods>; }

# QuickJS JNI recognizes void Kotlin callback results by the literal name kotlin.Unit.
# Renaming Unit breaks the first timer callback during Skydive session startup.
-keepnames class kotlin.Unit
