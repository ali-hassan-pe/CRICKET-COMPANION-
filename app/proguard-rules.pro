# Release shrinking and optimisation (R8).
#
# Every library this app uses ships its own rules (Compose, Hilt, DataStore, coroutines,
# kotlinx.serialization, Navigation), and the app has no reflection of its own, so nothing else
# needs keeping. Do not add broad rules such as "-keep class androidx.compose.** { *; }": they
# switch off R8's optimisations and make the release app noticeably slower.

# Readable crash stack traces from release builds.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
