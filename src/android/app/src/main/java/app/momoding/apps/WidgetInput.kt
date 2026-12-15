package app.momoding.apps

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.text.InputFilter
import android.view.WindowManager
import android.widget.EditText

class WidgetInput : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = MoApps.get(this, intent.getStringExtra(AppWidget.EXTRA_NAME).orEmpty()) ?: return finish()
        val key = intent.getStringExtra(AppWidget.EXTRA_TAP) ?: return finish()
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val field = EditText(this).apply {
            hint = intent.getStringExtra("hint")
            filters = arrayOf(InputFilter.LengthFilter(500))
            requestFocus()
        }
        val margin = (20 * resources.displayMetrics.density).toInt()
        val dialog = AlertDialog.Builder(this)
            .setTitle(app.title)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val text = field.text.toString().trim()
                if (text.isNotEmpty()) WidgetWork.tap(this, app, id, key, intent.getBooleanExtra("dark", false),
                    intent.getLongExtra("version", 0), text)
            }
            .setOnDismissListener { finish() }
            .create()
        dialog.setView(field, margin, margin / 2, margin, 0)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        dialog.show()
    }
}
