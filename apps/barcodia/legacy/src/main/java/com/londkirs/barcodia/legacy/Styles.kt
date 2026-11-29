package com.londkirs.barcodia.legacy

import android.app.*
import android.content.*
import android.graphics.Color
import android.widget.*
import com.londkirs.barcodia.core.*

object Styles {
    private fun store(c:Context)=c.getSharedPreferences("barcode-styles",Context.MODE_PRIVATE)
    fun get(c:Context,id:Long):BarcodeStyle {
        val s=store(c); val p="$id/"
        return BarcodeStyle(s.getInt(p+"fg",Color.BLACK),s.getInt(p+"bg",Color.WHITE),
            s.getInt(p+"margin",4),EcLevel.valueOf(s.getString(p+"ec","M") ?: "M"),
            s.getBoolean(p+"text",true),s.getString(p+"caption","").orEmpty(),s.getBoolean(p+"round",false))
    }
    fun put(c:Context,id:Long,v:BarcodeStyle) {
        val p="$id/"
        store(c).edit().putInt(p+"fg",v.foreground).putInt(p+"bg",v.background).putInt(p+"margin",v.margin)
            .putString(p+"ec",v.ecLevel.name).putBoolean(p+"text",v.showText)
            .putString(p+"caption",v.caption).putBoolean(p+"round",v.roundedModules).apply()
    }
    fun remove(c:Context,id:Long) {
        val edit=store(c).edit()
        for(k in listOf("fg","bg","margin","ec","text","caption","round")) edit.remove("$id/$k")
        edit.apply()
    }
    fun edit(a:Activity,style:BarcodeStyle,done:(BarcodeStyle)->Unit) {
        val form=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        fun field(name:String,value:String)=EditText(a).also {
            form.addView(TextView(a).apply { text=name }); it.setSingleLine(); it.setText(value); form.addView(it)
        }
        fun hex(n:Int)=String.format(java.util.Locale.US,"#%06X",n and 0xffffff)
        val fg=field("צבע הברקוד",hex(style.foreground)); val bg=field("צבע הרקע",hex(style.background))
        val caption=field("כיתוב מתחת לברקוד",style.caption)
        val margin=field("רוחב השוליים ביחידות ברקוד",style.margin.toString()); margin.inputType=2
        form.addView(TextView(a).apply { text="תיקון שגיאות" })
        val ec=Spinner(a); ec.adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,EcLevel.values().map { it.label }); ec.setSelection(style.ecLevel.ordinal); form.addView(ec)
        val round=CheckBox(a).apply { text="נקודות מעוגלות"; isChecked=style.roundedModules }; form.addView(round)
        val show=CheckBox(a).apply { text="הצגת המספר מתחת לברקוד קווי"; isChecked=style.showText }; form.addView(show)
        val dialog=AlertDialog.Builder(a).setTitle("עיצוב הברקוד").setView(ScrollView(a).apply { addView(form) })
            .setPositiveButton("החל",null).setNegativeButton("ביטול",null).create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val front=runCatching { Color.parseColor(fg.text.toString()) }.getOrNull()
            val back=runCatching { Color.parseColor(bg.text.toString()) }.getOrNull()
            val pad=margin.text.toString().toIntOrNull()
            if(front==null || back==null || Color.alpha(front)!=255 || Color.alpha(back)!=255 || pad==null || pad !in 1..16 || BarcodeGenerator.contrastRatio(front,back)<4.5) {
                Toast.makeText(a,"בחרו צבעים אטומים עם ניגודיות גבוהה ושוליים בין 1 ל־16",Toast.LENGTH_LONG).show()
            } else {
                done(BarcodeStyle(front,back,pad,EcLevel.values()[ec.selectedItemPosition],show.isChecked,caption.text.toString(),round.isChecked))
                dialog.dismiss()
            }
        }
    }
}
