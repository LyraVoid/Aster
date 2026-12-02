package me.bmax.apatch.util

import me.bmax.apatch.Natives
import kotlin.concurrent.thread

class SuUnavailableException : IllegalStateException("Natives.su() was rejected")

// Natives.su() elevates the calling thread for the rest of the process and KernelPatch
// authorises supercalls by that uid, so pooled workers must never be elevated. Each call
// runs on a fresh thread that dies afterwards, taking the elevation with it.
object RootIo {
    fun <T> withRootBlocking(block: () -> T): T {
        var outcome: Result<T>? = null
        thread(name = "apatch-root-io", isDaemon = true) {
            outcome = runCatching {
                if (!Natives.su(0, null)) throw SuUnavailableException()
                block()
            }
        }.join()
        return checkNotNull(outcome) { "root thread did not run" }.getOrThrow()
    }
}
