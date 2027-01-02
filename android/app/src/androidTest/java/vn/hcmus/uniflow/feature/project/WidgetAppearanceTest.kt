package vn.hcmus.uniflow.feature.project

import android.graphics.drawable.ColorDrawable
import android.content.Intent
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.WidgetTheme
import vn.hcmus.uniflow.feature.project.widget.WidgetRow
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget
import vn.hcmus.uniflow.feature.project.widget.appearance
import vn.hcmus.uniflow.feature.project.widget.projectWidgetColors
import vn.hcmus.uniflow.feature.project.widget.views

@RunWith(AndroidJUnit4::class)
class WidgetAppearanceTest {
    @Test fun widgetTaskTargetRequiresTheWidgetActionAndValidDocumentIds() {
        val target = WidgetTaskTarget("tester", "project-1", "task-1")
        assertEquals(target, WidgetTaskTarget.fromIntent(Intent(WidgetTaskTarget.ACTION).putExtras(target.extras())))
        assertNull(WidgetTaskTarget.fromIntent(Intent().putExtras(target.extras())))
        assertNull(WidgetTaskTarget.fromIntent(Intent(WidgetTaskTarget.ACTION).putExtras(target.copy(taskId = "x/y").extras())))
    }

    @Test fun taskRowsInflateInEachThemeWithTheSameProjectAccent() {
        val test = InstrumentationRegistry.getInstrumentation()
        val context = test.targetContext
        val accent = projectWidgetColors.first()
        test.runOnMainSync {
            WidgetTheme.entries.forEach { theme ->
                val appearance = theme.appearance()
                val task = WidgetRow("Sprint notes", "12/21", accent).views(context, appearance)
                    .apply(context, FrameLayout(context))
                val heading = WidgetRow("Sprint", "", accent, heading = true).views(context, appearance)
                    .apply(context, FrameLayout(context))
                assertEquals(accent, (task.findViewById<View>(R.id.widget_row_accent).background as ColorDrawable).color)
                assertEquals(accent, (heading.findViewById<View>(R.id.widget_row_accent).background as ColorDrawable).color)
                assertEquals(appearance.text, task.findViewById<TextView>(R.id.widget_row_title).currentTextColor)
                assertEquals("12/21", task.findViewById<TextView>(R.id.widget_row_detail).text.toString())
                assertEquals(View.GONE, heading.findViewById<View>(R.id.widget_row_detail).visibility)
            }
        }
    }
}
