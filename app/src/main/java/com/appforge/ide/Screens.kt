package com.appforge.ide

import android.graphics.BitmapFactory
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.io.File

// ---------------- الألوان والأدوات ----------------
val Bg = Color(0xFF0A0D1A)
val Surf = Color(0xFF141830)
val Surf2 = Color(0xFF1C2142)
val Violet = Color(0xFF7C5CFF)
val Cyan = Color(0xFF22D3EE)
val Pink = Color(0xFFFF5C9D)
val Muted = Color(0xFF8E94B8)
val Line = Color(0xFF2A3057)
val Green = Color(0xFF34D399)
val Red = Color(0xFFFF6B6B)
val Amber = Color(0xFFFBBF24)
val Grad = Brush.horizontalGradient(listOf(Violet, Cyan))
val GradOff = Brush.horizontalGradient(listOf(Line, Line))

fun typeLabel(t: String) = when (t) {
    "kotlin" -> "Kotlin"
    "java" -> "Java"
    "flutter" -> "Flutter"
    else -> "HTML"
}

fun typeEmoji(t: String) = when (t) {
    "kotlin" -> "🟣"
    "java" -> "☕"
    "flutter" -> "💙"
    else -> "🌐"
}

fun fileEmoji(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "kt" -> "🟣"
    "java" -> "☕"
    "dart" -> "💙"
    "html", "htm" -> "🌐"
    "css" -> "🎨"
    "js" -> "📜"
    "xml" -> "🧱"
    "gradle", "kts" -> "🐘"
    "yml", "yaml" -> "⚙️"
    "png", "jpg", "jpeg", "webp" -> "🖼️"
    "md", "txt" -> "📝"
    else -> "📄"
}

@Composable
fun GradButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.height(54.dp).clip(RoundedCornerShape(18.dp))
            .background(if (enabled) Grad else GradOff)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    var m = modifier.clip(shape).background(Surf).border(1.dp, Line, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(16.dp), content = content)
}

@Composable
fun Pill(text: String, color: Color = Color.White.copy(alpha = 0.2f), textColor: Color = Color.White) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.clip(shape)
            .border(1.dp, if (selected) Violet else Line, shape)
            .background(if (selected) Violet.copy(alpha = 0.25f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, fontSize = 13.sp, color = if (selected) Color.White else Muted)
    }
}

@Composable
fun ProjectIcon(p: Project, size: Dp) {
    val tick = AppState.iconTick
    val bmp = remember(p.id, tick) {
        val f = ProjectStore.iconFile(p)
        if (f.exists()) BitmapFactory.decodeFile(f.path)?.asImageBitmap() else null
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(Grad),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(typeEmoji(p.type), fontSize = (size.value * 0.45f).sp)
        }
    }
}

