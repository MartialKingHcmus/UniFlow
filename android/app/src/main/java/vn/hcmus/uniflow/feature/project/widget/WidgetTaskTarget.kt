package vn.hcmus.uniflow.feature.project.widget

import android.content.Intent
import android.os.Bundle

data class WidgetTaskTarget(val uid: String, val projectId: String, val taskId: String) {
    internal fun extras() = Bundle().apply {
        putString(UID, uid)
        putString(PROJECT, projectId)
        putString(TASK, taskId)
    }

    companion object {
        internal const val ACTION = "vn.hcmus.uniflow.project.OPEN_WIDGET_TASK"
        private const val UID = "widget-task-uid"
        private const val PROJECT = "widget-task-project"
        private const val TASK = "widget-task-id"
        private val documentId = Regex("[A-Za-z0-9_-]{1,128}")

        internal fun fromIntent(intent: Intent) = if (intent.action == ACTION) fromExtras(intent.extras) else null

        internal fun fromExtras(extras: Bundle?): WidgetTaskTarget? {
            val uid = extras?.getString(UID)?.takeIf { it.isNotBlank() && it.length <= 128 } ?: return null
            val project = extras.getString(PROJECT)?.takeIf(documentId::matches) ?: return null
            val task = extras.getString(TASK)?.takeIf(documentId::matches) ?: return null
            return WidgetTaskTarget(uid, project, task)
        }
    }
}
