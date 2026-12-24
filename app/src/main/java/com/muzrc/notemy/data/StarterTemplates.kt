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
            "json", "gltf" -> "json"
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
        ),
        ProjectTemplate(
            id = "threejs-3d-scene",
            nameMs = "Demo 3D Three.js",
            nameEn = "Three.js 3D Scene",
            descriptionMs = "Paparan 3D WebGL interaktif menggunakan Three.js (ES Module) dengan kawalan sentuh OrbitControls.",
            descriptionEn = "Interactive WebGL 3D scene using Three.js (ES Module) with touch OrbitControls.",
            categoryMs = "3D / WebGL",
            categoryEn = "3D / WebGL",
            files = listOf(
                FileItem(
                    id = "t1",
                    name = "index.html",
                    path = "/index.html",
                    language = "html",
                    isOpen = true,
                    content = """<!DOCTYPE html>
<html lang="ms">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Demo 3D Three.js - NoteMy</title>
  <link rel="stylesheet" href="styles.css">
  <script type="importmap">
  {
    "imports": {
      "three": "https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js",
      "three/addons/": "https://cdn.jsdelivr.net/npm/three@0.170.0/examples/jsm/"
    }
  }
  </script>
</head>
<body>
  <div id="scene-container"></div>

  <div class="hud-top">
    <span class="pill">Three.js WebGL</span>
    <span class="hint">Seret untuk pusing • Cubit untuk zum</span>
  </div>

  <div class="hud-controls">
    <button id="btn-spin" class="ctrl-btn active">Putar</button>
    <button id="btn-wire" class="ctrl-btn">Wireframe</button>
    <button id="btn-reset" class="ctrl-btn">Reset</button>
  </div>

  <script type="module" src="app.js"></script>
</body>
</html>"""
                ),
                FileItem(
                    id = "t2",
                    name = "styles.css",
                    path = "/styles.css",
                    language = "css",
                    content = """* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

html, body {
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: #020617;
  color: #f8fafc;
  font-family: system-ui, -apple-system, sans-serif;
  touch-action: none;
}

#scene-container {
  position: fixed;
  inset: 0;
  width: 100%;
  height: 100%;
}

.hud-top {
  position: fixed;
  top: 12px;
  left: 12px;
  right: 12px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  pointer-events: none;
}

.pill {
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(56, 189, 248, 0.4);
  color: #38bdf8;
  padding: 5px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.hint {
  background: rgba(15, 23, 42, 0.72);
  border: 1px solid rgba(148, 163, 184, 0.25);
  color: #cbd5e1;
  padding: 5px 10px;
  border-radius: 999px;
  font-size: 11px;
}

.hud-controls {
  position: fixed;
  bottom: 16px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  background: rgba(15, 23, 42, 0.82);
  border: 1px solid rgba(148, 163, 184, 0.25);
  padding: 6px;
  border-radius: 12px;
}

.ctrl-btn {
  background: #1e293b;
  color: #e2e8f0;
  border: 1px solid #334155;
  border-radius: 8px;
  padding: 7px 12px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.ctrl-btn.active {
  background: #10b981;
  border-color: #10b981;
  color: #020617;
}"""
                ),
                FileItem(
                    id = "t3",
                    name = "app.js",
                    path = "/app.js",
                    language = "javascript",
                    content = """import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

const container = document.getElementById('scene-container');
const scene = new THREE.Scene();
scene.background = new THREE.Color(0x020617);
scene.fog = new THREE.FogExp2(0x020617, 0.06);

const camera = new THREE.PerspectiveCamera(
  60,
  window.innerWidth / window.innerHeight,
  0.1,
  100
);
camera.position.set(0, 1.8, 5.2);

const renderer = new THREE.WebGLRenderer({ antialias: true });
renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
renderer.setSize(window.innerWidth, window.innerHeight);
container.appendChild(renderer.domElement);

const controls = new OrbitControls(camera, renderer.domElement);
controls.enableDamping = true;
controls.dampingFactor = 0.06;
controls.minDistance = 2.2;
controls.maxDistance = 12;

// Pencahayaan 3D
const ambientLight = new THREE.AmbientLight(0xffffff, 0.65);
scene.add(ambientLight);

const keyLight = new THREE.DirectionalLight(0x38bdf8, 2.2);
keyLight.position.set(4, 6, 5);
scene.add(keyLight);

const rimLight = new THREE.PointLight(0x10b981, 3.0, 20);
rimLight.position.set(-4, -2, -3);
scene.add(rimLight);

// Objek Utama: Torus Knot + Sangkar Icosahedron
const knotGeo = new THREE.TorusKnotGeometry(1.0, 0.32, 128, 24);
const knotMat = new THREE.MeshStandardMaterial({
  color: 0x38bdf8,
  metalness: 0.45,
  roughness: 0.22,
  wireframe: false
});
const knotMesh = new THREE.Mesh(knotGeo, knotMat);
knotMesh.position.y = 0.6;
scene.add(knotMesh);

const cageGeo = new THREE.IcosahedronGeometry(2.1, 1);
const cageMat = new THREE.MeshBasicMaterial({
  color: 0x10b981,
  wireframe: true,
  transparent: true,
  opacity: 0.25
});
const cageMesh = new THREE.Mesh(cageGeo, cageMat);
cageMesh.position.y = 0.6;
scene.add(cageMesh);

// Lantai Grid & Zarah Bintang
const grid = new THREE.GridHelper(16, 20, 0x38bdf8, 0x1e293b);
grid.position.y = -1.3;
scene.add(grid);

const starCount = 180;
const starPositions = new Float32Array(starCount * 3);
for (let i = 0; i < starCount; i++) {
  starPositions[i * 3] = (Math.random() - 0.5) * 18;
  starPositions[i * 3 + 1] = (Math.random() - 0.5) * 12 + 1;
  starPositions[i * 3 + 2] = (Math.random() - 0.5) * 18;
}
const starGeo = new THREE.BufferGeometry();
starGeo.setAttribute('position', new THREE.BufferAttribute(starPositions, 3));
const starMat = new THREE.PointsMaterial({ color: 0xe2e8f0, size: 0.06 });
const stars = new THREE.Points(starGeo, starMat);
scene.add(stars);

// Kawalan Butang HUD
let autoSpin = true;
const btnSpin = document.getElementById('btn-spin');
const btnWire = document.getElementById('btn-wire');
const btnReset = document.getElementById('btn-reset');

btnSpin.addEventListener('click', () => {
  autoSpin = !autoSpin;
  btnSpin.classList.toggle('active', autoSpin);
  console.log('Auto putar:', autoSpin ? 'AKTIF' : 'HENTI');
});

btnWire.addEventListener('click', () => {
  knotMat.wireframe = !knotMat.wireframe;
  btnWire.classList.toggle('active', knotMat.wireframe);
  console.log('Mod wireframe:', knotMat.wireframe);
});

btnReset.addEventListener('click', () => {
  camera.position.set(0, 1.8, 5.2);
  controls.target.set(0, 0.4, 0);
  controls.update();
});

window.addEventListener('resize', () => {
  camera.aspect = window.innerWidth / window.innerHeight;
  camera.updateProjectionMatrix();
  renderer.setSize(window.innerWidth, window.innerHeight);
});

const clock = new THREE.Clock();
function animate() {
  requestAnimationFrame(animate);
  const dt = clock.getDelta();

  if (autoSpin) {
    knotMesh.rotation.x += dt * 0.45;
    knotMesh.rotation.y += dt * 0.7;
    cageMesh.rotation.y -= dt * 0.25;
  }
  stars.rotation.y += dt * 0.04;

  controls.update();
  renderer.render(scene, camera);
}

console.log('Three.js WebGL 3D berjaya dimulakan! Versi:', THREE.REVISION);
animate();"""
                )
            )
        )
    )
}
