# Keep class names for reflection (qualifiedName)
-keepnames class eu.kanade.tachiyomi.extension.all.komga.Komga

# Suwayomi loads converted JVM bytecode, which rejects some optimized class merges.
-dontoptimize
