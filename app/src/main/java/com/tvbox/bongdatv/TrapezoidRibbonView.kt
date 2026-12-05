package com.tvbox.bongdatv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import androidx.appcompat.widget.AppCompatTextView

class TrapezoidRibbonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val ribbonPath = Path()
    private val sheenPath = Path()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.resources.displayMetrics.density * 1.2f
        color = Color.parseColor("#75FFFFFF")
    }

    private var isLiveMode: Boolean = true

    init {
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        textSize = 11.5f
        typeface = Typeface.DEFAULT_BOLD
        setSingleLine(true)
        val padH = (context.resources.displayMetrics.density * 18).toInt()
        val padBottom = (context.resources.displayMetrics.density * 2).toInt()
        setPadding(padH, 0, padH, padBottom)
    }

    fun setLiveRibbon(live: Boolean, label: String) {
        text = label
        if (isLiveMode != live || width > 0) {
            isLiveMode = live
            sheenPaint.color = if (live) Color.parseColor("#88FFFFFF") else Color.parseColor("#38FFFFFF")
            updatePathsAndShader(width, height)
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updatePathsAndShader(w, h)
    }

    private fun updatePathsAndShader(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val wf = w.toFloat()
        val hf = h.toFloat()
        val inset = hf * 0.42f
        val r = hf * 0.34f

        ribbonPath.reset()
        ribbonPath.moveTo(0f, 0f)
        ribbonPath.lineTo(wf, 0f)
        ribbonPath.lineTo(wf - inset + r * 0.38f, hf - r)
        ribbonPath.quadTo(wf - inset, hf, wf - inset - r, hf)
        ribbonPath.lineTo(inset + r, hf)
        ribbonPath.quadTo(inset, hf, inset - r * 0.38f, hf - r)
        ribbonPath.close()

        sheenPath.reset()
        sheenPath.moveTo(wf - inset + r * 0.32f, hf - r * 0.85f)
        sheenPath.quadTo(wf - inset, hf - 0.8f, wf - inset - r, hf - 0.8f)
        sheenPath.lineTo(inset + r, hf - 0.8f)
        sheenPath.quadTo(inset, hf - 0.8f, inset - r * 0.32f, hf - r * 0.85f)

        val colors = if (isLiveMode) {
            intArrayOf(
                Color.parseColor("#16841C"),
                Color.parseColor("#24AE2C"),
                Color.parseColor("#1A9120")
            )
        } else {
            intArrayOf(
                Color.parseColor("#252932"),
                Color.parseColor("#323846"),
                Color.parseColor("#282C37")
            )
        }
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, hf,
            colors,
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPath(ribbonPath, fillPaint)
        canvas.drawPath(sheenPath, sheenPaint)
        super.onDraw(canvas)
    }
}
