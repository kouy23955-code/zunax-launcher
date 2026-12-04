package com.zunax.launcher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private class AppEntry(
        val label: String,
        val pkg: String,
        val cn: ComponentName,
        val icon: Drawable
    )

    private val apps = mutableListOf<AppEntry>()
    private lateinit var grid: GridView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reload()
        grid = buildGrid()
        setContentView(grid)
    }

    override fun onResume() {
        super.onResume()
        reload()
        if (::grid.isInitialized) {
            (grid.adapter as AppsAdapter).notifyDataSetChanged()
        }
    }

    private fun reload() {
        val pm = packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val self = packageName
        apps.clear()
        for (info in pm.queryIntentActivities(query, 0)) {
            if (info.activityInfo.packageName == self) continue
            val label = try {
                info.loadLabel(pm).toString()
            } catch (e: Exception) {
                info.activityInfo.packageName
            }
            val icon = try {
                info.activityInfo.loadIcon(pm)
            } catch (e: Exception) {
                pm.defaultActivityIcon
            }
            apps.add(
                AppEntry(
                    label,
                    info.activityInfo.packageName,
                    ComponentName(info.activityInfo.packageName, info.activityInfo.name),
                    icon
                )
            )
        }
        apps.sortBy { it.label.lowercase() }
    }

    private fun buildGrid(): GridView {
        val d = resources.displayMetrics.density
        val pad = (8 * d).toInt()
        return GridView(this).apply {
            numColumns = 4
            setPadding(pad * 2, pad * 4, pad * 2, pad * 4)
            clipToPadding = false
            verticalSpacing = pad * 3
            horizontalSpacing = pad
            adapter = AppsAdapter()
            setOnItemClickListener { _, _, pos, _ -> launch(apps[pos]) }
            setOnItemLongClickListener { _, _, pos, _ ->
                showInfo(apps[pos])
                true
            }
        }
    }

    private fun launch(app: AppEntry) {
        try {
            val i = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            startActivity(i)
        } catch (e: Exception) {
        }
    }

    private fun showInfo(app: AppEntry) {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + app.pkg)
                )
            )
        } catch (e: Exception) {
        }
    }

    private inner class AppsAdapter : BaseAdapter() {
        override fun getCount(): Int = apps.size
        override fun getItem(position: Int): AppEntry = apps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val d = resources.displayMetrics.density
            val app = apps[position]
            val box = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, (16 * d).toInt(), 0, (16 * d).toInt())
            }

            var icon = box.getChildAt(0) as? ImageView
            if (icon == null) {
                icon = ImageView(this@MainActivity)
                icon.layoutParams = LinearLayout.LayoutParams((52 * d).toInt(), (52 * d).toInt())
                box.addView(icon)
            }
            icon.setImageDrawable(app.icon)

            var label = box.getChildAt(1) as? TextView
            if (label == null) {
                label = TextView(this@MainActivity)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.topMargin = (8 * d).toInt()
                label.layoutParams = lp
                label.maxLines = 1
                label.textSize = 12f
                label.typeface = Typeface.DEFAULT_BOLD
                label.setTextColor(Color.WHITE)
                label.setShadowLayer(4f, 0f, 1f, Color.BLACK)
                box.addView(label)
            }
            label.text = app.label
            return box
        }
    }
}
