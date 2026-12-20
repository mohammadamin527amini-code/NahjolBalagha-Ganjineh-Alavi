package ir.nahj.ganjine

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

private val ComponentActivity.dataStore by preferencesDataStore(name = "nahj_settings")

data class Passage(
    val id: String,
    val category: String,
    val number: Int,
    val title: String,
    val arabic: String,
    val persian: String
)

private val samplePassages = listOf(
    Passage("khutba_1", "خطبه‌ها", 1, "آفرینش جهان و آفرینش آدم", "الْحَمْدُ لِلَّهِ الَّذِي لَا يَبْلُغُ مِدْحَتَهُ الْقَائِلُونَ، وَلَا يُحْصِي نَعْمَاءَهُ الْعَادُّونَ", "نمونهٔ نمایشی: ستایش مخصوص خدایی است که گویندگان به ستودن او نمی‌رسند و شمارندگان نعمت‌هایش را نمی‌توانند بشمارند."),
    Passage("letter_1", "نامه‌ها", 1, "نامه به مردم کوفه", "مِنْ عَبْدِ اللَّهِ عَلِيِّ بْنِ أَبِي طَالِبٍ أَمِيرِ الْمُؤْمِنِينَ إِلَى أَهْلِ الْكُوفَةِ", "نمونهٔ نمایشی: از بندهٔ خدا، علی بن ابی‌طالب، امیر مؤمنان، به مردم کوفه."),
    Passage("wisdom_1", "حکمت‌ها", 1, "ارزش انسان", "قِيمَةُ كُلِّ امْرِئٍ مَا يُحْسِنُهُ", "نمونهٔ نمایشی: ارزش هر انسانی به چیزی است که آن را نیکو انجام می‌دهد.")
)

private val Ink = Color(0xFF173D32)
private val Gold = Color(0xFFC6A45C)
private val Paper = Color(0xFFF7F4EC)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Ink, secondary = Gold, background = Paper,
                    surface = Color.White, onPrimary = Color.White
                )
            ) {
                NahjApp(
                    readText = { text, language ->
                        if (ttsReady) {
                            val locale = if (language == "ar") Locale("ar") else Locale("fa")
                            tts?.language = locale
                            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nahj_read")
                        }
                    },
                    stopReading = { tts?.stop() }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NahjApp(readText: (String, String) -> Unit, stopReading: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current as ComponentActivity
    val scope = rememberCoroutineScope()
    val key = remember { stringSetPreferencesKey("bookmarks") }
    var bookmarks by remember { mutableStateOf(setOf<String>()) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("همه") }
    var selected by remember { mutableStateOf<Passage?>(null) }
    var showArabic by remember { mutableStateOf(true) }
    var showPersian by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        bookmarks = context.dataStore.data.first()[key] ?: emptySet()
    }

    val categories = listOf("همه", "خطبه‌ها", "نامه‌ها", "حکمت‌ها", "نشان‌شده‌ها")
    val filtered = samplePassages.filter { p ->
        (category == "همه" || (category == "نشان‌شده‌ها" && p.id in bookmarks) || p.category == category) &&
        (query.isBlank() || p.title.contains(query, true) || p.arabic.contains(query, true) || p.persian.contains(query, true))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("نهج‌البلاغه", fontWeight = FontWeight.Bold)
                        Text("گنجینه علوی", style = MaterialTheme.typography.labelSmall, color = Gold)
                    }
                },
                actions = {
                    IconButton(onClick = { showArabic = !showArabic }) {
                        Icon(Icons.Default.Translate, contentDescription = "نمایش متن")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = Color.White, actionIconContentColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Ink) {
                NavigationBarItem(selected = selected == null, onClick = { selected = null; category = "همه" }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("مطالعه") }, colors = navColors())
                NavigationBarItem(selected = category == "نشان‌شده‌ها", onClick = { selected = null; category = "نشان‌شده‌ها" }, icon = { Icon(Icons.Default.Bookmark, null) }, label = { Text("نشان‌ها") }, colors = navColors())
                NavigationBarItem(selected = category == "خطبه‌ها", onClick = { selected = null; category = "خطبه‌ها" }, icon = { Icon(Icons.Default.AutoStories, null) }, label = { Text("بخش‌ها") }, colors = navColors())
            }
        },
        containerColor = Paper
    ) { padding ->
        if (selected == null) {
            Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = Ink), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("چراغی برای اندیشه و زندگی", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("متن عربی، ترجمه و جست‌وجوی موضوعی نهج‌البلاغه", color = Color.White)
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("جست‌وجو در عنوان و متن…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(if (category == "نشان‌شده‌ها") "مطالب نشان‌شده" else "فهرست مطالب", fontWeight = FontWeight.Bold, color = Ink)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(filtered, key = { it.id }) { passage ->
                        Card(
                            onClick = { selected = passage },
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${passage.category} • شماره ${passage.number}", color = Gold, style = MaterialTheme.typography.labelMedium)
                                    Text(passage.title, color = Ink, fontWeight = FontWeight.Bold)
                                    Text(passage.persian, maxLines = 2, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                                }
                                IconButton(onClick = {
                                    val updated = if (passage.id in bookmarks) bookmarks - passage.id else bookmarks + passage.id
                                    bookmarks = updated
                                    scope.launch { context.dataStore.edit { it[key] = updated } }
                                }) {
                                    Icon(if (passage.id in bookmarks) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null, tint = Gold)
                                }
                            }
                        }
                    }
                }
                if (notice.isNotBlank()) Text(notice, color = Ink)
            }
        } else {
            val p = selected!!
            Column(Modifier.padding(padding).fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selected = null; stopReading() }) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                    Text(p.title, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val updated = if (p.id in bookmarks) bookmarks - p.id else bookmarks + p.id
                        bookmarks = updated
                        scope.launch { context.dataStore.edit { it[key] = updated } }
                    }) { Icon(if (p.id in bookmarks) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null, tint = Gold) }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp)) {
                    Text("${p.category} • شماره ${p.number}", color = Gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    if (showArabic) {
                        Text("متن عربی", color = Ink, fontWeight = FontWeight.Bold)
                        Text(p.arabic, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.End, fontSize = 23.sp, lineHeight = 42.sp, color = Ink)
                        OutlinedButton(onClick = { readText(p.arabic, "ar") }) { Icon(Icons.Default.VolumeUp, null); Spacer(Modifier.width(6.dp)); Text("خواندن عربی") }
                    }
                    if (showPersian) {
                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(12.dp))
                        Text("ترجمهٔ فارسی", color = Ink, fontWeight = FontWeight.Bold)
                        Text(p.persian, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.Justify, fontSize = 18.sp, lineHeight = 34.sp)
                        OutlinedButton(onClick = { readText(p.persian, "fa") }) { Icon(Icons.Default.VolumeUp, null); Spacer(Modifier.width(6.dp)); Text("خواندن فارسی") }
                    }
                    Text("توجه: محتوای این نسخه نمونه و نمایشی است؛ ترجمهٔ کامل و فایل صوتی ضبط‌شده هنوز افزوده نشده‌اند.", color = Color(0xFF9A5A24), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 24.dp))
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = stopReading, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Stop, null); Text("توقف خوانش") }
                    Button(onClick = { showArabic = true; showPersian = true }, modifier = Modifier.weight(1f)) { Text("نمایش هر دو متن") }
                }
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Gold, selectedTextColor = Color.White,
    unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray,
    indicatorColor = Color(0xFF285548)
)
