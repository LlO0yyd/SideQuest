package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.data.engine.DateHelper
import com.example.data.model.ThemeMode
import com.example.ui.theme.accentPaletteFor
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object WidgetRenderer {
    const val EXTRA_WIDGET_DESTINATION = "com.example.WIDGET_DESTINATION"
    const val DEST_DASHBOARD = "DASHBOARD"
    const val DEST_TASKS = "TASKS"

    private const val REQ_OPEN_DASHBOARD = 8101
    private const val REQ_OPEN_TASKS = 8102
    private const val REQ_OPEN_TASKS_CTA = 8103

    private const val DARK_TEXT_PRIMARY = 0xFFF4F4F0.toInt()
    private const val DARK_TEXT_SECONDARY = 0xFF9CA3AF.toInt()
    private const val LIGHT_TEXT_PRIMARY = 0xFF111318.toInt()
    private const val LIGHT_TEXT_SECONDARY = 0xFF5A6270.toInt()

    fun resolveIsDark(context: Context, themeModeRaw: String): Boolean {
        return when (ThemeMode.fromRaw(themeModeRaw)) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun buildProgressionRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_player_progression)
        val effectiveTheme = if (snapshot.signedIn) snapshot.themeMode else ThemeMode.SYSTEM.name
        val isDark = resolveIsDark(context, effectiveTheme)
        val accent = accentPaletteFor(snapshot.accentKey, isDark)

        val primaryText = if (isDark) DARK_TEXT_PRIMARY else LIGHT_TEXT_PRIMARY
        val secondaryText = if (isDark) DARK_TEXT_SECONDARY else LIGHT_TEXT_SECONDARY
        val accentPrimary = accent.primary.toArgb()
        val accentBright = accent.bright.toArgb()

        views.setImageViewResource(
            R.id.widget_prog_bg,
            if (isDark) R.drawable.widget_glass_bg_dark else R.drawable.widget_glass_bg_light
        )
        views.setImageViewBitmap(
            R.id.widget_prog_crest,
            createHexCrestBitmap(
                isDark = isDark,
                strokeColor = accentPrimary,
                coreColor = accentBright
            )
        )

        views.setTextColor(R.id.widget_prog_level, primaryText)
        views.setTextColor(R.id.widget_prog_title, accentBright)
        views.setTextColor(R.id.widget_prog_total_xp, primaryText)
        views.setTextColor(R.id.widget_prog_total_label, secondaryText)
        views.setTextColor(R.id.widget_prog_remaining, secondaryText)
        views.setTextColor(R.id.widget_prog_fraction, accentBright)
        views.setTextColor(R.id.widget_prog_status_msg, secondaryText)

        val openDashboardPi = createLaunchPendingIntent(
            context = context,
            destination = DEST_DASHBOARD,
            requestCode = REQ_OPEN_DASHBOARD
        )
        views.setOnClickPendingIntent(R.id.widget_prog_root, openDashboardPi)

        if (!snapshot.signedIn || !snapshot.onboardingCompleted || snapshot.deletionPending) {
            views.setTextViewText(R.id.widget_prog_level, "SIDEQUEST")
            views.setTextViewText(
                R.id.widget_prog_title,
                when {
                    !snapshot.signedIn -> "SYNC PAUSED"
                    snapshot.deletionPending -> "RECOVERY WINDOW"
                    else -> "SETUP PENDING"
                }
            )
            views.setViewVisibility(R.id.widget_prog_total_container, View.GONE)
            views.setViewVisibility(R.id.widget_prog_bar, View.GONE)
            views.setViewVisibility(R.id.widget_prog_footer, View.GONE)
            views.setViewVisibility(R.id.widget_prog_status_msg, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_prog_status_msg,
                when {
                    !snapshot.signedIn -> context.getString(R.string.widget_sign_in_progression)
                    snapshot.deletionPending -> "Account deletion pending · Tap to review in SideQuest."
                    else -> "Finish onboarding in SideQuest to track XP & levels."
                }
            )
            return views
        }

        val numFmt = NumberFormat.getIntegerInstance(Locale.getDefault())
        val fraction = snapshot.xpFraction.coerceIn(0f, 1f)
        val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)

        views.setViewVisibility(R.id.widget_prog_total_container, View.VISIBLE)
        views.setViewVisibility(R.id.widget_prog_bar, View.VISIBLE)
        views.setViewVisibility(R.id.widget_prog_footer, View.VISIBLE)
        views.setViewVisibility(R.id.widget_prog_status_msg, View.GONE)

        views.setTextViewText(R.id.widget_prog_level, "LEVEL ${snapshot.level}")
        views.setTextViewText(
            R.id.widget_prog_title,
            snapshot.selectedTitle.ifBlank { "Initiate" }.uppercase(Locale.getDefault())
        )
        views.setTextViewText(R.id.widget_prog_total_xp, "${numFmt.format(snapshot.totalXp)} XP")
        views.setTextViewText(
            R.id.widget_prog_remaining,
            "${numFmt.format(snapshot.xpRemaining)} XP to Level ${snapshot.level + 1}"
        )
        views.setTextViewText(
            R.id.widget_prog_fraction,
            "${numFmt.format(snapshot.xpIntoLevel)} / ${numFmt.format(snapshot.xpRequiredForNext)} XP"
        )
        views.setImageViewBitmap(
            R.id.widget_prog_bar,
            createProgressBarBitmap(
                fraction = fraction,
                isDark = isDark,
                fillColor = accentPrimary,
                accentGlowColor = accentBright
            )
        )
        views.setContentDescription(
            R.id.widget_prog_bar,
            "$pct percent to Level ${snapshot.level + 1}"
        )

        return views
    }

    fun buildDailyQuestRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_daily_quest)
        val effectiveTheme = if (snapshot.signedIn) snapshot.themeMode else ThemeMode.SYSTEM.name
        val isDark = resolveIsDark(context, effectiveTheme)
        val accent = accentPaletteFor(snapshot.accentKey, isDark)

        val primaryText = if (isDark) DARK_TEXT_PRIMARY else LIGHT_TEXT_PRIMARY
        val secondaryText = if (isDark) DARK_TEXT_SECONDARY else LIGHT_TEXT_SECONDARY
        val accentPrimary = accent.primary.toArgb()
        val accentOnPrimary = accent.onPrimary.toArgb()
        val accentBright = accent.bright.toArgb()

        views.setImageViewResource(
            R.id.widget_quest_bg,
            if (isDark) R.drawable.widget_glass_bg_dark else R.drawable.widget_glass_bg_light
        )
        views.setInt(R.id.widget_quest_cta_bg, "setColorFilter", accentPrimary)
        views.setTextColor(R.id.widget_quest_cta_label, accentOnPrimary)

        views.setTextColor(R.id.widget_quest_header, secondaryText)
        views.setTextColor(R.id.widget_quest_date, primaryText)
        views.setTextColor(R.id.widget_quest_ratio, primaryText)
        views.setTextColor(R.id.widget_quest_subtitle, secondaryText)
        views.setTextColor(R.id.widget_quest_pct_remaining, accentBright)
        views.setTextColor(R.id.widget_quest_status_msg, secondaryText)

        val openTasksRootPi = createLaunchPendingIntent(
            context = context,
            destination = DEST_TASKS,
            requestCode = REQ_OPEN_TASKS
        )
        val openTasksCtaPi = createLaunchPendingIntent(
            context = context,
            destination = DEST_TASKS,
            requestCode = REQ_OPEN_TASKS_CTA
        )
        views.setOnClickPendingIntent(R.id.widget_quest_root, openTasksRootPi)
        views.setOnClickPendingIntent(R.id.widget_quest_cta_btn, openTasksCtaPi)

        val currentTodayKey = DateHelper.todayKey()
        views.setTextViewText(R.id.widget_quest_date, DateHelper.shortDayLabel(currentTodayKey))

        if (!snapshot.signedIn || !snapshot.onboardingCompleted || snapshot.deletionPending) {
            views.setViewVisibility(R.id.widget_quest_metrics_row, View.GONE)
            views.setViewVisibility(R.id.widget_quest_bar, View.GONE)
            views.setViewVisibility(R.id.widget_quest_status_msg, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_quest_cta_label,
                context.getString(R.string.widget_open_app_cta)
            )
            views.setTextViewText(
                R.id.widget_quest_status_msg,
                when {
                    !snapshot.signedIn -> context.getString(R.string.widget_sign_in_quests)
                    snapshot.deletionPending -> "Account recovery active · Tap to open SideQuest."
                    else -> "Complete setup in SideQuest to view today's quests."
                }
            )
            return views
        }

        val isDateStale = snapshot.todayKey != currentTodayKey
        if (isDateStale) {
            views.setViewVisibility(R.id.widget_quest_metrics_row, View.GONE)
            views.setViewVisibility(R.id.widget_quest_bar, View.VISIBLE)
            views.setViewVisibility(R.id.widget_quest_status_msg, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_quest_cta_label,
                context.getString(R.string.widget_open_quests_cta)
            )
            views.setTextViewText(
                R.id.widget_quest_status_msg,
                "New day started · Tap to sync today's quests."
            )
            views.setImageViewBitmap(
                R.id.widget_quest_bar,
                createProgressBarBitmap(
                    fraction = 0f,
                    isDark = isDark,
                    fillColor = accentPrimary,
                    accentGlowColor = accentBright
                )
            )
            return views
        }

        views.setViewVisibility(R.id.widget_quest_metrics_row, View.VISIBLE)
        views.setViewVisibility(R.id.widget_quest_bar, View.VISIBLE)
        views.setViewVisibility(R.id.widget_quest_status_msg, View.GONE)

        val total = snapshot.todayTotal.coerceAtLeast(0)
        val completed = snapshot.todayCompleted.coerceIn(0, total)
        val remaining = snapshot.todayRemaining.coerceAtLeast(0)
        val fraction = if (total == 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)

        views.setTextViewText(R.id.widget_quest_ratio, "$completed / $total")
        if (total == 0) {
            views.setTextViewText(R.id.widget_quest_subtitle, "no quests today")
            views.setTextViewText(R.id.widget_quest_pct_remaining, "Tap to add")
            views.setTextViewText(
                R.id.widget_quest_cta_label,
                context.getString(R.string.widget_add_quest_cta)
            )
        } else {
            views.setTextViewText(
                R.id.widget_quest_subtitle,
                context.getString(R.string.widget_completed_label)
            )
            val statusDetail = if (remaining == 0) "$pct% · All clear" else "$pct% · $remaining left"
            views.setTextViewText(R.id.widget_quest_pct_remaining, statusDetail)
            views.setTextViewText(
                R.id.widget_quest_cta_label,
                context.getString(R.string.widget_open_quests_cta)
            )
        }

        views.setImageViewBitmap(
            R.id.widget_quest_bar,
            createProgressBarBitmap(
                fraction = fraction,
                isDark = isDark,
                fillColor = accentPrimary,
                accentGlowColor = accentBright
            )
        )
        views.setContentDescription(
            R.id.widget_quest_bar,
            "$completed of $total quests completed today, $pct percent"
        )

        return views
    }

    private fun createLaunchPendingIntent(
        context: Context,
        destination: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.action.OPEN_WIDGET_$destination"
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Draws SideQuest's geometric hexagonal crest inside a subtle glass badge (~36 KB bitmap).
     */
    private fun createHexCrestBitmap(
        isDark: Boolean,
        strokeColor: Int,
        coreColor: Int
    ): Bitmap {
        val sizePx = 96
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgFill = if (isDark) 0xFF14171F.toInt() else 0xFFF5F6FA.toInt()
        val rect = RectF(3f, 3f, sizePx - 3f, sizePx - 3f)
        val corner = 22f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = bgFill
        }
        canvas.drawRoundRect(rect, corner, corner, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = applyAlpha(strokeColor, 0.55f)
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.29f

        val hexPath = Path().apply {
            for (i in 0..5) {
                val angle = (-90.0 + i * 60.0) * PI / 180.0
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            strokeJoin = Paint.Join.MITER
            color = strokeColor
        }
        canvas.drawPath(hexPath, hexPaint)

        val chevW = radius * 0.46f
        val chevH = radius * 0.34f
        val chevPath = Path().apply {
            moveTo(cx - chevW, cy + chevH * 0.45f)
            lineTo(cx, cy - chevH * 0.65f)
            lineTo(cx + chevW, cy + chevH * 0.45f)
        }
        val chevPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            strokeCap = Paint.Cap.SQUARE
            strokeJoin = Paint.Join.MITER
            color = coreColor
        }
        canvas.drawPath(chevPath, chevPaint)

        val baseDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            strokeCap = Paint.Cap.SQUARE
            color = applyAlpha(strokeColor, 0.7f)
        }
        canvas.drawLine(
            cx - chevW * 0.55f,
            cy + chevH * 0.9f,
            cx + chevW * 0.55f,
            cy + chevH * 0.9f,
            baseDashPaint
        )

        return bmp
    }

    /**
     * Draws an anti-aliased pill progress bar (~38 KB bitmap, well below RemoteViews memory limits).
     */
    private fun createProgressBarBitmap(
        fraction: Float,
        isDark: Boolean,
        fillColor: Int,
        accentGlowColor: Int
    ): Bitmap {
        val widthPx = 480
        val heightPx = 20
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = heightPx / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) 0xFF232836.toInt() else 0xFFDADEE6.toInt()
        }
        val trackRect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat()).coerceAtMost(widthPx.toFloat())
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            val fillRect = RectF(0f, 0f, fillWidth, heightPx.toFloat())
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)

            // Crisp top-edge subtle highlight matching glass progression bar style
            val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = applyAlpha(accentGlowColor, 0.35f)
            }
            val highlightRect = RectF(2f, 2f, (fillWidth - 2f).coerceAtLeast(radius), heightPx * 0.38f)
            canvas.drawRoundRect(highlightRect, radius, radius, highlightPaint)
        }

        return bmp
    }

    private fun applyAlpha(color: Int, factor: Float): Int {
        val origAlpha = (color ushr 24) and 0xFF
        val newAlpha = (origAlpha * factor).roundToInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (newAlpha shl 24)
    }
}
