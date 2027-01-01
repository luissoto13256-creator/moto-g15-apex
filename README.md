# G15 Apex v2.0.0 — 100% Sin Root para Motorola Moto G15 (`lamu`)

Suite profunda de optimización **100% SIN ROOT** (vía **Shizuku** por *Depuración inalámbrica* o **ADB** desde PC), **100% offline** (sin permiso `INTERNET`) y **sin placebos**, diseñada para el **Motorola Moto G15 / G15 Power (`lamu` / XT2521-x)** con Android 15, **MediaTek Helio G81 Extreme**, **Mali-G52 MC2 @ 820 MHz**, **4/8 GB LPDDR4X** y **eMMC 5.1**.

---

## Novedades de v2.0.0 (100% Sin Root)

- **Motor Anti-Kill para 4 GB RAM:**
  - Desactiva **Phantom Process Killer** (`settings_enable_monitor_phantom_procs false` + `max_phantom_processes 2147483647` + `set_sync_disabled_for_tests persistent`).
  - Activa **App Compaction** (`use_compaction true`) para comprimir apps en caché antes de que el sistema las cierre.
  - Ajusta **`max_cached_processes`** al punto dulce para 4 GB (**48 o 64**, configurable; nunca 512).
  - **Protección por app ("No matar nunca"):** lista blanca Doze + `except-idle-whitelist` + standby bucket `active` + `RUN_IN_BACKGROUND` / `RUN_ANY_IN_BACKGROUND allow`.
  - **Restricción selectiva ("Ahorrar RAM"):** reduce apps pesadas de fondo sin desinstalarlas.
  - *(Nota honesta: **LMKD** del kernel Linux no puede apagarse sin root ni convendría — si se apagara, Android se congelaría al llegar a 0 MB libres. Anti-Phantom + Compaction + Whitelist + Debloat evitan la mayoría de cierres prematuros.)*
- **Velocidad General y Tiempos de Carga (Nivel Insignia dentro del hardware real):**
  - **USAP Pool (`usap_pool_enabled true`)**: pre-bifurca procesos Zygote para reducir arranques en frío.
  - **UFFD Concurrent GC (`enable_uffd_gc_2 true`)** + `disable_lock_profiling true`.
  - **Telemetría y Privacy Sandbox/AdServices OFF**: apaga `profcollect`, `latency_tracker`, `interaction_jank_monitor`, `activity_starts_logging_enabled` y kill-switches de `adservices`/`ondevicepersonalization`.
  - **ART AOT Núcleo UI (`-m speed`)**: compila `SystemUI`, `Launcher`, `Teclado`, `Ajustes`, `WebView` y `Cámara` + `pm art cleanup` + `bg-dexopt-job` + `sm fstrim` + `pm trim-caches 4096G`.
- **Mali-G52 MC2 Graphics Guard (SkiaGL):**
  - `debug.hwui.renderer skiagl`, `render_dirty_regions true`, `use_buffer_age true`, `latch_unsignaled 0` (evita tearing diagonal en videos MediaTek Mali) y `predict_hwc_composition_strategy 1`.
  - Incluye **Quick Settings Tile (`G15 Apex Boost`)** para reaplicar con **1 toque** tras cada reinicio (ya que `setprop debug.*` no persiste al reiniciar).
- **DNS Privado de Baja Latencia:** `Cloudflare (1.1.1.1)`, `AdGuard DNS` (bloquea rastreadores/anuncios) o `Auto`.
- **Benchmark Real (Antes vs. Después):** mide arranque real (`am start -W` `TotalTime` en ms), jank (`dumpsys gfxinfo`) y RAM libre, guardando la línea base para comparar el delta real.
- **Debloat OEM Reversible 1-Click** (`pm disable-user --user 0` / `pm enable`).
- **Gaming 60 FPS:** `game_overlay` downscaling (`0.70x`–`0.85x`, hasta **-44% a -51% píxeles GPU**), `cmd game mode performance`, ART `speed` y protección anti-kill en juegos.

> **Realismo técnico:** ningún ajuste de software puede convertir físicamente un Helio G81 / eMMC 5.1 / panel IPS 60 Hz en un chip flagship de 3 nm con UFS 4.0 y 120 Hz. Lo que **sí** hace v2.0.0 es eliminar todos los cuellos de botella y frenos de software de Android 15 + Motorola para sacar **el máximo real posible sin root**. Ver matriz completa en [docs/RESEARCH_MOTO_G15.md](docs/RESEARCH_MOTO_G15.md).

