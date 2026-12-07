package com.kikko.toquerapido

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class TouchService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var menu: View? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        closeMenu()
        bubble?.let { runCatching { wm.removeView(it) } }
        bubble = null
        return super.onUnbind(intent)
    }

    // ---------- Botão flutuante ----------

    private fun showBubble() {
        val size = dp(52)
        val outer = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(Color.parseColor("#B3222222"))
        }
        val inner = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#E6FFFFFF"))
        }
        val bg = LayerDrawable(arrayOf(outer, inner)).apply {
            val m = dp(13)
            setLayerInset(1, m, m, m, m)
        }

        val view = View(this).apply { background = bg }
        val params = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - size
            y = resources.displayMetrics.heightPixels / 3
        }

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        view.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var touchX = 0f
            var touchY = 0f
            var moved = false

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val p = bubbleParams ?: return false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = p.x; startY = p.y
                        touchX = e.rawX; touchY = e.rawY
                        moved = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - touchX).toInt()
                        val dy = (e.rawY - touchY).toInt()
                        if (abs(dx) > slop || abs(dy) > slop) moved = true
                        if (moved) {
                            p.x = startX + dx
                            p.y = startY + dy
                            wm.updateViewLayout(v, p)
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (moved) snapToEdge(v, p) else onBubbleTap()
                    }
                }
                return true
            }
        })

        bubble = view
        bubbleParams = params
        wm.addView(view, params)
    }

    private fun snapToEdge(v: View, p: WindowManager.LayoutParams) {
        val screenW = resources.displayMetrics.widthPixels
        p.x = if (p.x + p.width / 2 < screenW / 2) 0 else screenW - p.width
        wm.updateViewLayout(v, p)
    }

    private fun onBubbleTap() {
        val quick = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("quick", false)
        if (quick) lockScreen() else if (menu == null) openMenu() else closeMenu()
    }

    // ---------- Menu ----------

    private fun openMenu() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#66000000"))
            setOnClickListener { closeMenu() }
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#F0222222"))
            }
            setOnClickListener { }
        }

        val items = listOf<Triple<String, String, () -> Unit>>(
            Triple("🔒", "Bloquear", { lockScreen() }),
            Triple("🏠", "Início", { performGlobalAction(GLOBAL_ACTION_HOME) }),
            Triple("◀", "Voltar", { performGlobalAction(GLOBAL_ACTION_BACK) }),
            Triple("▣", "Recentes", { performGlobalAction(GLOBAL_ACTION_RECENTS) }),
            Triple("🔔", "Notificações", { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) }),
            Triple("⚙", "Config. rápidas", { performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) })
        )

        items.chunked(3).forEach { rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEach { (icon, label, action) ->
                row.addView(menuButton(icon, label) {
                    closeMenu()
                    root.postDelayed({ action() }, 150)
                })
            }
            panel.addView(row)
        }

        root.addView(
            panel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        menu = root
        wm.addView(root, params)
    }

    private fun menuButton(icon: String, label: String, onClick: () -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(10), dp(6), dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(88), dp(84))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#33FFFFFF"))
            }
            setOnClickListener { onClick() }
        }
        box.addView(TextView(this).apply {
            text = icon
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        box.addView(TextView(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        val lp = box.layoutParams as LinearLayout.LayoutParams
        lp.setMargins(dp(4), dp(4), dp(4), dp(4))
        return box
    }

    private fun closeMenu() {
        menu?.let { runCatching { wm.removeView(it) } }
        menu = null
    }

    private fun lockScreen() {
        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    }
}
