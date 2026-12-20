package com.example.superagent

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.MediaStore
import android.util.Log

private const val TAG = "SuperAgentIntents"

/**
 * Real Android intents, official portal launchers, and AudioManager media controls.
 * Never simulates unavailable bookings, orders, or unattended social publishing.
 */
class SuperAgentIntents(private val context: Context) {

    fun openInstagram(): Boolean =
        openPackageOrUrl("com.instagram.android", "https://www.instagram.com/")

    fun openFacebookPages(): Boolean =
        openPackageOrUrl("com.facebook.pages.app", "https://business.facebook.com/")

    fun openYouTubeStudio(): Boolean =
        openPackageOrUrl("com.google.android.apps.youtube.creator", "https://studio.youtube.com/")

    fun openOfficialPortal(url: String): Boolean {
        val safeUrl = url.trim().let {
            if (it.startsWith("https://") || it.startsWith("http://")) it else "https://$it"
        }
        return openIntentSafe(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }

    fun searchIrctcTrains(from: String, to: String, dateLabel: String): Boolean {
        val query = listOf(from, to, dateLabel).filter { it.isNotBlank() }.joinToString(" ")
        val url = if (query.isBlank()) {
            "https://www.irctc.co.in/nget/train-search"
        } else {
            "https://www.confirmtkt.com/rbooking-d/trains/from/${Uri.encode(from.ifBlank { "NDLS" })}/to/${Uri.encode(to.ifBlank { "BCT" })}"
        }
        return openOfficialPortal(url)
    }

    fun openPnrStatus(pnr: String): Boolean {
        val digits = pnr.filter(Char::isDigit)
        val url = if (digits.length == 10) {
            "https://www.confirmtkt.com/pnr-status/$digits"
        } else {
            "https://www.indianrail.gov.in/enquiry/PNR/PnrEnquiry.html"
        }
        return openOfficialPortal(url)
    }

    fun openTravelPortal(portal: String): Boolean = when (portal.uppercase()) {
        "IRCTC" -> openPackageOrUrl("cris.org.in.prs.ima", "https://www.irctc.co.in/nget/train-search")
        "IXIGO" -> openPackageOrUrl("com.ixigo.train.ixitrain", "https://www.ixigo.com/trains")
        "CONFIRMTKT" -> openPackageOrUrl("com.confirmtkt.lite", "https://www.confirmtkt.com/")
        else -> openOfficialPortal("https://www.irctc.co.in/nget/train-search")
    }

    fun searchFoodPlatform(platform: String, query: String): Boolean {
        val encoded = Uri.encode(query.trim().ifBlank { "biryani" })
        return when (platform.uppercase()) {
            "SWIGGY" -> openOfficialPortal("https://www.swiggy.com/search?query=$encoded")
            "ZOMATO" -> openOfficialPortal("https://www.zomato.com/search?q=$encoded")
            "ONDC" -> openOfficialPortal("https://www.google.com/search?q=${Uri.encode("ONDC order food $query")}")
            else -> openOfficialPortal("https://www.swiggy.com/search?query=$encoded")
        }
    }

    fun prepareWhatsAppShare(phoneDigits: String, text: String): Boolean {
        val cleanPhone = phoneDigits.filter(Char::isDigit)
        val encodedText = Uri.encode(text.trim())
        val url = if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
        return openOfficialPortal(url)
    }

    fun searchAndPlayMusic(query: String): Boolean {
        val clean = query.trim()
        if (clean.isBlank()) {
            return runCatching {
                openIntentSafe(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))
            }.getOrDefault(false) || openOfficialPortal("https://music.youtube.com")
        }
        val playSearchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, clean)
        }
        return openIntentSafe(playSearchIntent) ||
            openOfficialPortal("https://music.youtube.com/search?q=${Uri.encode(clean)}")
    }

    fun getMediaVolumePercent(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun adjustMediaVolume(direction: Int): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        val flag = if (direction > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, AudioManager.FLAG_SHOW_UI)
        return getMediaVolumePercent()
    }

    fun toggleMediaMute(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
        return getMediaVolumePercent()
    }

    private fun openPackageOrUrl(packageName: String, fallbackUrl: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null && openIntentSafe(launchIntent)) return true
        return openOfficialPortal(fallbackUrl)
    }

    private fun openIntentSafe(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (e: Exception) {
            Log.e(TAG, "Intent failed: $intent", e)
            false
        }
    }
}
