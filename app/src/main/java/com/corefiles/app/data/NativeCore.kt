package com.corefiles.app.data

object NativeCore {
    val isLoaded: Boolean = try {
        System.loadLibrary("corefiles_rs")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun rustEngineVersion(): String
    external fun fastCopy(src: String, dst: String): Boolean
    external fun dirSize(path: String): Long

    fun label(): String = if (isLoaded) {
        try { rustEngineVersion() } catch (_: Throwable) { "jvm-fallback" }
    } else {
        "jvm-fallback"
    }
}
