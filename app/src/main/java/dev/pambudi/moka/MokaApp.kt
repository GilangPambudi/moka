package dev.pambudi.moka

import android.app.Application
import dev.pambudi.moka.data.AppStore

class MokaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppStore.init(this)
    }
}