// ---------------- الجذر ----------------
@Composable
fun AppRoot(onPickZip: () -> Unit, onPickIcon: () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet, onPrimary = Color.White,
            background = Bg, onBackground = Color.White,
            surface = Surf, onSurface = Color.White
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val b = AppState.browser
            val ed = AppState.editing
            val pid = AppState.openProjectId

            BackHandler(enabled = b != null || ed != null || pid != null) {
                if (b != null) {
                    AppState.browser = null
                } else if (ed != null) {
                    AppState.editing = null
                } else {
                    AppState.openProjectId = null
                }
            }

            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (b != null) {
                    BrowserScreen(b)
                } else if (ed != null && pid != null) {
                    EditorScreen(pid, ed)
                } else if (pid != null) {
                    ProjectScreen(pid, onPickIcon)
                } else {
                    Box(Modifier.fillMaxSize()) {
                        when (AppState.tab) {
                            0 -> HomeScreen(onPickZip)
                            1 -> TemplatesScreen()
                            2 -> LibraryScreen()
                            else -> SettingsScreen()
                        }
                        FloatingNav(Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingNav(modifier: Modifier) {
    val items = listOf("🏠" to "الرئيسية", "🧩" to "القوالب", "📦" to "المكتبة", "⚙️" to "الإعدادات")
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)
            .clip(shape).background(Surf2).border(1.dp, Line, shape).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { i, (emo, label) ->
            val sel = AppState.tab == i
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                    .then(if (sel) Modifier.background(Grad) else Modifier)
                    .clickable { AppState.tab = i }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(emo, fontSize = 18.sp)
                Text(label, fontSize = 11.sp, color = if (sel) Color.White else Muted, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// ---------------- الرئيسية ----------------
@Composable
fun HomeScreen(onPickZip: () -> Unit) {
    val ctx = LocalContext.current
    var showNew by remember { mutableStateOf(false) }
    val apkCount = remember(AppState.building) {
        Builder.apkDir(ctx).listFiles()?.count { it.extension == "apk" } ?: 0
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF5B3DF5), Violet, Cyan)))
                    .padding(22.dp)
            ) {
                Column {
                    Text("أهلاً بيك 👋", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Text("AppForge", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text("ابنِ تطبيقاتك من الموبايل بضغطة وحدة", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("📁 ${AppState.projects.size} مشروع")
                        Pill("📦 $apkCount تطبيق جاهز")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftCard(Modifier.weight(1f), onClick = { showNew = true }) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Grad),
                        contentAlignment = Alignment.Center
                    ) { Text("➕", fontSize = 20.sp) }
                    Spacer(Modifier.height(10.dp))
                    Text("مشروع جديد", fontWeight = FontWeight.Bold)
                    Text("ابدأ من الصفر", color = Muted, fontSize = 12.sp)
                }
                SoftCard(Modifier.weight(1f), onClick = onPickZip) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Pink, Violet))),
                        contentAlignment = Alignment.Center
                    ) { Text("📥", fontSize = 20.sp) }
                    Spacer(Modifier.height(10.dp))
                    Text("استيراد ZIP", fontWeight = FontWeight.Bold)
                    Text("من مشروع جاهز", color = Muted, fontSize = 12.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مشاريعك", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${AppState.projects.size}", color = Muted)
            }
        }
        if (AppState.projects.isEmpty()) {
            item {
                SoftCard(Modifier.fillMaxWidth()) {
                    Text("ما كو مشاريع بعد 🌱", fontWeight = FontWeight.Bold)
                    Text("سوّي مشروع جديد أو اختر قالب جاهز من تبويب القوالب.", color = Muted, fontSize = 13.sp)
                }
            }
        }
        items(AppState.projects.toList(), key = { it.id }) { p -> ProjectCard(p) }
    }
    if (showNew) NewProjectDialog { showNew = false }
}

@Composable
fun ProjectCard(p: Project) {
    SoftCard(
        Modifier.fillMaxWidth(),
        onClick = {
            AppState.projectTab = 0
            AppState.openProjectId = p.id
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProjectIcon(p, 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(typeLabel(p.type), Violet.copy(alpha = 0.25f), Color(0xFFC4B5FD))
                    if (p.status.isNotEmpty()) Pill(p.status, Surf2, Muted)
                }
            }
            Text("‹", fontSize = 26.sp, color = Muted)
        }
    }
}

@Composable
fun NewProjectDialog(onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("kotlin") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("مشروع جديد") },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("اسم المشروع") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Text("نوع المشروع", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Kotlin", type == "kotlin") { type = "kotlin" }
                    Chip("Java", type == "java") { type = "java" }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Flutter", type == "flutter") { type = "flutter" }
                    Chip("HTML", type == "html") { type = "html" }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    val p = AppState.createProject(name, type)
                    AppState.projectTab = 0
                    AppState.openProjectId = p.id
                    onClose()
                }
            }) { Text("إنشاء") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء", color = Muted) } }
    )
}

// ---------------- القوالب ----------------
@Composable
fun TemplatesScreen() {
    var filter by remember { mutableStateOf("all") }
    var pick by remember { mutableStateOf<Tpl?>(null) }
    val list = Templates.catalog.filter { filter == "all" || it.type == filter }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text("القوالب 🧩", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("اختر قالب جاهز وابدأ التعديل عليه فوراً", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("الكل", filter == "all") { filter = "all" }
                    Chip("Kotlin", filter == "kotlin") { filter = "kotlin" }
                    Chip("Java", filter == "java") { filter = "java" }
                    Chip("Flutter", filter == "flutter") { filter = "flutter" }
                    Chip("HTML", filter == "html") { filter = "html" }
                }
            }
        }
        items(list) { t ->
            SoftCard(Modifier.fillMaxWidth(), onClick = { pick = t }) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Grad),
                    contentAlignment = Alignment.Center
                ) { Text(t.emoji, fontSize = 26.sp) }
                Spacer(Modifier.height(10.dp))
                Text(t.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(t.desc, color = Muted, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Pill(typeLabel(t.type), Violet.copy(alpha = 0.25f), Color(0xFFC4B5FD))
            }
        }
    }

    val t = pick
    if (t != null) {
        var name by remember(t.id) { mutableStateOf(t.title) }
        AlertDialog(
            onDismissRequest = { pick = null },
            title = { Text(t.emoji + "  " + t.title) },
            text = {
                Column {
                    Text(t.desc, color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("اسم مشروعك") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        val p = AppState.createProject(name, t.type, t)
                        pick = null
                        AppState.projectTab = 0
                        AppState.openProjectId = p.id
                    }
                }) { Text("استخدم القالب") }
            },
            dismissButton = { TextButton(onClick = { pick = null }) { Text("إلغاء", color = Muted) } }
        )
    }
}

