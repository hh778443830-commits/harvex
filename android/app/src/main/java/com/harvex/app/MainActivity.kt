package com.harvex.app

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = HarvexDb.get(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF111111))) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.safeDrawingPadding()) { App(db) }
                    }
                }
            }
        }
    }
}

@Composable
fun App(db: HarvexDb) {
    // Pair يميز بين "جار التحميل" و"لا توجد مؤسسة"
    val flow = remember { db.dao().organization().map { true to it } }
    val state by flow.collectAsState(false to null)
    var screen by rememberSaveable { mutableStateOf("home") }
    val (loaded, org) = state
    BackHandler(screen != "home") { screen = "home" }
    when {
        !loaded -> CircularProgressIndicator()
        org == null -> Setup(db, null) {}
        screen == "settings" -> Setup(db, org) { screen = "home" }
        screen == "accounts" -> Accounts(db) { screen = "home" }
        else -> Page("هارفكس للمحاسبة") {
            Logo(org.logoPath)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(org.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${org.activity} • ${org.currency}")
                }
            }
            Big("دليل الحسابات") { screen = "accounts" }
            Big("إعدادات المؤسسة") { screen = "settings" }
            Text("تصميم وبرمجة: حارث الجعشني", fontSize = 12.sp)
        }
    }
}

@Composable
fun Page(title: String, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        content()
    }

@Composable
fun Big(text: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().height(56.dp)) { Text(text, fontSize = 18.sp) }

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true)

@Composable
fun Choice(label: String, value: String, options: List<String>, enabled: Boolean = true, pick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth(), enabled = enabled) { Text("$label: $value") }
        DropdownMenu(open, { open = false }) {
            options.forEach { DropdownMenuItem({ Text(it) }, { pick(it); open = false }) }
        }
    }
}

@Composable
fun Logo(path: String?) {
    val image = remember(path) { path?.let { BitmapFactory.decodeFile(it) }?.asImageBitmap() }
    image?.let { Image(it, "شعار المؤسسة", Modifier.size(96.dp)) }
}

@Composable
fun Setup(db: HarvexDb, old: Organization?, done: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(old?.name ?: "") }
    var activity by rememberSaveable { mutableStateOf(old?.activity ?: ACTIVITIES[0]) }
    var currency by rememberSaveable { mutableStateOf(old?.currency ?: CURRENCIES[0]) }
    var owner by rememberSaveable { mutableStateOf(old?.owner ?: "") }
    var phone by rememberSaveable { mutableStateOf(old?.phone ?: "") }
    var tax by rememberSaveable { mutableStateOf(old?.taxPercent?.toString() ?: "") }
    var discount by rememberSaveable { mutableStateOf(old?.discountPercent?.toString() ?: "") }
    var logo by rememberSaveable { mutableStateOf(old?.logoPath) }
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val file = File(context.filesDir, "logo_${System.currentTimeMillis()}")
            context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            logo = file.path
        }.onFailure { error = "تعذر قراءة الشعار" }
    }
    Page(if (old == null) "إعداد المؤسسة" else "إعدادات المؤسسة") {
        Field("اسم المؤسسة", name) { name = it }
        Logo(logo)
        OutlinedButton({ picker.launch("image/*") }, Modifier.fillMaxWidth()) { Text("اختيار الشعار") }
        Choice("النشاط", activity, ACTIVITIES) { activity = it }
        Choice("العملة الأساسية", currency, CURRENCIES, enabled = old == null) { currency = it }
        Field("اسم المالك", owner) { owner = it }
        Field("هاتف المالك", phone) { phone = it }
        Field("نسبة الضريبة %", tax) { tax = it }
        Field("نسبة الخصم الافتراضية %", discount) { discount = it }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Big("حفظ") {
            val t = parsePercent(tax)
            val d = parsePercent(discount)
            if (name.isBlank() || owner.isBlank()) error = "اسم المؤسسة والمالك مطلوبان"
            else if (t == null || d == null) error = "النسبة يجب أن تكون بين 0 و100"
            else scope.launch {
                val org = Organization(1, name.trim(), activity, currency, owner.trim(), phone.trim(), logo, t, d)
                if (old == null) db.setup(org) else db.dao().save(org)
                done()
            }
        }
        if (old != null) TextButton(done) { Text("رجوع") }
    }
}

@Composable
fun Accounts(db: HarvexDb, back: () -> Unit) {
    val flow = remember { db.dao().accounts() }
    val list by flow.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(AccountType.ASSET) }
    var error by remember { mutableStateOf("") }
    Page("دليل الحسابات") {
        TextButton(back) { Text("رجوع") }
        Field("رمز الحساب", code) { code = it }
        Field("اسم الحساب", name) { name = it }
        Choice("النوع", type.label, AccountType.entries.map { it.label }) { l -> type = AccountType.entries.first { it.label == l } }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Big("إضافة حساب") {
            val c = latinDigits(code.trim())
            if (c.isEmpty() || name.isBlank()) error = "الرمز والاسم مطلوبان"
            else scope.launch {
                if (db.dao().add(Account(code = c, name = name.trim(), type = type)) == -1L) error = "الرمز مستخدم مسبقاً"
                else { code = ""; name = ""; error = "" }
            }
        }
        list.forEach {
            Card(Modifier.fillMaxWidth()) {
                Text("${it.code}  ${it.name} — ${it.type.label}", Modifier.padding(12.dp))
            }
        }
    }
}
