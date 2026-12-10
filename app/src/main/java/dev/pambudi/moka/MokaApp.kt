package dev.pambudi.moka

import android.app.Application
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.engine.Downloads
import dev.pambudi.moka.engine.Notifier

class MokaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The crash screen runs in its own process and needs none of the app's setup,
        // which may be the very thing that crashed.
        if (getProcessName().endsWith(":crash")) return
        CrashReporter.install(this)
        AppStore.init(this)
        Library.init(this)
        Notifier.ensureChannels(this)
        dev.pambudi.moka.engine.Instagram.refresh(this)
        Downloads.sweep(this)
        // Jobs still queued from last time carry on.
        if (Library.nextQueued() != null) Downloads.kick(this)
    }
}
