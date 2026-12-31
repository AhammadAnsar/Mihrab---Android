# Mihrab Android — R8 shrinking rules for debug builds
# Shrinks unused AndroidX/Compose/Kotlin library bytecode from 16 DEX files (36 MB)
# down to a single lightweight DEX file (~3.5 MB) for fast real-device installation,
# while preserving all app symbols and readable stack traces for debugging & tests.

-dontobfuscate
-keep class com.example.** { *; }
-keep class androidx.activity.ComponentActivity { *; }
-keep class androidx.compose.ui.test.** { *; }
-dontwarn androidx.compose.ui.test.**
