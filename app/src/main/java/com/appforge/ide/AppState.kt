package com.appforge.ide

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Project(
    val id: String,
    val name: String,
    val type: String,
    val pkg: String,
    val repo: String = "",
    val status: String = "",
    val apk: String = "",
    val updated: Long = System.currentTimeMillis(),
    val label: String = "",   // اسم التطبيق (فارغ = كما هو بالمشروع)
    val appId: String = ""    // الحزمة (فارغ = كما هي بالمشروع)
)

data class BrowserRequest(val url: String, val title: String, val autoToken: Boolean = false)

data class Step(val name: String, val status: String, val conclusion: String)

object Prefs {
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        sp = c.getSharedPreferences("appforge", Context.MODE_PRIVATE)
    }

    var token: String
        get() = sp.getString("token", "") ?: ""
        set(v) { sp.edit().putString("token", v).apply() }

    var login: String
        get() = sp.getString("login", "") ?: ""
        set(v) { sp.edit().putString("login", v).apply() }

    var isPrivate: Boolean
        get() = sp.getBoolean("private", true)
        set(v) { sp.edit().putBoolean("private", v).apply() }
}

object ProjectStore {
    lateinit var root: File
    private lateinit var index: File
    private val ignoredDirs = setOf(".git", "build", ".gradle", ".dart_tool", ".idea", ".forge")

    fun init(c: Context) {
        root = File(c.filesDir, "projects").also { it.mkdirs() }
        index = File(c.filesDir, "projects.json")
    }

    fun load(): List<Project> {
        if (!index.exists()) return emptyList()
        return try {
            val arr = JSONArray(index.readText())
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Project(
                    o.getString("id"), o.getString("name"), o.getString("type"),
                    o.optString("pkg"), o.optString("repo"), o.optString("status"),
                    o.optString("apk"), o.optLong("updated"),
                    o.optString("label"), o.optString("appId")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(list: List<Project>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("name", it.name).put("type", it.type)
                    .put("pkg", it.pkg).put("repo", it.repo).put("status", it.status)
                    .put("apk", it.apk).put("updated", it.updated)
                    .put("label", it.label).put("appId", it.appId)
            )
        }
        index.writeText(arr.toString())
    }

    fun dir(p: Project): File = File(root, p.id)

    fun iconFile(p: Project): File = File(dir(p), ".forge/icon.png")

    fun files(p: Project): List<String> {
        val d = dir(p)
        if (!d.exists()) return emptyList()
        return d.walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(d).path.replace('\\', '/') }
            .filter { rel ->
                val parts = rel.split('/')
                parts.dropLast(1).none { it in ignoredDirs } && parts.last() != "local.properties"
            }
            .sorted()
            .toList()
    }

    fun read(p: Project, rel: String): String = try {
        File(dir(p), rel).readText()
    } catch (e: Exception) {
        ""
    }

    fun write(p: Project, rel: String, text: String) {
        val f = File(dir(p), rel)
        f.parentFile?.mkdirs()
        f.writeText(text)
        AppState.fileTick++
    }

    fun delete(p: Project, rel: String) {
        File(dir(p), rel).delete()
        AppState.fileTick++
    }
}

object AppState {
    var tab by mutableStateOf(0)
    var projectTab by mutableStateOf(0)
    var openProjectId by mutableStateOf<String?>(null)
    var editing by mutableStateOf<String?>(null)
    var browser by mutableStateOf<BrowserRequest?>(null)
    var login by mutableStateOf("")
    var message by mutableStateOf("")
    var building by mutableStateOf(false)
    var phase by mutableIntStateOf(0)          // 0 خامل، 1 تجهيز، 2 رفع، 3 بناء، 4 تحميل، 5 تم
    var buildStart by mutableLongStateOf(0L)
    var fileTick by mutableIntStateOf(0)
    var iconTick by mutableIntStateOf(0)
    val logs = mutableStateListOf<String>()
    val steps = mutableStateListOf<Step>()
    val projects = mutableStateListOf<Project>()

    fun init(c: Context) {
        Prefs.init(c)
        ProjectStore.init(c)
        projects.clear()
        projects.addAll(ProjectStore.load())
        login = Prefs.login
    }

    fun persist() = ProjectStore.save(projects.toList())

    fun update(id: String, f: (Project) -> Project) {
        val i = projects.indexOfFirst { it.id == id }
        if (i >= 0) {
            projects[i] = f(projects[i]).copy(updated = System.currentTimeMillis())
            persist()
        }
    }

    fun createProject(name: String, type: String, template: Tpl? = null): Project {
        val clean = sanitize(name).ifEmpty { "MyApp" }
        val pkg = pkgOf(clean)
        val p = Project(newId(), clean, type, pkg, label = clean, appId = pkg)
        ProjectStore.dir(p).mkdirs()
        val files = template?.files?.invoke(p) ?: Templates.create(p)
        files.forEach { (k, v) -> ProjectStore.write(p, k, v) }
        projects.add(0, p)
        persist()
        return p
    }

    fun deleteProject(id: String) {
        val p = projects.firstOrNull { it.id == id } ?: return
        ProjectStore.dir(p).deleteRecursively()
        projects.remove(p)
        persist()
        if (openProjectId == id) openProjectId = null
    }
}

object IconTools {
    fun save(ctx: Context, uri: Uri, p: Project) {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 1200) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) } ?: return
        val side = minOf(bmp.width, bmp.height)
        val sq = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(sq, 192, 192, true)
        val f = ProjectStore.iconFile(p)
        f.parentFile?.mkdirs()
        f.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        AppState.iconTick++
    }

    fun remove(p: Project) {
        ProjectStore.iconFile(p).delete()
        AppState.iconTick++
    }
}

fun newId(): String = UUID.randomUUID().toString().replace("-", "").substring(0, 8)

/** يشيل الرموز اللي تخرب ملفات XML / Kotlin / Dart / sed. */
fun sanitize(s: String): String = s.replace(Regex("[\"'\\\\\$<>&%/|]"), "").trim()

fun slug(s: String): String =
    s.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(30).trim('-').ifEmpty { "app" }

fun pkgOf(name: String): String =
    "com.appforge.app" + name.lowercase().replace(Regex("[^a-z0-9]"), "").take(20)

fun validPkg(s: String): Boolean =
    Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(s)

fun isTextFile(path: String): Boolean {
    val name = path.substringAfterLast('/')
    if (!name.contains('.')) return true
    val ext = name.substringAfterLast('.').lowercase()
    return ext in setOf(
        "kt", "kts", "java", "xml", "gradle", "properties", "json", "yaml", "yml", "dart",
        "html", "htm", "css", "js", "md", "txt", "pro", "toml", "gitignore", "svg", "cfg", "sh", "bat"
    )
}
