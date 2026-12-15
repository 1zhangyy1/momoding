package app.momoding.apps

import android.content.Context
import android.graphics.Color
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.openminis.app.R
import org.json.JSONObject

internal object WidgetLive {
    val extract = """
        (() => {
          const views = []
          for (const selector of ['[data-widget-list]', 'time[data-widget-timer]']) {
            const element = document.querySelector(selector)
            if (!element || element.querySelector('a, button, input, [onclick], [role=button]')) continue
            const rect = element.getBoundingClientRect(), style = getComputedStyle(element)
            if (rect.width < 1 || rect.height < 1 || rect.right > innerWidth + 1 || rect.bottom > innerHeight + 1 ||
                rect.left < 0 || rect.top < 0 || style.visibility !== 'visible') continue
            const color = style.color.match(/^rgb\((\d+), (\d+), (\d+)\)$/)
            if (!color) continue
            const view = {x:rect.left, y:rect.top, w:rect.width, h:rect.height, size:parseFloat(style.fontSize),
                          color:(color[1]<<16) | (color[2]<<8) | Number(color[3])}
            if (element.hasAttribute('data-widget-list')) {
              view.rows = Array.from(element.children).map(row => row.innerText.trim().slice(0,300)).filter(Boolean).slice(0,50)
              if (!view.rows.length) continue
            } else {
              view.at = Date.parse(element.dateTime)
              if (!Number.isFinite(view.at)) continue
              view.down = element.dataset.widgetTimer === 'down'
            }
            element.style.visibility = 'hidden'
            views.push(view)
          }
          return views
        })()
    """.trimIndent()

    @RequiresApi(31)
    fun view(context: Context, item: JSONObject): RemoteViews {
        val rows = item.optJSONArray("rows")
        val color = item.getInt("color") or Color.BLACK
        val size = item.getDouble("size").toFloat()
        val packageName = context.packageName
        if (rows != null) {
            val items = RemoteViews.RemoteCollectionItems.Builder()
            for (index in 0 until rows.length()) {
                items.addItem(index.toLong(), RemoteViews(packageName, R.layout.momoding_widget_row).apply {
                    setTextViewText(R.id.mo_live_row, rows.getString(index))
                    setTextColor(R.id.mo_live_row, color)
                    setTextViewTextSize(R.id.mo_live_row, TypedValue.COMPLEX_UNIT_DIP, size)
                })
            }
            return RemoteViews(packageName, R.layout.momoding_widget_list).apply {
                position(R.id.mo_live_list, item)
                setRemoteAdapter(R.id.mo_live_list, items.build())
            }
        }
        return RemoteViews(packageName, R.layout.momoding_widget_timer).apply {
            position(R.id.mo_live_timer, item)
            setTextColor(R.id.mo_live_timer, color)
            setTextViewTextSize(R.id.mo_live_timer, TypedValue.COMPLEX_UNIT_DIP, size)
            val base = SystemClock.elapsedRealtime() + item.getLong("at") - System.currentTimeMillis()
            setChronometerCountDown(R.id.mo_live_timer, item.getBoolean("down"))
            setChronometer(R.id.mo_live_timer, base, null, true)
        }
    }

    @RequiresApi(31)
    fun RemoteViews.position(id: Int, item: JSONObject) {
        val dp = TypedValue.COMPLEX_UNIT_DIP
        setViewLayoutMargin(id, RemoteViews.MARGIN_LEFT, item.getDouble("x").toFloat(), dp)
        setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, item.getDouble("y").toFloat(), dp)
        setViewLayoutWidth(id, item.getDouble("w").toFloat(), dp)
        setViewLayoutHeight(id, item.getDouble("h").toFloat(), dp)
    }
}
