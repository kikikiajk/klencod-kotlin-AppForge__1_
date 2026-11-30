package com.appforge.ide

data class Tpl(
    val id: String,
    val title: String,
    val desc: String,
    val type: String,
    val emoji: String,
    val files: (Project) -> Map<String, String>
)

object Templates {

    fun create(p: Project): Map<String, String> = when (p.type) {
        "kotlin" -> androidProject(p, true, kotlinActivity(p), false)
        "java" -> androidProject(p, false, javaActivity(p), false)
        "flutter" -> flutterProject(p, flutterHello(p))
        else -> mapOf("index.html" to htmlPage(p))
    }

    // يُستخدم عند البناء: يحوّل ملفات HTML إلى مشروع أندرويد WebView كامل
    fun htmlWrapper(p: Project): Map<String, String> =
        androidProject(p, true, webActivity(p), true)

    // ---------------- القوالب الجاهزة ----------------
    val catalog: List<Tpl> = listOf(
        Tpl("k_counter", "عدّاد", "أزرار زيادة ونقصان وتصفير بتصميم داكن", "kotlin", "🔢") {
            androidProject(it, true, kCounter(it), false)
        },
        Tpl("k_stopwatch", "ساعة إيقاف", "ساعة إيقاف دقيقة تبدأ وتتوقف وتصفّر", "kotlin", "⏱️") {
            androidProject(it, true, kStopwatch(it), false)
        },
        Tpl("j_clicker", "ضغّاط جافا", "زر يعدّ الضغطات ويطلع رسالة ترحيب", "java", "☕") {
            androidProject(it, false, jClicker(it), false)
        },
        Tpl("f_counter", "عدّاد Flutter", "تطبيق Flutter بسيط بزر عائم", "flutter", "💙") {
            flutterProject(it, fCounter(it))
        },
        Tpl("f_todo", "قائمة مهام", "أضف وامسح مهامك بواجهة Material 3", "flutter", "✅") {
            flutterProject(it, fTodo(it))
        },
        Tpl("h_calc", "حاسبة", "حاسبة كاملة بأزرار كبيرة وتصميم عصري", "html", "🧮") {
            mapOf("index.html" to hCalc(it))
        },
        Tpl("h_xo", "لعبة XO", "لعبة اكس او لاعبين على نفس الجهاز", "html", "🎮") {
            mapOf("index.html" to hXo(it))
        },
        Tpl("h_card", "بطاقة تعريفية", "صفحة شخصية أنيقة تعدّل عليها اسمك وروابطك", "html", "🪪") {
            mapOf("index.html" to hCard(it))
        }
    )

    // ---------------- هيكل أندرويد ----------------
    private fun androidProject(
        p: Project,
        kotlin: Boolean,
        activity: String,
        internet: Boolean
    ): Map<String, String> {
        val m = linkedMapOf<String, String>()

        m["settings.gradle.kts"] = """
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "${p.name}"
include(":app")
""".trimStart()

        m["build.gradle.kts"] = if (kotlin) """
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
""".trimStart() else """
plugins {
    id("com.android.application") version "8.5.2" apply false
}
""".trimStart()

        m["gradle.properties"] = "org.gradle.jvmargs=-Xmx2048m\nandroid.useAndroidX=true\n"

        val plugins = if (kotlin)
            "    id(\"com.android.application\")\n    id(\"org.jetbrains.kotlin.android\")"
        else
            "    id(\"com.android.application\")"
        val kopts = if (kotlin) "    kotlinOptions { jvmTarget = \"17\" }\n" else ""

        m["app/build.gradle.kts"] = "plugins {\n$plugins\n}\n\n" + """
android {
    namespace = "${p.pkg}"
    compileSdk = 34
    defaultConfig {
        applicationId = "${p.pkg}"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
""".trimStart() + kopts + "}\n"

        val perm = if (internet) "    <uses-permission android:name=\"android.permission.INTERNET\" />\n" else ""
        m["app/src/main/AndroidManifest.xml"] = """
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
$perm    <application
        android:label="@string/app_name"
        android:theme="@android:style/Theme.DeviceDefault.Light.NoActionBar">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""".trimStart()

        m["app/src/main/res/values/strings.xml"] =
            "<resources>\n    <string name=\"app_name\">${p.name}</string>\n</resources>\n"

        val ext = if (kotlin) "kt" else "java"
        m["app/src/main/java/" + p.pkg.replace('.', '/') + "/MainActivity." + ext] = activity
        return m
    }

