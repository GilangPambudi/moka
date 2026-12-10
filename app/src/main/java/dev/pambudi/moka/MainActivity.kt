package dev.pambudi.moka

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.ui.AppRoot
import dev.pambudi.moka.ui.theme.MokaTheme
import dev.pambudi.moka.util.Locales
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Locales.wrap(newBase, AppStore.languageOf(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppStore.init(this)
        enableEdgeToEdge()
        if (savedInstanceState == null) takeShared(intent)
        // After onboarding the engine is unpacked already; this only loads it and is quick.
        if (AppStore.settings.value.onboarded) lifecycleScope.launch { Engine.prepare(this@MainActivity) }
        setContent {
            val settings by AppStore.settings.collectAsStateWithLifecycle()
            val first = remember { settings.language }
            LaunchedEffect(settings.language) {
                val needsRecreate = Locales.apply(this@MainActivity, settings.language)
                if (needsRecreate && settings.language != first) recreate()
            }
            MokaTheme(settings.style, settings.theme, settings.palette) {
                AppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeShared(intent)
    }

    private fun takeShared(intent: Intent?) {
        val text = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> null
        } ?: return
        AppStore.share(text)
    }
}
