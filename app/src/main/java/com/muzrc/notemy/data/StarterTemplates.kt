package com.muzrc.notemy.data

import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.model.ProjectTemplate

object StarterTemplates {

    fun detectLanguage(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isEmpty() || !fileName.contains('.')) return "text"

        return when (ext) {
            "ts" -> "typescript"
            "tsx" -> "tsx"
            "js", "mjs", "cjs" -> "javascript"
            "jsx" -> "jsx"
            "html", "htm", "svg" -> "html"
            "xml" -> "xml"
            "css", "scss", "sass", "less" -> "css"
            "json" -> "json"
            "md", "markdown" -> "markdown"
            "py" -> "python"
            "kt", "kts" -> "kotlin"
            "java" -> "java"
            "yaml", "yml" -> "yaml"
            "sh", "bash" -> "shell"
            "sql" -> "sql"
            "rs" -> "rust"
            "c", "cpp", "h", "hpp" -> "cpp"
            else -> "text"
        }
    }

    val defaultFiles: List<FileItem> = listOf(
        FileItem(
            id = "f1",
            name = "index.html",
            path = "/index.html",
            language = "html",
            isFolder = false,
            parentId = null,
            isOpen = true,
            isUnsaved = false,
            content = """<!DOCTYPE html>
<html lang="ms">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Demo Langsung NoteMy</title>
  <link rel="stylesheet" href="styles.css">
</head>
<body>
  <div class="card">
    <div class="badge">NoteMy Android Native</div>
    <h1>Selamat Datang ke Editor NoteMy!</h1>
    <p>Ubah kod dalam editor dan tekan <strong>Jalankan</strong> untuk melihat hasil secara langsung.</p>

    <div class="counter-box">
      <span class="count-label">Nilai Kiraan:</span>
      <div id="count" class="count-num">0</div>
      <div class="btn-group">
        <button id="btn-dec" class="btn btn-secondary">- Kurang</button>
        <button id="btn-inc" class="btn btn-primary">+ Tambah</button>
      </div>
    </div>
  </div>
  <script src="app.js"></script>
</body>
</html>"""
        ),
        FileItem(
            id = "f2",
            name = "styles.css",
            path = "/styles.css",
            language = "css",
            isFolder = false,
            parentId = null,
            isOpen = false,
            isUnsaved = false,
            content = """* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

body {
  font-family: system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  background: #0f172a;
  color: #f8fafc;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.card {
  background: #1e293b;
  border: 1px solid #334155;
  border-radius: 16px;
  padding: 28px;
  max-width: 420px;
  width: 100%;
  box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.4);
}

.badge {
  display: inline-block;
  padding: 4px 10px;
  background: rgba(56, 189, 248, 0.15);
  color: #38bdf8;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 12px;
}

h1 {
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 8px;
  color: #ffffff;
}

p {
  font-size: 13px;
  color: #94a3b8;
  line-height: 1.5;
  margin-bottom: 20px;
}

.counter-box {
  background: #0f172a;
  border: 1px solid #334155;
  border-radius: 12px;
  padding: 16px;
  text-align: center;
}

.count-label {
  font-size: 11px;
  text-transform: uppercase;
  color: #64748b;
  letter-spacing: 0.05em;
}

.count-num {
  font-size: 36px;
  font-weight: 800;
  color: #38bdf8;
  margin: 8px 0 14px;
}

.btn-group {
  display: flex;
  gap: 8px;
}

.btn {
  flex: 1;
  padding: 8px 12px;
  border-radius: 8px;
  border: none;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-primary {
  background: #0284c7;
  color: #ffffff;
}

.btn-secondary {
  background: #334155;
  color: #e2e8f0;
}"""
        ),
        FileItem(
            id = "f3",
            name = "app.js",
            path = "/app.js",
            language = "javascript",
            isFolder = false,
            parentId = null,
            isOpen = false,
            isUnsaved = false,
            content = """// Logik Interaktif NoteMy
let count = 0;
const countEl = document.getElementById('count');
const btnInc = document.getElementById('btn-inc');
const btnDec = document.getElementById('btn-dec');

function updateDisplay() {
  if (countEl) {
    countEl.textContent = count;
  }
}

if (btnInc) {
  btnInc.addEventListener('click', () => {
    count++;
    updateDisplay();
    console.log('Nilai bertambah:', count);
  });
}

if (btnDec) {
  btnDec.addEventListener('click', () => {
    count--;
    updateDisplay();
    console.log('Nilai berkurang:', count);
  });
}

console.log('Aplikasi NoteMy sedia dijalankan!');"""
        )
    )

    val templates: List<ProjectTemplate> = listOf(
        ProjectTemplate(
            id = "starter-counter",
            nameMs = "Aplikasi Kaunter Interaktif",
            nameEn = "Interactive Counter App",
            descriptionMs = "Templat asas HTML, CSS, dan JavaScript interaktif dengan fungsi butang kaunter.",
            descriptionEn = "Starter HTML, CSS, and interactive JavaScript template with a live counter.",
            categoryMs = "Permulaan",
            categoryEn = "Starter",
            files = defaultFiles
        ),
        ProjectTemplate(
            id = "blank-web",
            nameMs = "Projek Web Kosong",
            nameEn = "Blank Web Project",
            descriptionMs = "Fail bersih index.html, styles.css, dan app.js sedia untuk mula dari awal.",
            descriptionEn = "Clean index.html, styles.css, and app.js starter files ready from scratch.",
            categoryMs = "Kosong",
            categoryEn = "Blank",
            files = listOf(
                FileItem(
                    id = "b1",
                    name = "index.html",
                    path = "/index.html",
                    language = "html",
                    isOpen = true,
                    content = """<!DOCTYPE html>
<html lang="ms">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Projek Baharu</title>
  <link rel="stylesheet" href="styles.css">
</head>
<body>
  <h1>Selamat Datang ke NoteMy</h1>
  <script src="app.js"></script>
</body>
</html>"""
                ),
                FileItem(
                    id = "b2",
                    name = "styles.css",
                    path = "/styles.css",
                    language = "css",
                    content = """body {
  margin: 0;
  padding: 24px;
  font-family: system-ui, sans-serif;
  background-color: #0f172a;
  color: #f8fafc;
}"""
                ),
                FileItem(
                    id = "b3",
                    name = "app.js",
                    path = "/app.js",
                    language = "javascript",
                    content = "console.log('Projek baharu berjaya dimuatkan.');"
                )
            )
        ),
        ProjectTemplate(
            id = "canvas-particle",
            nameMs = "Animasi Kanvas Zarah",
            nameEn = "Canvas Particle Animation",
            descriptionMs = "Contoh animasi interaktif menggunakan HTML5 Canvas dan JavaScript requestAnimationFrame.",
            descriptionEn = "Interactive HTML5 Canvas particle animation using requestAnimationFrame.",
            categoryMs = "Grafik",
            categoryEn = "Graphics",
            files = listOf(
                FileItem(
                    id = "c1",
                    name = "index.html",
                    path = "/index.html",
                    language = "html",
                    isOpen = true,
                    content = """<!DOCTYPE html>
<html lang="ms">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Animasi Kanvas</title>
  <link rel="stylesheet" href="styles.css">
</head>
<body>
  <canvas id="particleCanvas"></canvas>
  <script src="app.js"></script>
</body>
</html>"""
                ),
                FileItem(
                    id = "c2",
                    name = "styles.css",
                    path = "/styles.css",
                    language = "css",
                    content = """body, html {
  margin: 0;
  padding: 0;
  overflow: hidden;
  background: #020617;
}

canvas {
  display: block;
  width: 100vw;
  height: 100vh;
}"""
                ),
                FileItem(
                    id = "c3",
                    name = "app.js",
                    path = "/app.js",
                    language = "javascript",
                    content = """const canvas = document.getElementById('particleCanvas');
const ctx = canvas.getContext('2d');

canvas.width = window.innerWidth;
canvas.height = window.innerHeight;

const particles = Array.from({ length: 40 }, () => ({
  x: Math.random() * canvas.width,
  y: Math.random() * canvas.height,
  radius: Math.random() * 3 + 1,
  vx: (Math.random() - 0.5) * 1.5,
  vy: (Math.random() - 0.5) * 1.5,
}));

function animate() {
  ctx.fillStyle = 'rgba(2, 6, 23, 0.2)';
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  particles.forEach((p) => {
    p.x += p.vx;
    p.y += p.vy;

    if (p.x < 0 || p.x > canvas.width) p.vx *= -1;
    if (p.y < 0 || p.y > canvas.height) p.vy *= -1;

    ctx.beginPath();
    ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
    ctx.fillStyle = '#38bdf8';
    ctx.fill();
  });

  requestAnimationFrame(animate);
}

animate();"""
                )
            )
        )
    )
}
