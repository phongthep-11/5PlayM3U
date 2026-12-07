package com.j5play.m3u

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.j5play.m3u.web.ShareIntentParser

/**
 * Lightweight invisible receiver for "Share -> J5PlayM3U" from the YouTube or browser app.
 * Saves the shared URL directly into CarPlaybackBridge + History without interrupting the user.
 */
class ShareReceiverActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleShare(intent)
        finish()
    }

    private fun handleShare(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND) return
        val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)
        val sharedSubject = incoming.getStringExtra(Intent.EXTRA_SUBJECT)
        val parsed = ShareIntentParser.parseSharedText(sharedText, sharedSubject)
        if (parsed != null) {
            val app = J5Application.from(this)
            app.carBridge.openUrl(
                url = parsed.url,
                desktopMode = false,
                titleHint = parsed.titleHint
            )
            Toast.makeText(
                this,
                "ส่งลิงก์เข้า J5PlayM3U แล้ว พร้อมเปิดบนจอรถ",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                this,
                "ไม่พบลิงก์เว็บหรือ YouTube ในข้อความที่แชร์",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
