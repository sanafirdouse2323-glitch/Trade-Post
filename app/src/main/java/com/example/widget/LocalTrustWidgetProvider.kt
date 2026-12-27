package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

data class LocalTrustWidgetSnapshot(
    val savedCount: Int,
    val unreadCount: Int,
    val areaLabel: String
)

/**
 * Zero-dependency home-screen AppWidget showing lightweight LocalTrust counts
 * persisted in SharedPreferences (never blocks the main thread with Room I/O)
 * and one-tap deep-link shortcuts into Post, Inbox, and Browse.
 */
class LocalTrustWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = readSnapshot(context)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context, snapshot))
        }
    }

    companion object {
        private const val PREFS_NAME = "localtrust_widget_snapshot"
        private const val KEY_SAVED_COUNT = "saved_count"
        private const val KEY_UNREAD_COUNT = "unread_count"
        private const val KEY_AREA_LABEL = "area_label"

        private const val REQ_ROOT = 100
        private const val REQ_POST = 101
        private const val REQ_INBOX = 102
        private const val REQ_BROWSE = 103

        fun saveSnapshot(
            context: Context,
            savedCount: Int,
            unreadCount: Int,
            areaLabel: String
        ) {
            val safeSaved = savedCount.coerceAtLeast(0)
            val safeUnread = unreadCount.coerceAtLeast(0)
            val safeArea = areaLabel.trim().take(32)
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_SAVED_COUNT, safeSaved)
                .putInt(KEY_UNREAD_COUNT, safeUnread)
                .putString(KEY_AREA_LABEL, safeArea)
                .apply()
        }

        fun readSnapshot(context: Context): LocalTrustWidgetSnapshot {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return LocalTrustWidgetSnapshot(
                savedCount = prefs.getInt(KEY_SAVED_COUNT, 0).coerceAtLeast(0),
                unreadCount = prefs.getInt(KEY_UNREAD_COUNT, 0).coerceAtLeast(0),
                areaLabel = prefs.getString(KEY_AREA_LABEL, "").orEmpty()
            )
        }

        fun updateSnapshot(
            context: Context,
            savedCount: Int,
            unreadCount: Int,
            areaLabel: String
        ) {
            val normalized = LocalTrustWidgetSnapshot(
                savedCount = savedCount.coerceAtLeast(0),
                unreadCount = unreadCount.coerceAtLeast(0),
                areaLabel = areaLabel.trim().take(32)
            )
            if (readSnapshot(context) == normalized) return
            saveSnapshot(context, normalized.savedCount, normalized.unreadCount, normalized.areaLabel)
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, LocalTrustWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = buildRemoteViews(appContext, normalized)
                ids.forEach { id -> manager.updateAppWidget(id, views) }
            }
        }

        internal fun buildRemoteViews(
            context: Context,
            snapshot: LocalTrustWidgetSnapshot
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_localtrust)
            views.setTextViewText(R.id.widget_saved_count, snapshot.savedCount.toString())
            views.setTextViewText(R.id.widget_unread_count, snapshot.unreadCount.toString())
            views.setTextViewText(
                R.id.widget_area_badge,
                snapshot.areaLabel.ifBlank { context.getString(R.string.nav_discover) }
            )

            views.setOnClickPendingIntent(
                R.id.widget_root,
                launchMainPendingIntent(context, REQ_ROOT, null)
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_post,
                launchMainPendingIntent(context, REQ_POST, "localtrust://shortcut/post")
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_inbox,
                launchMainPendingIntent(context, REQ_INBOX, "localtrust://shortcut/messages")
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_browse,
                launchMainPendingIntent(context, REQ_BROWSE, null)
            )
            return views
        }

        private fun launchMainPendingIntent(
            context: Context,
            requestCode: Int,
            deepLinkUri: String?
        ): PendingIntent {
            val intent = if (deepLinkUri != null) {
                Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri), context, MainActivity::class.java)
            } else {
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
            }.apply {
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
    }
}