    private fun kotlinActivity(p: Project) = """
package ${p.pkg}

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this)
        tv.text = "Hello from ${p.name}"
        tv.textSize = 26f
        tv.gravity = Gravity.CENTER
        setContentView(tv)
    }
}
""".trimStart()

    private fun javaActivity(p: Project) = """
package ${p.pkg};

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("Hello from ${p.name}");
        tv.setTextSize(26f);
        tv.setGravity(Gravity.CENTER);
        setContentView(tv);
    }
}
""".trimStart()

    private fun webActivity(p: Project) = """
package ${p.pkg}

import android.app.Activity
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()
        web.webChromeClient = WebChromeClient()
        setContentView(web)
        web.loadUrl("file:///android_asset/www/index.html")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
""".trimStart()

    // ---------------- قوالب Kotlin / Java ----------------
    private fun kCounter(p: Project) = """
package ${p.pkg}

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var count = 0

    private fun makeButton(label: String, onTap: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.textSize = 24f
        b.setOnClickListener { onTap() }
        return b
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setPadding(48, 48, 48, 48)
        root.setBackgroundColor(Color.parseColor("#0B0E1A"))

        val tv = TextView(this)
        tv.text = "0"
        tv.textSize = 88f
        tv.setTextColor(Color.WHITE)
        tv.gravity = Gravity.CENTER

        root.addView(tv)
        root.addView(makeButton("+") { count++; tv.text = count.toString() })
        root.addView(makeButton("-") { count--; tv.text = count.toString() })
        root.addView(makeButton("0") { count = 0; tv.text = "0" })
        setContentView(root)
    }
}
""".trimStart()

    private fun kStopwatch(p: Project) = """
package ${p.pkg}

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var startTime = 0L
    private var elapsed = 0L
    private lateinit var tv: TextView

    private val ticker = object : Runnable {
        override fun run() {
            if (running) {
                show(elapsed + (SystemClock.elapsedRealtime() - startTime))
                handler.postDelayed(this, 50)
            }
        }
    }

    private fun show(ms: Long) {
        val s = ms / 1000
        tv.text = String.format("%02d:%02d.%d", s / 60, s % 60, (ms % 1000) / 100)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setPadding(48, 48, 48, 48)
        root.setBackgroundColor(Color.parseColor("#0B0E1A"))

        tv = TextView(this)
        tv.textSize = 64f
        tv.setTextColor(Color.WHITE)
        tv.gravity = Gravity.CENTER
        show(0)

        val toggle = Button(this)
        toggle.text = "Start"
        toggle.setOnClickListener {
            if (running) {
                elapsed += SystemClock.elapsedRealtime() - startTime
                running = false
                toggle.text = "Start"
            } else {
                startTime = SystemClock.elapsedRealtime()
                running = true
                toggle.text = "Stop"
                handler.post(ticker)
            }
        }
        val reset = Button(this)
        reset.text = "Reset"
        reset.setOnClickListener {
            running = false
            elapsed = 0
            toggle.text = "Start"
            show(0)
        }
        root.addView(tv)
        root.addView(toggle)
        root.addView(reset)
        setContentView(root)
    }
}
""".trimStart()

    private fun jClicker(p: Project) = """
package ${p.pkg};

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private int n = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0B0E1A"));

        final TextView tv = new TextView(this);
        tv.setText("0");
        tv.setTextSize(72f);
        tv.setTextColor(Color.WHITE);
        tv.setGravity(Gravity.CENTER);

        Button b = new Button(this);
        b.setText("Click");
        b.setOnClickListener(v -> {
            n++;
            tv.setText(String.valueOf(n));
            Toast.makeText(this, "Hello!", Toast.LENGTH_SHORT).show();
        });

        root.addView(tv);
        root.addView(b);
        setContentView(root);
    }
}
""".trimStart()

