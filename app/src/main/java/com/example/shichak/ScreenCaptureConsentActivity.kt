
package com.example.shichak

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast

class ScreenCaptureConsentActivity : Activity() {

    companion object {
        const val ACTION_START_CAPTURE =
            "com.example.shichak.START_CAPTURE"

        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_RESULT_DATA = "capture_result_data"

        private const val REQUEST_CAPTURE = 5101
    }

    private var requestInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (requestInProgress) return

        val manager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        requestInProgress = true
        startActivityForResult(
            manager.createScreenCaptureIntent(),
            REQUEST_CAPTURE
        )
    }

    @Deprecated("Uses the platform activity result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != REQUEST_CAPTURE) return

        requestInProgress = false

        if (resultCode != RESULT_OK || data == null) {
            Toast.makeText(
                this,
                "تم إلغاء السماح بالتقاط الشاشة",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val serviceIntent = Intent(ACTION_START_CAPTURE)
            .setPackage(packageName)
            .putExtra(EXTRA_RESULT_CODE, resultCode)
            .putExtra(EXTRA_RESULT_DATA, data)

        sendBroadcast(serviceIntent)
        finish()
    }
}
