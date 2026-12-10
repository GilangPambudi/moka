package dev.pambudi.moka

import android.app.Application
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.engine.Downloads
import dev.pambudi.moka.engine.Notifier

class MokaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppStore.init(this)
        Library.init(this)
        Notifier.ensureChannels(this)
        dev.pambudi.moka.engine.Instagram.refresh(this)
        Downloads.sweep(this)
        // Jobs still queued from last time carry on.
        if (Library.nextQueued() != null) Downloads.kick(this)
    }
}