// ---------------- صفحة المشروع ----------------
@Composable
fun ProjectScreen(pid: String, onPickIcon: () -> Unit) {
    val p = AppState.projects.firstOrNull { it.id == pid }
    if (p == null) {
        LaunchedEffect(Unit) { AppState.openProjectId = null }
        return
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Surf2)
                    .clickable { AppState.openProjectId = null },
                contentAlignment = Alignment.Center
            ) { Text("→", fontSize = 20.sp) }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Surf2).clickable { confirmDelete = true },
                contentAlignment = Alignment.Center
            ) { Text("🗑️", fontSize = 18.sp) }
        }
        Spacer(Modifier.height(10.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProjectIcon(p, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.label.ifBlank { p.name }, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            p.appId.ifBlank { "الحزمة الأصلية للمشروع" },
                            color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Pill(typeLabel(p.type), Violet.copy(alpha = 0.25f), Color(0xFFC4B5FD))
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surf).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("📁 الملفات", "🚀 البناء", "🛠️ الإعدادات").forEachIndexed { i, t ->
                val sel = AppState.projectTab == i
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .then(if (sel) Modifier.background(Grad) else Modifier)
                        .clickable { AppState.projectTab = i }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else Muted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f)) {
            when (AppState.projectTab) {
                0 -> FilesTab(p)
                1 -> BuildTab(p)
                else -> ProjectSettingsTab(p, onPickIcon)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف المشروع؟") },
            text = { Text("راح تنحذف كل ملفات المشروع من الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    AppState.deleteProject(p.id)
                }) { Text("حذف", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun FilesTab(p: Project) {
    val tick = AppState.fileTick
    val files = remember(p.id, tick) { ProjectStore.files(p) }
    var showAdd by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("الملفات (${files.size})", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (p.type == "html") {
                TextButton(onClick = {
                    val f = File(ProjectStore.dir(p), "index.html")
                    AppState.browser = BrowserRequest("file://" + f.absolutePath, "معاينة")
                }) { Text("👁️ معاينة") }
            }
            TextButton(onClick = { showAdd = true }) { Text("➕ ملف") }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(files) { rel ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surf)
                        .clickable { AppState.editing = rel }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(fileEmoji(rel), fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            rel, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                    }
                    TextButton(onClick = { ProjectStore.delete(p, rel) }) { Text("🗑️", fontSize = 14.sp) }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAdd) {
        var path by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("ملف جديد") },
            text = {
                OutlinedTextField(
                    value = path, onValueChange = { path = it },
                    label = { Text("المسار مثل: lib/page.dart") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = path.trim().trimStart('/')
                    if (clean.isNotEmpty() && !clean.contains("..")) {
                        ProjectStore.write(p, clean, "")
                        showAdd = false
                    }
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء", color = Muted) } }
        )
    }
}

@Composable
fun BuildTab(p: Project) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(AppState.building) {
        while (AppState.building) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val sec = if (AppState.building) ((now - AppState.buildStart) / 1000).coerceAtLeast(0) else 0L
    val hasApk = p.apk.isNotEmpty() && File(p.apk).exists()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradButton(
            if (AppState.building) "⏳ جاري البناء...  " + String.format("%02d:%02d", sec / 60, sec % 60) else "🚀 ابدأ بناء APK",
            Modifier.fillMaxWidth(), enabled = !AppState.building
        ) { Builder.start(ctx, p) }
        if (hasApk) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { Builder.install(ctx, File(p.apk)) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("📲 تثبيت آخر نسخة", color = Green, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(14.dp))

        // مراحل البناء
        SoftCard(Modifier.fillMaxWidth()) {
            val labels = listOf("تجهيز", "رفع", "بناء", "تحميل")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEachIndexed { i, l ->
                    val done = AppState.phase > i + 1
                    val active = AppState.phase == i + 1
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(
                                    if (done) Green else if (active) Violet else Surf2
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (done) "✓" else (i + 1).toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(l, fontSize = 11.sp, color = if (active || done) Color.White else Muted)
                    }
                }
            }
            if (p.status.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(p.status, color = Muted, fontSize = 13.sp)
            }
        }

        // خطوات GitHub الحية
        if (AppState.steps.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SoftCard(Modifier.fillMaxWidth()) {
                Text("خطوات البناء على GitHub", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                AppState.steps.toList().forEach { s ->
                    val color = when {
                        s.conclusion == "success" -> Green
                        s.conclusion == "failure" -> Red
                        s.conclusion == "skipped" -> Muted
                        s.status == "in_progress" -> Amber
                        else -> Line
                    }
                    val state = when {
                        s.conclusion == "success" -> "تم"
                        s.conclusion == "failure" -> "فشل"
                        s.conclusion == "skipped" -> "تخطي"
                        s.status == "in_progress" -> "قيد التنفيذ"
                        else -> "بالانتظار"
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(10.dp))
                        Text(s.name, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Text(state, color = color, fontSize = 12.sp)
                    }
                }
            }
        }

        // السجل
        Spacer(Modifier.height(12.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Text("السجل", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (AppState.logs.isEmpty()) {
                Text("يظهر هنا كل شي يصير أثناء البناء", color = Muted, fontSize = 12.sp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column {
                    AppState.logs.toList().takeLast(60).forEach {
                        Text(it, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun ProjectSettingsTab(p: Project, onPickIcon: () -> Unit) {
    var name by remember(p.id) { mutableStateOf(p.label.ifBlank { p.name }) }
    var pkg by remember(p.id) { mutableStateOf(p.appId) }
    var msg by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SoftCard(Modifier.fillMaxWidth()) {
            Text("🖼️ أيقونة التطبيق", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProjectIcon(p, 76.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    OutlinedButton(onClick = onPickIcon, shape = RoundedCornerShape(14.dp)) {
                        Text("اختيار صورة", color = Color.White)
                    }
                    TextButton(onClick = { IconTools.remove(p) }) { Text("إزالة الأيقونة", color = Red, fontSize = 13.sp) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Text("✏️ هوية التطبيق", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("اسم التطبيق") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = pkg, onValueChange = { pkg = it },
                    label = { Text("Package  (com.example.app)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "الاسم والحزمة والأيقونة تتطبق وقت البناء، حتى على المشاريع المستوردة. اترك الحزمة فارغة إذا تريدها تبقى مثل ما هي بالمشروع.",
                color = Muted, fontSize = 12.sp
            )
            if (msg.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(msg, fontSize = 13.sp)
            }
            Spacer(Modifier.height(12.dp))
            GradButton("💾 حفظ التغييرات", Modifier.fillMaxWidth()) {
                val id = pkg.trim()
                if (id.isNotEmpty() && !validPkg(id)) {
                    msg = "❌ الحزمة غير صحيحة. مثال: com.mycompany.myapp"
                } else {
                    val clean = sanitize(name)
                    AppState.update(p.id) {
                        it.copy(name = clean.ifEmpty { it.name }, label = clean, appId = id)
                    }
                    msg = "✅ انحفظت التغييرات"
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Text("🔗 المستودع على GitHub", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (p.repo.isEmpty()) {
                Text("ينشأ تلقائي أول مرة تبني فيها.", color = Muted, fontSize = 13.sp)
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(Prefs.login + "/" + p.repo, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                TextButton(onClick = { AppState.update(p.id) { it.copy(repo = "") } }) {
                    Text("إعادة تعيين (مستودع جديد بالبناء الجاي)", color = Amber, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// ---------------- المحرر ----------------
@Composable
fun EditorScreen(pid: String, rel: String) {
    val p = AppState.projects.firstOrNull { it.id == pid }
    if (p == null) {
        LaunchedEffect(Unit) { AppState.editing = null }
        return
    }
    if (!isTextFile(rel)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = { AppState.editing = null }) { Text("→ رجوع") }
            Text("هذا الملف ما يتعدل من هنا (ملف غير نصي).", color = Muted)
        }
        return
    }
    val text = remember(pid, rel) { mutableStateOf(ProjectStore.read(p, rel)) }
    DisposableEffect(pid, rel) {
        onDispose { ProjectStore.write(p, rel, text.value) }
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Surf2).clickable { AppState.editing = null },
                contentAlignment = Alignment.Center
            ) { Text("→", fontSize = 18.sp) }
            Spacer(Modifier.width(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    rel, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
            }
            GradButton("حفظ", Modifier.width(90.dp).height(42.dp)) { ProjectStore.write(p, rel, text.value) }
        }
        Spacer(Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = text.value,
                onValueChange = { text.value = it },
                modifier = Modifier.fillMaxSize(),
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.White)
            )
        }
    }
}

// ---------------- المتصفح الداخلي ----------------
@Composable
fun BrowserScreen(req: BrowserRequest) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(web, req.autoToken) {
        if (req.autoToken) {
            while (!done) {
                delay(1000)
                val w = web
                if (w != null) {
                    w.evaluateJavascript(
                        "(function(){var e=document.getElementById('new-oauth-token');return e?e.innerText:'';})()"
                    ) { v ->
                        val t = (v ?: "").trim('"')
                        if (!done && (t.startsWith("ghp_") || t.startsWith("github_pat_"))) {
                            done = true
                            Auth.saveToken(t)
                            AppState.browser = null
                        }
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Surf).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Surf2).clickable { AppState.browser = null },
                contentAlignment = Alignment.Center
            ) { Text("✕", fontSize = 16.sp) }
            Spacer(Modifier.width(12.dp))
            Text(req.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        if (req.autoToken) {
            Column(Modifier.fillMaxWidth().background(Violet.copy(alpha = 0.2f)).padding(12.dp)) {
                Text("سجّل دخولك وانزل لآخر الصفحة واضغط Generate token ✨", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    "الصلاحيات repo و workflow محددة من قبل. التطبيق ياخذ التوكن لحاله ويربط الحساب.",
                    color = Muted, fontSize = 12.sp
                )
            }
        }
        AndroidView(
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    webViewClient = WebViewClient()
                    loadUrl(req.url)
                    web = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

// ---------------- المكتبة ----------------
@Composable
fun LibraryScreen() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val apks = remember(tick, AppState.building) {
        Builder.apkDir(ctx).listFiles()?.filter { it.extension == "apk" }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("المكتبة 📦", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("كل التطبيقات اللي بنيتها", color = Muted, fontSize = 13.sp)
        }
        if (apks.isEmpty()) {
            item {
                SoftCard(Modifier.fillMaxWidth()) {
                    Text("فارغة حالياً", fontWeight = FontWeight.Bold)
                    Text("ابنِ أول مشروع وراح يطلع هنا.", color = Muted, fontSize = 13.sp)
                }
            }
        }
        items(apks) { f ->
            SoftCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Grad),
                        contentAlignment = Alignment.Center
                    ) { Text("🤖", fontSize = 22.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${f.length() / 1024 / 1024} MB", color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { Builder.install(ctx, f) }) { Text("تثبيت", color = Green, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { f.delete(); tick++ }) { Text("🗑️") }
                }
            }
        }
    }
}

// ---------------- الإعدادات ----------------
@Composable
fun SettingsScreen() {
    var token by remember { mutableStateOf("") }
    var priv by remember { mutableStateOf(Prefs.isPrivate) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)
    ) {
        Text("الإعدادات ⚙️", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        SoftCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape)
                        .background(if (AppState.login.isNotEmpty()) Grad else GradOff),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (AppState.login.isNotEmpty()) AppState.login.take(1).uppercase() else "?",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("حساب GitHub", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (AppState.login.isNotEmpty()) {
                        Text("متصل: @" + AppState.login, color = Green, fontSize = 13.sp)
                    } else {
                        Text("غير متصل", color = Muted, fontSize = 13.sp)
                    }
                }
                if (AppState.login.isNotEmpty()) {
                    TextButton(onClick = { Auth.logout() }) { Text("فصل", color = Red) }
                }
            }
            Spacer(Modifier.height(14.dp))
            GradButton("⚡ ربط سريع من المتصفح الداخلي", Modifier.fillMaxWidth()) {
                AppState.browser = BrowserRequest(
                    "https://github.com/settings/tokens/new?scopes=repo,workflow&description=AppForge",
                    "إنشاء توكن GitHub", true
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("أو الصق التوكن يدوياً", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = token, onValueChange = { token = it },
                    label = { Text("ghp_xxxxxxxx") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            TextButton(onClick = {
                if (token.isNotBlank()) {
                    Auth.saveToken(token)
                    token = ""
                }
            }) { Text("💾 حفظ التوكن") }
            if (AppState.message.isNotEmpty()) {
                Text(AppState.message, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🔒 مستودعات خاصة", fontWeight = FontWeight.Bold)
                    Text("المشاريع الجديدة تنرفع Private", color = Muted, fontSize = 12.sp)
                }
                Switch(checked = priv, onCheckedChange = { priv = it; Prefs.isPrivate = it })
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            Text("💡 كيف يشتغل؟", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "1) اربط حسابك بالتوكن.\n2) سوّي مشروع أو اختر قالب أو استورد ZIP.\n3) اضغط بناء APK، التطبيق يرفع المشروع لـ GitHub ويبنيه وينزّل الـ APK لك.",
                color = Muted, fontSize = 13.sp
            )
        }
    }
}