    // ---------------- Flutter ----------------
    private fun flutterProject(p: Project, mainDart: String): Map<String, String> = mapOf(
        "pubspec.yaml" to """
name: klencod_app
description: ${p.name}
publish_to: 'none'
version: 1.0.0+1

environment:
  sdk: '>=3.0.0 <4.0.0'

dependencies:
  flutter:
    sdk: flutter

flutter:
  uses-material-design: true
""".trimStart(),
        "lib/main.dart" to mainDart
    )

    private fun flutterHello(p: Project) = """
import 'package:flutter/material.dart';

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '${p.name}',
      theme: ThemeData(useMaterial3: true, colorSchemeSeed: Colors.deepPurple),
      home: Scaffold(
        appBar: AppBar(title: const Text('${p.name}')),
        body: const Center(
          child: Text('Hello Flutter', style: TextStyle(fontSize: 28)),
        ),
      ),
    );
  }
}
""".trimStart()

    private fun fCounter(p: Project) = """
import 'package:flutter/material.dart';

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '${p.name}',
      theme: ThemeData(useMaterial3: true, colorSchemeSeed: Colors.deepPurple),
      home: const CounterPage(),
    );
  }
}

class CounterPage extends StatefulWidget {
  const CounterPage({super.key});

  @override
  State<CounterPage> createState() => _CounterPageState();
}

class _CounterPageState extends State<CounterPage> {
  int _count = 0;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('${p.name}')),
      body: Center(
        child: Text(
          _count.toString(),
          style: const TextStyle(fontSize: 96, fontWeight: FontWeight.bold),
        ),
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: () => setState(() => _count++),
        child: const Icon(Icons.add),
      ),
    );
  }
}
""".trimStart()

    private fun fTodo(p: Project) = """
import 'package:flutter/material.dart';

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '${p.name}',
      theme: ThemeData(useMaterial3: true, colorSchemeSeed: Colors.teal),
      home: const TodoPage(),
    );
  }
}

class TodoPage extends StatefulWidget {
  const TodoPage({super.key});

  @override
  State<TodoPage> createState() => _TodoPageState();
}

class _TodoPageState extends State<TodoPage> {
  final List<String> _items = [];
  final TextEditingController _ctrl = TextEditingController();

  void _add() {
    final t = _ctrl.text.trim();
    if (t.isEmpty) return;
    setState(() => _items.add(t));
    _ctrl.clear();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('${p.name}')),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(12),
            child: Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _ctrl,
                    onSubmitted: (_) => _add(),
                    decoration: const InputDecoration(
                      border: OutlineInputBorder(),
                      hintText: 'New task',
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                FilledButton(onPressed: _add, child: const Text('Add')),
              ],
            ),
          ),
          Expanded(
            child: ListView.builder(
              itemCount: _items.length,
              itemBuilder: (context, i) => ListTile(
                title: Text(_items[i]),
                trailing: IconButton(
                  icon: const Icon(Icons.delete_outline),
                  onPressed: () => setState(() => _items.removeAt(i)),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
""".trimStart()

    // ---------------- HTML ----------------
    private fun htmlPage(p: Project) = """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${p.name}</title>
<style>
  body { font-family: sans-serif; background:#0b0e1a; color:#fff;
         display:flex; align-items:center; justify-content:center;
         height:100vh; margin:0; flex-direction:column; }
  button { padding:12px 24px; font-size:18px; border:0; border-radius:14px;
           background:linear-gradient(90deg,#7c5cff,#22d3ee); color:#fff; }
</style>
</head>
<body>
  <h1>${p.name}</h1>
  <button onclick="document.getElementById('t').innerText = 'اشتغل ✅'">اضغط</button>
  <p id="t"></p>
</body>
</html>
""".trimStart()