---

## Descargas v2.0.0 (100% Sin Root)

- **APK v2.0.0:** [`releases/v2.0.0/G15Apex-v2.0.0.apk`](releases/v2.0.0/G15Apex-v2.0.0.apk) ([SHA-256](releases/v2.0.0/SHA256SUMS.txt))
- **Script Shell / ADB v2.0.0:** [`releases/v2.0.0/g15_apex.sh`](releases/v2.0.0/g15_apex.sh)

*(El directorio [`magisk-module/`](magisk-module/) se conserva solo como archivo opcional heredado de v1.0.0; v2.0.0 no utiliza root en absoluto.)*

---

## Guía Rápida

### Opción A — Desde el teléfono (APK + Shizuku, sin PC ni root)
1. Instala [`G15Apex-v2.0.0.apk`](releases/v2.0.0/G15Apex-v2.0.0.apk) y **Shizuku**.
2. En el Moto G15 activa *Opciones de desarrollador → Depuración inalámbrica* e inicia Shizuku.
3. Abre **G15 Apex v2.0**, toca el badge superior (`SHIZUKU · AUTORIZAR`) y concede el permiso.
4. En **Estado**, pulsa **Activar Modo Insignia Ahora** (o configura cada ajuste en **Insignia**, **Anti-Kill**, **Apps/ART** y **Shell/Bloat**).
5. Añade el mosaico **G15 Apex Boost** en tus Ajustes Rápidos de Android 15 para reaplicar Mali Guard + blurs OFF + `fstrim` tras reiniciar.

### Opción B — Desde PC con ADB (Linux / macOS / Windows)
```bash
# Diagnóstico real (RAM Boost, Anti-Kill, USAP, Compaction, Hz, Camera2)
./scripts/run_from_pc.sh --diag

# Simulación segura sin modificar nada
./scripts/run_from_pc.sh --dry-run --profile flagship

# MODO INSIGNIA total (Anti-Kill + USAP + UFFD GC + AdServices OFF + Mali Guard + AOT + TRIM)
./scripts/run_from_pc.sh --profile flagship

# Solo Anti-Kill para 4 GB (Phantom OFF + Compaction + max_cached 64)
./scripts/run_from_pc.sh --anti-kill on --cached-limit 64

# Gaming 60 FPS (reinicia tus juegos después)
./scripts/run_from_pc.sh --profile gaming --factor 0.75

# Proteger / restringir una app específica
./scripts/run_from_pc.sh --protect com.whatsapp
./scripts/run_from_pc.sh --restrict com.facebook.katana

# DNS baja latencia / bloqueo anuncios
./scripts/run_from_pc.sh --dns cloudflare
./scripts/run_from_pc.sh --dns adguard

# Benchmark real de arranque y jank
./scripts/run_from_pc.sh --bench com.motorola.camera3

# Restaurar todo al estado stock
./scripts/run_from_pc.sh --profile restore
```

En **Windows PowerShell**:
```powershell
.\scripts\run_from_pc.ps1 --diag
.\scripts\run_from_pc.ps1 --profile flagship
.\scripts\run_from_pc.ps1 --profile restore
```

---

## Compilar y verificar

```bash
export ANDROID_HOME=/path/to/android-sdk
./app/build.sh
./tests/test_suite.sh
```

---

## Créditos y Licencias
- Código bajo licencia **MIT** ([LICENSE](LICENSE)).
- Protocolo IPC de Shizuku (`moe.shizuku.server.*`, `BinderContainer`): compatible con [RikkaApps/Shizuku-API](https://github.com/RikkaApps/Shizuku-API) (Apache-2.0).
- Referencia de Game Mode Interventions: [Android Developers](https://developer.android.com/games/optimize/adpf/gamemode/gamemode-interventions).
- Lista base de debloat Motorola: [erwinkramer/motorola-debloat-list](https://github.com/erwinkramer/motorola-debloat-list).
- Referencia Camera HAL / RAW16 (solo informativo, requiere root externo): [RchrdAriza/moto-g15-raw](https://github.com/RchrdAriza/moto-g15-raw).
