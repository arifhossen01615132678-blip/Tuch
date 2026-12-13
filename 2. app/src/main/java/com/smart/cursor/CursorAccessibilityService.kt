package com.smart.cursor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.DisplayMetrics
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*

class CursorAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var cursorView: ImageView
    private lateinit var trackpadLayout: LinearLayout
    private lateinit var miniBubble: TextView
    private lateinit var cursorParams: WindowManager.LayoutParams
    private lateinit var padParams: WindowManager.LayoutParams
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private var cursorX = 450f
    private var cursorY = 750f
    private var cursorSpeed = 1.8f
    private var screenWidth = 1080
    private var screenHeight = 2400

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        setupFloatingCursor()
        setupFloatingTrackpad()
        setupMiniBubble()
    }

    private fun getOverlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
    }

    private fun makeRoundedBg(colorHex: String, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(Color.parseColor(colorHex))
            setStroke(2, Color.parseColor("#334155"))
        }
    }

    private fun setupFloatingCursor() {
        cursorView = ImageView(this).apply {
            setImageResource(R.drawable.ic_mouse_cursor)
        }

        cursorParams = WindowManager.LayoutParams(
            68, 68,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = cursorX.toInt()
            y = cursorY.toInt()
        }

        windowManager.addView(cursorView, cursorParams)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupMiniBubble() {
        miniBubble = TextView(this).apply {
            text = "🖱️"
            textSize = 18f
            gravity = Gravity.CENTER
            background = makeRoundedBg("#1E293B", 25f)
            visibility = View.GONE
        }

        bubbleParams = WindowManager.LayoutParams(
            120, 120,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = 20
            y = 0
        }

        var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f; var moved = false
        miniBubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = bubbleParams.x; initY = bubbleParams.y
                    touchX = event.rawX; touchY = event.rawY; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true
                    bubbleParams.x = initX - dx
                    bubbleParams.y = initY + dy
                    windowManager.updateViewLayout(miniBubble, bubbleParams)
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        miniBubble.visibility = View.GONE
                        trackpadLayout.visibility = View.VISIBLE
                        cursorView.visibility = View.VISIBLE
                    }
                }
            }
            true
        }

        windowManager.addView(miniBubble, bubbleParams)
    }
    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingTrackpad() {
        trackpadLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = makeRoundedBg("#E60F172A", 16f)
            setPadding(22, 18, 22, 18)
        }

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val dragHandle = TextView(this).apply {
            text = "⠿ Move Pad"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnSpeed = TextView(this).apply {
            text = "⚡1.8x"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 12f
            setPadding(14, 4, 14, 4)
            setOnClickListener {
                cursorSpeed = when (cursorSpeed) {
                    1.2f -> 1.8f
                    1.8f -> 2.8f
                    else -> 1.2f
                }
                text = "⚡${cursorSpeed}x"
            }
        }
        val btnResize = TextView(this).apply {
            text = "⤢"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 14f
            setPadding(14, 4, 14, 4)
            var isLarge = false
            setOnClickListener {
                isLarge = !isLarge
                padParams.width = if (isLarge) 840 else 640
                padParams.height = if (isLarge) 640 else 480
                windowManager.updateViewLayout(trackpadLayout, padParams)
            }
        }
        val btnHide = TextView(this).apply {
            text = "—"
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 14f
            setPadding(14, 4, 8, 4)
            setOnClickListener {
                trackpadLayout.visibility = View.GONE
                cursorView.visibility = View.GONE
                miniBubble.visibility = View.VISIBLE
            }
        }
        topBar.addView(dragHandle); topBar.addView(btnSpeed); topBar.addView(btnResize); topBar.addView(btnHide)
        trackpadLayout.addView(topBar)

        val touchSurface = View(this).apply {
            background = makeRoundedBg("#1E293B", 12f)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(0, 14, 0, 14)
            }
        }
        trackpadLayout.addView(touchSurface)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun addActionBtn(label: String, onClick: () -> Unit) {
            val btn = TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 11f
                gravity = Gravity.CENTER
                background = makeRoundedBg("#334155", 8f)
                layoutParams = LinearLayout.LayoutParams(0, 82, 1f).apply { marginEnd = 6 }
                setOnClickListener { onClick() }
            }
            btnRow.addView(btn)
        }

        addActionBtn("Click") { performGlobalClick(cursorX, cursorY) }
        addActionBtn("Hold") { performGlobalClick(cursorX, cursorY, 650L) }
        addActionBtn("▲") { performGlobalScroll(cursorX, cursorY, 500f) }
        addActionBtn("▼") { performGlobalScroll(cursorX, cursorY, -500f) }
        addActionBtn("Back") { performGlobalAction(GLOBAL_ACTION_BACK) }

        trackpadLayout.addView(btnRow)

        padParams = WindowManager.LayoutParams(
            640, 480,
            getOverlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = 40
            y = 120
        }

        windowManager.addView(trackpadLayout, padParams)

        var lastX = 0f; var lastY = 0f
        val gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                performGlobalClick(cursorX, cursorY)
                return true
            }
        })

        touchSurface.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x; lastY = event.y
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.x - lastX) * cursorSpeed
                    val dy = (event.y - lastY) * cursorSpeed

                    cursorX = (cursorX + dx).coerceIn(0f, screenWidth.toFloat())
                    cursorY = (cursorY + dy).coerceIn(0f, screenHeight.toFloat())

                    cursorParams.x = cursorX.toInt()
                    cursorParams.y = cursorY.toInt()
                    windowManager.updateViewLayout(cursorView, cursorParams)

                    lastX = event.x; lastY = event.y
                }
            }
            true
        }

        var initPadX = 0; var initPadY = 0; var initTouchX = 0f; var initTouchY = 0f
        dragHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initPadX = padParams.x; initPadY = padParams.y
                    initTouchX = event.rawX; initTouchY = event.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    padParams.x = initPadX - (event.rawX - initTouchX).toInt()
                    padParams.y = initPadY - (event.rawY - initTouchY).toInt()
                    windowManager.updateViewLayout(trackpadLayout, padParams)
                }
            }
            true
        }
    }

    private fun performGlobalClick(x: Float, y: Float, durationMs: Long = 50L) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    private fun performGlobalScroll(x: Float, y: Float, deltaY: Float) {
        val endY = (y + deltaY).coerceIn(50f, screenHeight - 50f)
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 260L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        if (::cursorView.isInitialized) windowManager.removeView(cursorView)
        if (::trackpadLayout.isInitialized) windowManager.removeView(trackpadLayout)
        if (::miniBubble.isInitialized) windowManager.removeView(miniBubble)
    }
}
