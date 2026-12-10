package dev.pambudi.moka.engine

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Instagram sign-in (FR-42): the WebView's cookies are written to a Netscape cookies.txt in
 * noBackupFilesDir, which yt-dlp reads with --cookies. Signing out deletes both.
 */
object Instagram {
    const val LOGIN_URL = "https://www.instagram.com/accounts/login/"
    private const val HOST = "https://www.instagram.com"

    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    fun refresh(context: Context) {
        _signedIn.value = Engine.cookieFile(context).exists()
    }

    /** Saves the cookies when the session cookie is there. Returns true once signed in. */
    fun captureCookies(context: Context): Boolean {
        val raw = CookieManager.getInstance().getCookie(HOST) ?: return false
        val cookies = raw.split(";").mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
        }
        if (cookies.none { it.first == "sessionid" && it.second.isNotBlank() }) return false
        val expiry = System.currentTimeMillis() / 1000 + 365L * 24 * 3600
        val text = buildString {
            append("# Netscape HTTP Cookie File\n")
            cookies.forEach { (name, value) ->
                append(".instagram.com\tTRUE\t/\tTRUE\t$expiry\t$name\t$value\n")
            }
        }
        val file = Engine.cookieFile(context)
        file.writeText(text)
        _signedIn.value = true
        return true
    }

    fun signOut(context: Context) {
        Engine.cookieFile(context).delete()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        _signedIn.value = false
    }
}
