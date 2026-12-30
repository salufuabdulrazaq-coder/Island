package com.example.island.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import com.example.island.R
import com.example.island.state.IslandMode
import com.example.island.state.IslandOrientation
import com.example.island.state.IslandStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

class IslandAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var islandView: View
    private lateinit var params: WindowManager.LayoutParams

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 16
        }

        islandView = LayoutInflater.from(this).inflate(R.layout.layout_dynamic_island, null)
        setupGestures(islandView)
        windowManager.addView(islandView, params)

        observeState()
    }

    private fun observeState() {
        serviceScope.launch {
            IslandStateManager.uiState.collect { state ->
                val titleView = islandView.findViewById<TextView>(R.id.islandTitle)
                val subtitleView = islandView.findViewById<TextView>(R.id.islandSubtitle)

                val topItem = state.activities.firstOrNull()
                if (topItem != null) {
                    titleView.text = topItem.title
                    if (topItem.subtitle.isNotBlank() && state.mode != IslandMode.COLLAPSED) {
                        subtitleView.text = topItem.subtitle
                        subtitleView.visibility = View.VISIBLE
                    } else {
                        subtitleView.visibility = View.GONE
                    }
                } else {
                    titleView.text = "Island Ready"
                    subtitleView.visibility = View.GONE
                }

                params.y = if (state.orientation == IslandOrientation.LANDSCAPE) 8 else 16
                if (islandView.isAttachedToWindow) {
                    windowManager.updateViewLayout(islandView, params)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupGestures(view: View) {
        val gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val current = IslandStateManager.uiState.value
                    val nextMode = if (current.mode == IslandMode.EXPANDED) {
                        IslandMode.COLLAPSED
                    } else {
                        IslandMode.EXPANDED
                    }
                    IslandStateManager.setMode(nextMode)
                    return true
                }

                override fun onLongPress(e: MotionEvent) {
                    IslandStateManager.setMode(IslandMode.EXPANDED)
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    if (e1 == null) return false
                    val dx = e2.x - e1.x
                    val dy = e2.y - e1.y

                    // Swipe down -> launch system assistant / AI search
                    if (dy > 90f && abs(dy) > abs(dx)) {
                        launchAssistant()
                        return true
                    }

                    // Swipe left or right -> dismiss top active item
                    if (abs(dx) > 90f && abs(dx) > abs(dy)) {
                        val topId = IslandStateManager.uiState.value.activities.firstOrNull()?.id
                        if (topId != null) {
                            IslandStateManager.removeActivity(topId)
                        }
                        return true
                    }
                    return false
                }
            }
        )

        view.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }
    }

    private fun launchAssistant() {
        mainHandler.post {
            try {
                val intent = Intent(Intent.ACTION_ASSIST).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (_: Exception) {
                // Ignore if no assistant activity is configured on the device
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val orientation = if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            IslandOrientation.LANDSCAPE
        } else {
            IslandOrientation.PORTRAIT
        }
        IslandStateManager.setOrientation(orientation)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        if (::islandView.isInitialized && islandView.isAttachedToWindow) {
            windowManager.removeView(islandView)
        }
    }
}
