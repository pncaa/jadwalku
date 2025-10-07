package com.example.jadwalku

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.jadwalku.data.AppDatabase
import java.text.SimpleDateFormat
import java.util.*

class ScedulyWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent?): RemoteViewsFactory {
        return WidgetRemoteViewsFactory(applicationContext)
    }
}

class WidgetRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var list = mutableListOf<com.example.jadwalku.data.entity.Jadwal>()
    private val db = AppDatabase.getInstance(context)

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val calendar = Calendar.getInstance()
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val hari = SimpleDateFormat("EEEE", Locale("id", "ID")).format(calendar.time)
        list.clear()
        list.addAll(db.jadwalDao().getJadwalByHari(hari)
            .filter { it.waktumulai != null && it.waktumulai!! >= nowMinutes })
    }

    override fun onDestroy() { list.clear() }
    override fun getCount(): Int = list.size
    override fun getViewAt(position: Int): RemoteViews {
        val item = list[position]
        val rv = RemoteViews(context.packageName, R.layout.widget_item_jadwal)
        val jam = String.format("%02d:%02d - %02d:%02d",
            item.waktumulai?.div(60), item.waktumulai?.rem(60),
            item.waktuselesai?.div(60), item.waktuselesai?.rem(60))
        rv.setTextViewText(R.id.tv_jam, jam)
        rv.setTextViewText(R.id.tv_matkul, item.namajadwal)
        rv.setTextViewText(R.id.tv_ruangan, item.ruangan)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}

