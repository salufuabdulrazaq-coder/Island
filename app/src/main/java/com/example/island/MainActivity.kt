package com.example.island

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.island.state.IslandStateManager

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        IslandStateManager.loadStyle(this)

        findViewById<Button>(R.id.btnOverlayPermission).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnNotificationListener).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        findViewById<Button>(R.id.btnStyleClassic).setOnClickListener {
            IslandStateManager.updateStyle(this) { style ->
                style.copy(
                    backgroundColorHex = "#000000",
                    cornerRadiusDp = 24f,
                    horizontalPaddingDp = 14,
                    verticalPaddingDp = 6
                )
            }
        }

        findViewById<Button>(R.id.btnStyleSlim).setOnClickListener {
            IslandStateManager.updateStyle(this) { style ->
                style.copy(
                    backgroundColorHex = "#1A1A1A",
                    cornerRadiusDp = 18f,
                    horizontalPaddingDp = 10,
                    verticalPaddingDp = 4
                )
            }
        }
    }
}