    private fun hCalc(p: Project) = """
<!DOCTYPE html>
<html lang="ar" dir="ltr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${p.name}</title>
<style>
  * { box-sizing: border-box; }
  body { margin:0; background:#0b0e1a; color:#fff; font-family:sans-serif;
         display:flex; flex-direction:column; height:100vh; }
  #screen { flex:1; display:flex; align-items:flex-end; justify-content:flex-end;
            padding:24px; font-size:48px; word-break:break-all; }
  #pad { display:grid; grid-template-columns:repeat(4,1fr); gap:10px; padding:12px; }
  button { border:0; border-radius:20px; padding:22px 0; font-size:26px;
           background:#1c2142; color:#fff; }
  button.op { background:#7c5cff; }
  button.eq { background:linear-gradient(90deg,#7c5cff,#22d3ee); }
  button.clr { background:#ff5c9d; }
</style>
</head>
<body>
<div id="screen">0</div>
<div id="pad"></div>
<script>
  var keys = ['C','(',')','/','7','8','9','*','4','5','6','-','1','2','3','+','0','.','<','='];
  var expr = '';
  var scr = document.getElementById('screen');
  var pad = document.getElementById('pad');
  keys.forEach(function (k) {
    var b = document.createElement('button');
    b.textContent = k;
    if ('/*-+'.indexOf(k) >= 0) b.className = 'op';
    if (k === '=') b.className = 'eq';
    if (k === 'C') b.className = 'clr';
    b.onclick = function () { press(k); };
    pad.appendChild(b);
  });
  function press(k) {
    if (k === 'C') expr = '';
    else if (k === '<') expr = expr.slice(0, -1);
    else if (k === '=') {
      try { expr = String(new Function('return ' + expr)()); } catch (e) { expr = ''; scr.textContent = 'خطأ'; return; }
    } else expr += k;
    scr.textContent = expr === '' ? '0' : expr;
  }
</script>
</body>
</html>
""".trimStart()

    private fun hXo(p: Project) = """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${p.name}</title>
<style>
  body { margin:0; background:#0b0e1a; color:#fff; font-family:sans-serif;
         display:flex; flex-direction:column; align-items:center; justify-content:center; height:100vh; }
  #board { display:grid; grid-template-columns:repeat(3,96px); gap:10px; margin:20px; }
  .c { width:96px; height:96px; border-radius:22px; background:#1c2142; font-size:48px;
       display:flex; align-items:center; justify-content:center; }
  button { padding:12px 28px; font-size:18px; border:0; border-radius:14px; color:#fff;
           background:linear-gradient(90deg,#7c5cff,#22d3ee); }
</style>
</head>
<body>
<h2 id="msg">دور X</h2>
<div id="board"></div>
<button onclick="resetGame()">لعبة جديدة</button>
<script>
  var cells = [], turn = 'X', over = false;
  var board = document.getElementById('board');
  var msg = document.getElementById('msg');
  var lines = [[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8],[0,4,8],[2,4,6]];
  function build() {
    board.innerHTML = '';
    cells = ['','','','','','','','',''];
    for (var i = 0; i < 9; i++) {
      var d = document.createElement('div');
      d.className = 'c';
      d.onclick = (function (n, el) { return function () { play(n, el); }; })(i, d);
      board.appendChild(d);
    }
  }
  function play(n, el) {
    if (over || cells[n] !== '') return;
    cells[n] = turn;
    el.textContent = turn;
    for (var i = 0; i < lines.length; i++) {
      var l = lines[i];
      if (cells[l[0]] && cells[l[0]] === cells[l[1]] && cells[l[1]] === cells[l[2]]) {
        msg.textContent = 'فاز ' + turn + ' 🎉'; over = true; return;
      }
    }
    if (cells.indexOf('') < 0) { msg.textContent = 'تعادل'; over = true; return; }
    turn = turn === 'X' ? 'O' : 'X';
    msg.textContent = 'دور ' + turn;
  }
  function resetGame() { turn = 'X'; over = false; msg.textContent = 'دور X'; build(); }
  build();
</script>
</body>
</html>
""".trimStart()

