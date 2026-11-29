package com.londkirs.barcodia.legacy

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.os.Build
import android.widget.RemoteViews
import com.londkirs.barcodia.core.BarcodeGenerator
import com.londkirs.barcodia.model.BarcodeType

private fun action(c:Context,name:String):PendingIntent {
    val flags=PendingIntent.FLAG_UPDATE_CURRENT or (if(Build.VERSION.SDK_INT>=23) PendingIntent.FLAG_IMMUTABLE else 0)
    return PendingIntent.getActivity(c,name.hashCode(),Intent(c,LegacyActivity::class.java)
        .setAction("com.londkirs.barcodia.legacy."+name),flags)
}
class QuickWidget:AppWidgetProvider() {
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray) {
        val view=RemoteViews(c.packageName,R.layout.widget_quick)
        for((id,name) in listOf(R.id.scan to "scan",R.id.create to "create",R.id.history to "history"))
            view.setOnClickPendingIntent(id,action(c,name))
        m.updateAppWidget(ids,view)
    }
}
class FavoriteWidget:AppWidgetProvider() {
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray) {
        if(ids.isEmpty()) return
        val entry=Records(c).let { db -> try { db.entries("",true,1).firstOrNull() } finally { db.close() } }
        val view=RemoteViews(c.packageName,R.layout.widget_favorite)
        val image=entry?.let { e -> runCatching {
            val type=BarcodeType.byName(e.format)?.takeIf { it.canCreate } ?: BarcodeType.QR_CODE
            BarcodeGenerator.render(type,e.text,Styles.get(c,e.id),320)
        }.getOrNull() }
        view.setTextViewText(R.id.favorite_title,if(entry==null) "בחרו ברקוד כמועדף" else entry.note.ifEmpty { entry.format })
        view.setImageViewBitmap(R.id.favorite_code,image)
        view.setOnClickPendingIntent(R.id.open_favorite,action(c,"favorite"))
        m.updateAppWidget(ids,view)
    }
    companion object {
        fun refresh(c:Context) {
            val m=AppWidgetManager.getInstance(c)
            FavoriteWidget().onUpdate(c,m,m.getAppWidgetIds(ComponentName(c,FavoriteWidget::class.java)))
        }
    }
}
