package com.londkirs.barcodia.legacy

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.Camera
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.Result
import com.google.zxing.client.result.*
import com.londkirs.barcodia.core.*
import com.londkirs.barcodia.model.BarcodeType
import java.util.Calendar
import java.util.concurrent.Executors

@Suppress("DEPRECATION")
class LegacyActivity: Activity() {
    private lateinit var body: LinearLayout
    private lateinit var records: Records
    private var preview: Preview? = null
    private var page = "home"
    private var cameraId = 0
    private var batch = false
    private val collected = linkedMapOf<String,Long>()
    private val worker = Executors.newSingleThreadExecutor()
    private var generation = 0
    private var resumed = false
    private var current: Entry? = null
    private var primary: (() -> Unit)? = null
    private var savePending: Bitmap? = null
    private var displayCode: (() -> Unit)? = null
    private val prefs by lazy { getSharedPreferences("options", MODE_PRIVATE) }

    override fun onCreate(state: Bundle?) {
        if(prefs.getBoolean("night",false)) setTheme(android.R.style.Theme_Holo)
        super.onCreate(state)
        records = Records(this)
        cameraId = state?.getInt("camera") ?: 0
        val keys = state?.getStringArrayList("batchKeys").orEmpty()
        val ids = state?.getLongArray("batchIds")
        if (ids != null) keys.forEachIndexed { i,k -> if(i < ids.size) collected[k] = ids[i] }
        batch = state?.getBoolean("batch") ?: false
        home()
        if (state != null) {
            when (state.getString("page")) {
                "scan" -> scan()
                "history" -> history()
                "settings" -> settings()
                "result" -> records.get(state.getLong("entry"))?.let { result(it) }
                "draft" -> draft(ContentTemplate.valueOf(state.getString("template") ?: "TEXT"),
                    state.getBundle("fields")?.let { b -> b.keySet().associateWith { b.getString(it).orEmpty() } }.orEmpty())
            }
        } else if(intent.action?.startsWith("com.londkirs.barcodia.legacy.")==true) {
            when(intent.action!!.substringAfterLast('.')) {
                "scan" -> scan(); "create" -> create(); "history" -> history()
                "favorite" -> records.entries("",true,1).firstOrNull()?.let { result(it) } ?: history("",true)
            }
        } else if (intent.action == Intent.ACTION_SEND) {
            if (intent.type?.startsWith("image/") == true) intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { image(it) }
            else intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.let { draft(ContentTemplate.TEXT, mapOf("text" to it.toString())) }
        } else when(prefs.getInt("start",0)) { 1 -> scan(); 2 -> create(); 3 -> history() }
    }
    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("page",page); out.putInt("camera",cameraId); out.putBoolean("batch",batch)
        out.putStringArrayList("batchKeys",ArrayList(collected.keys)); out.putLongArray("batchIds",collected.values.toLongArray())
        current?.let { out.putLong("entry",it.id) }
        if (page == "draft") {
            out.putString("template",template.name)
            out.putBundle("fields",Bundle().apply { fields.forEach { (k,v) -> putString(k,v()) } })
        }
    }
    private fun dp(n: Int) = (resources.displayMetrics.density*n+0.5f).toInt()
    private fun screen(name: String, heading: String, scroll: Boolean = true) {
        generation++
        primary=null; displayCode=null; savePending=null
        preview?.close(); preview = null
        page = name; title = heading
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8),dp(4),dp(8),dp(6)); gravity = Gravity.RIGHT
            if (Build.VERSION.SDK_INT >= 17) layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        setContentView(if (scroll) ScrollView(this).apply { addView(body) } else body)
    }
    private fun label(s: String) = TextView(this).also { it.text = s; it.gravity = Gravity.RIGHT; body.addView(it) }
    private fun button(s: String, f: ()->Unit) = Button(this).also {
        it.text = s; if(prefs.getBoolean("large",false)) { it.textSize=22f; it.minimumHeight=dp(60) }; it.setOnClickListener { f() }; body.addView(it, -1, -2)
    }
    private fun tell(s: String) = Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun menu(title: String, items: List<String>, pick: (Int)->Unit) {
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()) { _,i -> pick(i) }.show()
    }
    private fun home() {
        screen("home","ברקוד אופליין")
        button("סריקה במצלמה · 1") { scan() }
        button("יצירת ברקוד · 2") { create() }
        button("היסטוריה · 3") { history() }
        button("סריקה מתמונה · 5") { pickImage() }
        button("מדריך ומקשים · 4") { guide() }
        button("הגדרות · 9") { settings() }
    }
    private fun guide() {
        screen("guide","מדריך ומקשים")
        label("1 מצלמה · 2 יצירה · 3 היסטוריה · 4 מדריך · 5 תמונה · 9 הגדרות · 0 עזרה. השתמשו בחיצים לבחירה ובמקש האמצעי לאישור.")
        label("כוונו את המצלמה אל הברקוד כולו והשאירו שוליים בהירים מסביב. לחדות טובה יותר הקישו על התצוגה למיקוד או התרחקו מעט. בסורק: 6 פנס, 7 סריקה רציפה, 8 החלפת מצלמה, * ו־# זום.")
        label("במצב רציף כל קוד שונה נשמר פעם אחת ברשימה. לסריקת צילום מסך בחרו סריקה מתמונה או שתפו תמונה אל האפליקציה.")
        for(type in BarcodeType.values()) button(type.title+" · "+type.hebName) {
            AlertDialog.Builder(this).setTitle(type.title).setMessage(listOf(type.description,type.usage,type.capacity).joinToString("\n\n"))
                .setPositiveButton("סגירה",null).show()
        }
        button("חזרה") { home() }
    }
    private fun settings() {
        screen("settings","הגדרות")
        body.addView(CheckBox(this).apply { text="מצב לילה"; isChecked=prefs.getBoolean("night",false)
            setOnCheckedChangeListener { _,on -> prefs.edit().putBoolean("night",on).apply(); recreate() } })
        button("מסך פתיחה") { menu("מסך פתיחה",listOf("תפריט ראשי","מצלמה","יצירה","היסטוריה")) { n ->
            prefs.edit().putInt("start",n).apply()
        } }
        button("פעולות אוטומטיות לאחר סריקה") {
            val kinds=listOf(ContentKind.PHONE,ContentKind.EMAIL,ContentKind.SMS,ContentKind.CONTACT,ContentKind.EVENT,ContentKind.GEO,ContentKind.WIFI)
            AlertDialog.Builder(this).setTitle("פתיחת הפעולה לאחר סריקה").setMultiChoiceItems(kinds.map { it.label }.toTypedArray(),
                kinds.map { prefs.getBoolean("auto-"+it.name,false) }.toBooleanArray()) { _,i,on -> prefs.edit().putBoolean("auto-"+kinds[i].name,on).apply() }
                .setPositiveButton("סיום",null).show()
        }
        for ((key,name) in listOf("vibrate" to "רטט בזיהוי","sound" to "צליל בזיהוי","large" to "כפתורים מוגדלים")) {
            body.addView(CheckBox(this).apply { text = name; isChecked = prefs.getBoolean(key,key!="large")
                setOnCheckedChangeListener { _,on -> prefs.edit().putBoolean(key,on).apply() } })
        }
        button("חזרה") { home() }
    }
    private fun scan() {
        screen("scan","סריקת ברקוד",false)
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            button("אישור שימוש במצלמה") { requestPermissions(arrayOf(android.Manifest.permission.CAMERA),7) }
            button("סריקה מתמונה") { pickImage() }; return
        }
        if (Camera.getNumberOfCameras() == 0) { label("אין מצלמה זמינה"); button("סריקה מתמונה") { pickImage() }; return }
        val controls = LinearLayout(this)
        val frame = Preview(this,cameraId,{ hit,bytes,w,h ->
            if (!batch || hit.format+"|"+hit.text !in collected) {
                val entry = records.add(hit.text,hit.format,false)
                Photos.camera(this,entry.id,bytes,w,h)
                feedback()
                if (batch) { collected[hit.format+"|"+hit.text] = entry.id; title = "סריקה רציפה · " + collected.size }
                else result(entry,true)
            }
        },{ tell("המצלמה אינה זמינה. אפשר לבחור תמונה מהגלריה.") })
        preview = frame; body.addView(frame,LinearLayout.LayoutParams(-1,0,1f))
        body.addView(controls,-1,-2)
        fun control(name: String, f: ()->Unit) { controls.addView(Button(this).apply { text = name; setOnClickListener { f() } },LinearLayout.LayoutParams(0,-2,1f)) }
        control("פנס"){ if (!frame.torch()) tell("אין פנס זמין") }; control("מצלמה"){ switchCamera() }
        control(if (batch) "סיום" else "רצף"){ toggleBatch() }; control("תמונה"){ pickImage() }
        if (!resumed) { preview?.close(); preview = null }
    }
    private fun switchCamera() { val n = Camera.getNumberOfCameras(); if(n>1) { cameraId=(cameraId+1)%n; scan() } else tell("מצלמה אחת זמינה") }
    private fun toggleBatch() {
        batch = !batch
        if (batch) { collected.clear(); scan(); title="סריקה רציפה" }
        else { val ids = collected.values.toSet(); screen("batch","נסרקו ${ids.size} ברקודים")
            if (ids.isNotEmpty()) button("שיתוף הרשימה כ־CSV") { csv(ids) }
            button("היסטוריה") { history() }; button("חזרה לסורק") { scan() } }
    }
    private fun feedback() {
        if(prefs.getBoolean("vibrate",true)) (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(70)
        if(prefs.getBoolean("sound",true)) (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).playSoundEffect(android.media.AudioManager.FX_KEY_CLICK)
    }
    override fun onResume() { super.onResume(); resumed = true; if(page=="scan" && preview==null) scan() }
    override fun onPause() { resumed=false; preview?.close(); preview=null; super.onPause() }
    override fun onDestroy() { generation++; worker.shutdownNow(); records.close(); super.onDestroy() }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray) {
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==7 && page=="scan") scan()
        if(code==8) {
            val bmp=savePending; savePending=null
            if(results.firstOrNull()==PackageManager.PERMISSION_GRANTED && bmp!=null) saveGallery(bmp)
            else tell("השמירה בגלריה דורשת הרשאת אחסון")
        }
    }
    private fun pickImage(code:Int = 10) {
        try { startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),code) }
        catch (_: ActivityNotFoundException) { tell("אין במכשיר יישום לבחירת תמונות") }
    }
    override fun onActivityResult(request:Int,status:Int,data:Intent?) {
        super.onActivityResult(request,status,data)
        if(status==RESULT_OK && request==10) data?.data?.let { image(it) }
        if(status==RESULT_OK && request==11) data?.data?.let { embed(it) }
    }
    private fun image(uri:Uri) {
        screen("reading","קריאת תמונה"); label("מחפש ברקוד…")
        val token = generation
        worker.execute {
            val hit = runCatching { Codec.fromPhoto(this,uri) }.getOrNull()
            runOnUiThread { if(token==generation) {
                if(hit==null) { home(); tell("לא זוהה ברקוד בתמונה") }
                else {
                    feedback()
                    val e=records.add(hit.text,hit.format,false)
                    Photos.fromUri(this,e.id,uri); result(e,true)
                }
            } }
        }
    }
    private var template = ContentTemplate.TEXT
    private val fields = linkedMapOf<String,()->String>()
    private var imageValue = ""
    private fun create() {
        screen("create","יצירת ברקוד")
        for (t in ContentTemplate.values()) button(t.label) { draft(t) }
    }
    private fun draft(t: ContentTemplate, initial: Map<String,String> = emptyMap()) {
        screen("draft",t.label); template=t; fields.clear(); imageValue=initial["image"].orEmpty()
        val defaults = ContentTemplate.defaults(t) + initial
        for (f in t.fields) {
            val value = defaults[f.key].orEmpty()
            label(f.label)
            when (f.kind) {
                FieldKind.CHOICE -> {
                    val spinner = Spinner(this)
                    spinner.adapter = ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,f.options.map { it.second })
                    spinner.setSelection(f.options.indexOfFirst { it.first==value }.coerceAtLeast(0))
                    body.addView(spinner); fields[f.key] = { f.options[spinner.selectedItemPosition].first }
                }
                FieldKind.SWITCH -> {
                    val box = CheckBox(this); box.isChecked = value=="true"; body.addView(box)
                    fields[f.key] = { box.isChecked.toString() }
                }
                FieldKind.IMAGE -> { button("בחירת תמונה") { pickImage(11) }; fields[f.key] = { imageValue } }
                FieldKind.DATETIME -> {
                    val date = Calendar.getInstance().apply { timeInMillis = value.toLongOrNull() ?: System.currentTimeMillis() }
                    val dateButton = Button(this)
                    fun refresh() { dateButton.text = java.text.DateFormat.getDateTimeInstance().format(date.time) }
                    refresh()
                    dateButton.setOnClickListener { DatePickerDialog(this,{ _,y,m,day ->
                        date.set(y,m,day)
                        TimePickerDialog(this,{ _,h,min -> date.set(Calendar.HOUR_OF_DAY,h); date.set(Calendar.MINUTE,min); refresh() },
                            date.get(Calendar.HOUR_OF_DAY),date.get(Calendar.MINUTE),true).show()
                    },date.get(Calendar.YEAR),date.get(Calendar.MONTH),date.get(Calendar.DAY_OF_MONTH)).show() }
                    body.addView(dateButton); fields[f.key] = { date.timeInMillis.toString() }
                }
                else -> {
                    val input=EditText(this); input.hint=f.hint
                    input.inputType = when(f.kind) {
                        FieldKind.PASSWORD -> 129; FieldKind.EMAIL -> 33; FieldKind.PHONE -> 3
                        FieldKind.URL -> 17; FieldKind.NUMBER -> 2; FieldKind.DECIMAL -> 12290
                        FieldKind.MULTILINE -> 131073; else -> 1
                    }
                    input.setText(value); body.addView(input); fields[f.key] = { input.text.toString() }
                }
            }
        }
        val formats=if(t.matrixOnly) listOf(BarcodeFormat.QR_CODE,BarcodeFormat.AZTEC,BarcodeFormat.PDF_417,BarcodeFormat.DATA_MATRIX) else Codec.writers
        val spinner=Spinner(this); spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,formats.map { it.name })
        body.addView(spinner)
        var style=Styles.get(this,0)
        val previewImage=ImageView(this); previewImage.contentDescription="תצוגה מקדימה"; body.addView(previewImage,-1,dp(140))
        val status=label("")
        fun prepared():Pair<BarcodeType,Prepared> {
            val fmt=formats[spinner.selectedItemPosition.coerceAtLeast(0)]
            val type=BarcodeType.valueOf(fmt.name)
            val payload=ContentBuilder.build(t,fields.mapValues { it.value() })
            return type to (payload.content?.let { BarcodeValidator.prepare(type,it) } ?: Prepared(null,payload.error))
        }
        val refresh=Runnable {
            if(page!="draft" || !previewImage.isShown) return@Runnable
            val (type,payload)=prepared()
            val image=payload.content?.let { runCatching { BarcodeGenerator.render(type,it,style,320) }.getOrNull() }
            previewImage.setImageBitmap(image); status.text=payload.note ?: payload.error.orEmpty()
        }
        fun schedule() { previewImage.removeCallbacks(refresh); previewImage.postDelayed(refresh,250) }
        for(i in 0 until body.childCount) when(val input=body.getChildAt(i)) {
            is EditText -> input.addTextChangedListener(object:android.text.TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { schedule() }
                override fun afterTextChanged(s:android.text.Editable?) {}
            })
            is Spinner -> input.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p:AdapterView<*>?,v:View?,position:Int,id:Long){ schedule() }
                override fun onNothingSelected(p:AdapterView<*>?) {}
            }
            is CheckBox -> input.setOnCheckedChangeListener { _,_ -> schedule() }
        }
        button("עיצוב הברקוד") { Styles.edit(this,style) { style=it; Styles.put(this,0,it); schedule() } }
        schedule()
        button("יצירת ברקוד") {
            val (type,payload)=prepared()
            val text=payload.content
            if(text==null) tell(payload.error ?: "יש לבדוק את השדות") else {
                runCatching { BarcodeGenerator.encode(type,text,style.ecLevel) }.fold(
                    onSuccess={
                        val entry=records.add(text,type.name,true)
                        Styles.put(this,entry.id,style); result(entry)
                    },onFailure={ tell(it.message ?: "לא ניתן ליצור את הברקוד") })
            }
        }
    }
    private fun embed(uri:Uri) {
        val token=generation
        worker.execute {
            val data=runCatching {
                val opt=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                fun read()=contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it,null,opt) }
                read(); require(opt.outWidth>0); opt.inSampleSize=1
                while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>128) opt.inSampleSize*=2
                opt.inJustDecodeBounds=false
                val bitmap = requireNotNull(read())
                try {
                    var value=""
                    for(side in listOf(64,48,32,24)) {
                        val scale = side.toDouble()/maxOf(bitmap.width,bitmap.height)
                        val small=Bitmap.createScaledBitmap(bitmap,(bitmap.width*scale).toInt().coerceAtLeast(1),(bitmap.height*scale).toInt().coerceAtLeast(1),true)
                        val bytes=java.io.ByteArrayOutputStream()
                        small.compress(Bitmap.CompressFormat.JPEG,30,bytes); if(small!==bitmap) small.recycle()
                        value="data:image/jpeg;base64,"+android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
                        if(value.length<=1500) break
                    }
                    require(value.length<=1500); value
                } finally { bitmap.recycle() }
            }.getOrNull()
            runOnUiThread { if(token==generation) { imageValue=data.orEmpty(); tell(if(data==null) "לא ניתן להטמיע תמונה זו" else "התמונה מוכנה") } }
        }
    }
    private fun safeStart(intent: Intent) {
        try { startActivity(intent) } catch (_: ActivityNotFoundException) { tell("אין במכשיר יישום מתאים") }
        catch (_: SecurityException) { tell("המכשיר חסם את הפעולה") }
    }
    private fun share(text: String) = safeStart(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"שיתוף"))
    private fun sendFile(uri: Uri) {
        val intent=Intent(Intent.ACTION_SEND).setType(contentResolver.getType(uri)).putExtra(Intent.EXTRA_STREAM,uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if(Build.VERSION.SDK_INT>=16) intent.clipData=android.content.ClipData.newRawUri("barcode",uri)
        else packageManager.queryIntentActivities(intent,0).forEach { grantUriPermission(it.activityInfo.packageName,uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        safeStart(Intent.createChooser(intent,"שיתוף"))
    }
    private fun csv(ids: Set<Long>?) {
        runCatching { ExportProvider.create(this,"csv") { stream -> stream.bufferedWriter(Charsets.UTF_8).also { records.export(it,ids); it.flush() } } }
            .onSuccess { sendFile(it) }.onFailure { tell("ייצוא הרשימה נכשל") }
    }
    private fun copy(s: String) {
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("ברקוד",s)); tell("הועתק")
    }
    private fun result(e: Entry, afterScan:Boolean=false) {
        screen("result","פרטי הברקוד"); current=e
        val format = runCatching { BarcodeFormat.valueOf(e.format) }.getOrNull()
        val type=BarcodeType.byName(e.format)
        val style=Styles.get(this,e.id)
        val bmp=type?.let { runCatching { BarcodeGenerator.render(it,e.text,style,640) }.getOrNull() }
        if(bmp!=null && type!=null) {
            val img=ImageView(this); img.contentDescription="תצוגת ברקוד"; img.setImageBitmap(bmp); body.addView(img,-1,dp(155))
            button("עיצוב הברקוד") { Styles.edit(this,style) { Styles.put(this,e.id,it); FavoriteWidget.refresh(this); result(e) } }
            displayCode={ full(bmp) }; button("מסך מלא") { full(bmp) }
            button("שמירה בגלריה") { saveGallery(bmp) }
            if(Build.VERSION.SDK_INT>=19) button("הדפסה") { KitKatPrint.print(this,bmp) }
            button("שיתוף הברקוד כקובץ") { menu("סוג קובץ",listOf("תמונה PNG","קובץ SVG","קובץ PDF")) { i ->
                val ext=listOf("png","svg","pdf")[i]
                runCatching { ExportProvider.create(this,ext) { out ->
                    when(i) { 0 -> check(bmp.compress(Bitmap.CompressFormat.PNG,100,out))
                        1 -> out.write(BarcodeGenerator.toSvg(type,e.text,style).toByteArray(Charsets.UTF_8)); else -> Exports.pdf(bmp,out) }
                } }.onSuccess { sendFile(it) }.onFailure { tell("יצירת הקובץ נכשלה") }
            } }
        }
        Photos.get(this,e.id)?.let { photo ->
            val img=ImageView(this); img.setImageBitmap(photo); img.contentDescription="התמונה שנסרקה"
            img.setOnClickListener { full(photo) }; body.addView(img,-1,dp(100))
        }
        label(e.format); label(e.text).setTextIsSelectable(true)
        val details=ContentParser.parse(e.text,type ?: BarcodeType.QR_CODE)
        label(details.kind.label+" · "+details.headline)
        details.fields.forEach { (name,value) -> label(name+" — "+value) }
        if(details.kind==ContentKind.IMAGE) ContentParser.embeddedImage(e.text)?.let { bytes ->
            val opt=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
            android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,opt)
            if(opt.outWidth in 1..512 && opt.outHeight in 1..512) {
                val picture=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)
                if(picture!=null) body.addView(ImageView(this).apply { setImageBitmap(picture) },-1,dp(140))
            }
        }
        val parsed=ResultParser.parseResult(Result(e.text,null,null,format ?: BarcodeFormat.QR_CODE))
        val action=when(parsed) {
            is URIParsedResult -> Uri.parse(parsed.uri).takeIf { it.scheme?.lowercase() in listOf("https","http") }?.let { Intent(Intent.ACTION_VIEW,it) }
            is TelParsedResult -> Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",parsed.number,null))
            is SMSParsedResult -> Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",parsed.numbers.firstOrNull().orEmpty(),null)).putExtra("sms_body",parsed.body)
            is EmailAddressParsedResult -> Intent(Intent.ACTION_SENDTO,Uri.fromParts("mailto",parsed.tos?.firstOrNull().orEmpty(),null)).putExtra(Intent.EXTRA_SUBJECT,parsed.subject).putExtra(Intent.EXTRA_TEXT,parsed.body)
            is GeoParsedResult -> Intent(Intent.ACTION_VIEW,Uri.parse(parsed.geoURI))
            is AddressBookParsedResult -> Intent(Intent.ACTION_INSERT,android.provider.ContactsContract.Contacts.CONTENT_URI)
                .putExtra("name",parsed.names?.firstOrNull()).putExtra("phone",parsed.phoneNumbers?.firstOrNull()).putExtra("email",parsed.emails?.firstOrNull())
            is CalendarParsedResult -> Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
                .putExtra("title",parsed.summary).putExtra("beginTime",parsed.startTimestamp).putExtra("endTime",parsed.endTimestamp)
            else -> null
        }
        if(action!=null) {
            primary={ safeStart(action) }
            button("פתיחה ביישום מתאים") { primary?.invoke() }
        }
        if(parsed is WifiParsedResult) {
            button("העתקת סיסמת Wi-Fi") { copy(parsed.password.orEmpty()) }
            primary={ LegacyWifi.open(this,parsed) }
            button("התחברות לרשת Wi-Fi") { primary?.invoke() }
        }
        for(action in details.actions) when(action) {
            is ContentAction.CopyValue -> button(action.label) { copy(action.value) }
            is ContentAction.WebSearch -> button(action.label) { safeStart(Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY,action.query)) }
            else -> Unit
        }
        if(afterScan) {
            if(Build.VERSION.SDK_INT>=16) body.announceForAccessibility("נסרק "+details.kind.label)
            if(prefs.getBoolean("auto-"+details.kind.name,false)) primary?.invoke()
        }
        button("העתקה") { copy(e.text) }; button("שיתוף טקסט") { share(e.text) }
        button(if(e.fav) "הסרה ממועדפים" else "הוספה למועדפים") { val v=e.copy(fav=!e.fav); records.update(v); FavoriteWidget.refresh(this); result(v) }
        button("הערה "+e.note) { val input=EditText(this); input.setText(e.note)
            AlertDialog.Builder(this).setTitle("הערה").setView(input).setPositiveButton("שמירה") { _,_ ->
                val v=e.copy(note=input.text.toString()); records.update(v); FavoriteWidget.refresh(this); result(v)
            }.setNegativeButton("ביטול",null).show() }
        button("מחיקה מההיסטוריה") { AlertDialog.Builder(this).setMessage("למחוק את הברקוד הזה?")
            .setPositiveButton("מחיקה"){ _,_ -> records.remove(e.id); Photos.delete(this,e.id); Styles.remove(this,e.id); FavoriteWidget.refresh(this); history() }.setNegativeButton("ביטול",null).show() }
        button("סריקה נוספת") { scan() }
    }
    private fun saveGallery(bmp:Bitmap) {
        if(Build.VERSION.SDK_INT in 23..28 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=PackageManager.PERMISSION_GRANTED) {
            savePending=bmp; requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE),8); return
        }
        var uri:Uri?=null
        try {
            val values=ContentValues().apply {
                put("_display_name","Barcodia-"+System.currentTimeMillis()+".png"); put("mime_type","image/png")
                if(Build.VERSION.SDK_INT>=29) { put("relative_path","Pictures/Barcodia"); put("is_pending",1) }
                else {
                    val dir=java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),"Barcodia")
                    require(dir.isDirectory || dir.mkdirs())
                    put("_data",java.io.File(dir,getAsString("_display_name")).absolutePath)
                }
            }
            val target=requireNotNull(contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
            uri=target
            requireNotNull(contentResolver.openOutputStream(target)).use { check(bmp.compress(Bitmap.CompressFormat.PNG,100,it)) }
            if(Build.VERSION.SDK_INT>=29) contentResolver.update(target,ContentValues().apply { put("is_pending",0) },null,null)
            tell("הברקוד נשמר בגלריה")
        } catch(_:Exception) {
            uri?.let { runCatching { contentResolver.delete(it,null,null) } }; tell("השמירה בגלריה נכשלה")
        }
    }
    private fun full(bitmap: Bitmap) {
        val image=ImageView(this); image.setBackgroundColor(-1); image.setImageBitmap(bitmap)
        val dialog=Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(image); image.setOnClickListener { dialog.dismiss() }; dialog.show()
        dialog.window?.let { w -> w.attributes=w.attributes.apply { screenBrightness=1f } }
    }
    private fun history(query:String="", fav:Boolean=false, limit:Int=50, source:Int = -1) {
        screen("history","היסטוריית ברקודים")
        val input=EditText(this); input.hint="חיפוש בטקסט ובהערות"; input.setText(query); body.addView(input)
        button("חיפוש") { history(input.text.toString(),fav,source=source) }
        button(if(fav) "כל הברקודים" else "מועדפים בלבד") { history(input.text.toString(),!fav,source=source) }
        button("סינון · "+listOf("הכול","נסרקו","נוצרו")[source+1]) { menu("סוג הרשומות",listOf("הכול","נסרקו","נוצרו")) { history(input.text.toString(),fav,source=it-1) } }
        button("ייצוא כל ההיסטוריה ל־CSV") { csv(null) }
        val rows=records.entries(query,fav,limit+1,source)
        if(rows.isEmpty()) label("אין רשומות להצגה")
        for(e in rows.take(limit)) button((if(e.fav) "★ " else "")+e.text.take(90)) { result(e) }
        if(rows.size>limit) button("הצגת רשומות נוספות") { history(query,fav,limit+50,source) }
    }
    override fun onKeyDown(key:Int,event:KeyEvent): Boolean {
        if(currentFocus is EditText || event.repeatCount>0) return super.onKeyDown(key,event)
        if(page=="scan") when(key) {
            KeyEvent.KEYCODE_6 -> { if(preview?.torch()!=true) tell("אין פנס זמין"); return true }
            KeyEvent.KEYCODE_7 -> { toggleBatch(); return true }
            KeyEvent.KEYCODE_8 -> { switchCamera(); return true }
            KeyEvent.KEYCODE_STAR,KeyEvent.KEYCODE_POUND -> { preview?.zoom(if(key==KeyEvent.KEYCODE_STAR) -1 else 1); return true }
        }
        if(page=="result" && current!=null) when(key) {
            KeyEvent.KEYCODE_1,KeyEvent.KEYCODE_CALL -> { primary?.invoke() ?: copy(current!!.text); return true }
            KeyEvent.KEYCODE_5 -> { displayCode?.invoke(); return true }
            KeyEvent.KEYCODE_2 -> { copy(current!!.text); return true }
            KeyEvent.KEYCODE_3 -> { share(current!!.text); return true }
            KeyEvent.KEYCODE_4 -> { val e=current!!.copy(fav=!current!!.fav); records.update(e); FavoriteWidget.refresh(this); result(e); return true }
        }
        when(key) {
            KeyEvent.KEYCODE_1,KeyEvent.KEYCODE_CAMERA,KeyEvent.KEYCODE_CALL -> scan()
            KeyEvent.KEYCODE_SOFT_RIGHT -> onBackPressed()
            KeyEvent.KEYCODE_2 -> create(); KeyEvent.KEYCODE_3 -> history()
            KeyEvent.KEYCODE_4,KeyEvent.KEYCODE_0,KeyEvent.KEYCODE_MENU,KeyEvent.KEYCODE_SOFT_LEFT -> guide()
            KeyEvent.KEYCODE_5 -> pickImage(); KeyEvent.KEYCODE_9 -> settings()
            else -> return super.onKeyDown(key,event)
        }
        return true
    }
    override fun onBackPressed() {
        when(page) { "home" -> super.onBackPressed(); "draft" -> create(); "result" -> history(); else -> home() }
    }
}