    private fun hCard(p: Project) = """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${p.name}</title>
<style>
  body { margin:0; min-height:100vh; display:flex; align-items:center; justify-content:center;
         background:linear-gradient(160deg,#0b0e1a,#1a1445); font-family:sans-serif; color:#fff; }
  .card { width:86%; max-width:380px; text-align:center; padding:32px 20px; border-radius:32px;
          background:rgba(255,255,255,0.07); border:1px solid rgba(255,255,255,0.15); }
  .av { width:96px; height:96px; border-radius:50%; margin:0 auto 14px; font-size:44px;
        display:flex; align-items:center; justify-content:center;
        background:linear-gradient(135deg,#7c5cff,#22d3ee); }
  h1 { margin:6px 0; }
  p { color:#a9afd6; }
  a { display:block; margin:10px 0; padding:14px; border-radius:16px; color:#fff;
      text-decoration:none; background:#1c2142; }
</style>
</head>
<body>
  <div class="card">
    <div class="av">😎</div>
    <h1>${p.name}</h1>
    <p>مطوّر تطبيقات من الموبايل 🚀</p>
    <a href="https://github.com">GitHub</a>
    <a href="https://t.me">Telegram</a>
  </div>
</body>
</html>
""".trimStart()

    // ---------------- GitHub Actions ----------------
    // يُولَّد حسب نوع المشروع، وللفلاتر يطبّق الاسم والحزمة والأيقونة بعد flutter create
    fun workflow(p: Project): String = if (p.type == "flutter") flutterWorkflow(p) else androidWorkflow()

    private fun androidWorkflow() = """
name: Klencod Build
on:
  push:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: تحميل المشروع
        uses: actions/checkout@v4
      - name: تجهيز Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - name: تجهيز Gradle
        uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.9'
      - name: بناء APK
        run: |
          if [ -f ./gradlew ]; then chmod +x ./gradlew; ./gradlew assembleDebug --no-daemon; else gradle assembleDebug --no-daemon; fi
      - name: رفع ملف APK
        uses: actions/upload-artifact@v4
        with:
          name: apk
          path: '**/build/outputs/apk/**/*.apk'
""".trimStart()

    private fun flutterWorkflow(p: Project): String {
        val sb = StringBuilder()
        if (p.appId.isNotBlank()) {
            sb.append("          sed -i -E 's/applicationId( *= *| +)\"[^\"]*\"/applicationId\\1\"")
                .append(p.appId).append("\"/' android/app/build.gradle*\n")
        }
        if (p.label.isNotBlank()) {
            sb.append("          sed -i -E 's/android:label=\"[^\"]*\"/android:label=\"")
                .append(p.label).append("\"/' android/app/src/main/AndroidManifest.xml\n")
        }
        if (ProjectStore.iconFile(p).exists()) {
            sb.append("          mkdir -p android/app/src/main/res/drawable-nodpi\n")
            sb.append("          cp .forge/icon.png android/app/src/main/res/drawable-nodpi/ic_forge.png\n")
            sb.append("          sed -i -E 's/ android:(icon|roundIcon)=\"[^\"]*\"//g' android/app/src/main/AndroidManifest.xml\n")
            sb.append("          sed -i 's/<application/<application android:icon=\"@drawable\\/ic_forge\"/' android/app/src/main/AndroidManifest.xml\n")
        }
        return """
name: Klencod Build
on:
  push:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: تحميل المشروع
        uses: actions/checkout@v4
      - name: تجهيز Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - name: تجهيز Flutter
        uses: subosito/flutter-action@v2
        with:
          channel: stable
      - name: بناء APK
        run: |
          if [ ! -d android ]; then
            cp -r lib /tmp/lib_bak
            flutter create . --platforms=android --project-name klencod_app --org com.klencod
            rm -rf lib
            cp -r /tmp/lib_bak lib
          fi
""".trimStart() + sb.toString() + """
          flutter pub get
          flutter build apk --release
      - name: رفع ملف APK
        uses: actions/upload-artifact@v4
        with:
          name: apk
          path: build/app/outputs/flutter-apk/*.apk
""".trimStart('\n')
    }
}
