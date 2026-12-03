package edu.gtri.gpssample.guided_setup

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class SpotlightOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99000000.toInt()
        style = Paint.Style.FILL
    }

    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val spotlightBorderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD166")
            style = Paint.Style.STROKE
            strokeWidth = 3f * resources.displayMetrics.density
        }

    private val targetRect = RectF()
    private var hasTarget = false

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        isClickable = false
        isFocusable = false
    }

    fun highlight(target: View?) {
        if (target == null) {
            clearTarget()
            return
        }

        val visibleRect = Rect()

        if (!target.getGlobalVisibleRect(visibleRect)) {
            clearTarget()
            return
        }

        val overlayLocation = IntArray(2)
        getLocationOnScreen(overlayLocation)

        val padding = 8f * resources.displayMetrics.density

        // Convert screen coordinates into overlay-local coordinates.
        targetRect.set(
            visibleRect.left - overlayLocation[0] - padding,
            visibleRect.top - overlayLocation[1] - padding,
            visibleRect.right - overlayLocation[0] + padding,
            visibleRect.bottom - overlayLocation[1] + padding
        )

        val horizontalInset = 12f * resources.displayMetrics.density

        targetRect.inset(horizontalInset, 0f)
        targetRect.top = maxOf(0f, targetRect.top)

        hasTarget = true
        visibility = VISIBLE
        invalidate()
    }

    fun clearTarget() {
        hasTarget = false
        visibility = GONE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val checkpoint = canvas.saveLayer(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            null
        )

        // Dim the entire screen.
        canvas.drawRect(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            dimPaint
        )

        if (hasTarget) {
            val radius = 10f * resources.displayMetrics.density

            // Cut out the highlighted area.
            val path = Path().apply {
                addRoundRect(
                    targetRect,
                    radius,
                    radius,
                    Path.Direction.CW
                )
            }

            canvas.drawPath(path, clearPaint)

            val halfStroke = spotlightBorderPaint.strokeWidth / 2f

            val borderRect = RectF(targetRect).apply {
                inset(halfStroke + 1f, halfStroke + 1f)
            }

            canvas.drawRoundRect(
                borderRect,
                radius,
                radius,
                spotlightBorderPaint
            )
        }

        canvas.restoreToCount(checkpoint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return false
    }
}