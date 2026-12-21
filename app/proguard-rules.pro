# App-specific R8 rules. Keep this file minimal: Compose, AndroidX and Kotlin
# ship their own consumer rules. Add a rule only with a comment explaining why.

# Readable stack traces in release builds.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
