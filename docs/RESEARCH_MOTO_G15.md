# Investigación Técnica: Motorola Moto G15 (`lamu` / XT2521-x)

Este documento resume la arquitectura real de hardware y software del **Motorola Moto G15** (y Moto G15 Power, plataforma `lamu` / `lamul`), qué cuellos de botella limitan realmente el **gaming**, la **edición de video/foto** y la **fotografía**, y qué ajustes tienen efecto **medible y verificable** frente a los mitos/placebos habituales de Internet.

---

## 1. Arquitectura de Hardware Real

| Componente | Especificación verificada | Impacto real en rendimiento |
|---|---|---|
| **Codename / Plataforma** | `lamu` (Moto G15 XT2521-x) / MT6768–MT6769 | MediaTek Helio G81 Extreme (12 nm) |
| **CPU** | 2× Cortex-A75 @ **2.0 GHz** + 6× Cortex-A55 @ **1.7–1.8 GHz** | Bueno para tareas ligeras, sensible al calor y a procesos en segundo plano |
| **GPU** | **ARM Mali-G52 MC2 @ 820 MHz** | **Cuello de botella principal en gaming** (solo 2 núcleos shader moviendo FHD+) |
| **Pantalla** | 6.72" IPS LCD, **1080×2400 (FHD+)**, **60 Hz hardware cap** | 2.59M píxeles por frame. No existe soporte físico de 90 Hz / 120 Hz |
| **RAM** | **4 GB** (base) / **8 GB** (algunas variantes Power/512 GB) LPDDR4X | En 4 GB, Android 15 deja muy poco margen; el *swapping* mata la fluidez |
| **Almacenamiento** | **eMMC 5.1** (128 / 256 / 512 GB) | **Cuello de botella enorme** en carga, escritura de video y **RAM Boost** |
| **Códecs de Video HW** | H.264 / H.265 (HEVC): **2K@30 fps** / **1080p@60 fps** máx. | Editar 4K sin *proxies* satura CPU/RAM y provoca cierres/tirones |
| **Batería / Carga** | 5200 mAh (G15) / 6000 mAh (G15 Power), 18 W | Gran autonomía, pero el chasis plástico/cuero vegano acumula calor bajo carga |
| **Cámara Principal** | **Samsung S5KJNSSQ 50 MP** (binning 12.5 MP = 4080×3072) | Sensor capaz, pero **capado por HAL OEM** |
| **Cámara Frontal** | **SC820CS 8 MP** (3264×2448) | También sin RAW16 de fábrica |
| **Cámara Auxiliar** | **SC520CS 5 MP** (ultra gran angular) | Sin soporte RAW16 en el parche actual |
| **Sistema Operativo** | Android 15 de fábrica | Compatible con Game Mode Interventions, ART dexopt y Shizuku |

---

## 2. Los 4 Cuellos de Botella Reales del Moto G15

### A. Mali-G52 MC2 @ 820 MHz moviendo 1080×2400 (2.59 MP)
Muchos teléfonos de gama de entrada con Helio G81 usan pantallas HD+ (720×1600 = 1.15 MP). El Moto G15 monta **FHD+ (1080×2400 = 2.59 MP)** — **más del doble de píxeles** sobre la misma GPU de 2 núcleos a 820 MHz.
- **Solución real sin root**: **Game Mode Backbuffer Resize** (`device_config put game_overlay <pkg> mode=2,downscaleFactor=0.75` + `cmd game mode performance <pkg>`).
  - Según documentación oficial de Android Developers, reduce hasta un **30% la carga GPU** y **10% el consumo total** (y en cargas *fill-rate bound* con `0.75x`, reduce los píxeles renderizados en **~44%**).
  - `0.85x` → 918×2040 (-28% píxeles)
  - `0.80x` → 864×1920 (-36% píxeles)
  - `0.75x` → 810×1800 (-44% píxeles) — punto dulce gaming
  - `0.70x` → 756×1680 (-51% píxeles) — máximo FPS (mínimo recomendado por Android)

### B. Almacenamiento eMMC 5.1 + Motorola "RAM Boost"
El almacenamiento **eMMC 5.1** tiene latencia aleatoria y ancho de banda mucho menores que LPDDR4X (~10×–20× más lento en lecturas/escrituras aleatorias). Cuando Motorola activa **RAM Boost** (RAM virtual sobre eMMC), Android 15 pagina memoria viva al flash lento generando:
- *Micro-stutters* severos al cambiar entre apps, abrir la cámara o jugar.
- Mayor desgaste físico del chip eMMC.
- **Solución real**: Desactivar **RAM Boost** manualmente en *Ajustes → Sistema → Rendimiento → RAM Boost*, reiniciar, y ejecutar **`sm fstrim`** periódicamente para mantener latencias de escritura saludables (clave al exportar video en CapCut/VN).

### C. Compilación JIT en tiempo de ejecución (4 GB RAM / 2× Cortex-A75)
Las apps actualizadas por Play Store a menudo quedan en estado `verify` o `speed-profile` parcial hasta que el teléfono pasa horas cargando en reposo.
- **Solución real sin root**: Compilación ART AOT **selectiva** con `cmd package compile -m speed -f <pkg>` únicamente para tus **juegos, editores y apps de cámara**. Así se eliminan los tirones del compilador JIT sin llenar la eMMC compilando 200 apps innecesarias.

### D. Cámara HAL (`libmtkcam_metastore.so`) con RAW16 desactivado por Motorola
Hallazgo crítico documentado por la comunidad (`RchrdAriza/moto-g15-raw`):
- Aunque el sensor principal **S5KJNSSQ** y la frontal **SC820CS** soportan captura **RAW16** a nivel de hardware y en el HAL de MediaTek, Motorola eliminó la capacidad `RAW` (`tag 0xc000c`) y la entrada de stream RAW16 (`tag 0xd001c`) en el override OEM dentro de `/vendor/lib64/libmtkcam_metastore.so`.
- Por eso los puertos de **GCam cierran al instante (crash)** en stock: HDR+ requiere frames Bayer RAW.
- **Sin root**: No es posible modificar `/vendor`. `G15 Apex` realiza un escaneo Camera2 en vivo y explica el estado exacto.
- **Con root (KernelSU / Magisk)**: Existe el módulo comunitario [`RchrdAriza/moto-g15-raw`](https://github.com/RchrdAriza/moto-g15-raw) con *bind mount* seguro verificado por SHA-256 (específico para vendor `VVTA35.51-153` — **no** flashear si el hash difiere). Con RAW16 activo, **LMC 8.4 R18F1** funciona en ~13.3 fps RAW16 trasero (GBRG, black level 64, white level 1023) y ~14.8 fps frontal (BGGR).

---

## 3. Matriz Verdad vs. Placebo (Anti-Myth Audit)

| Ajuste / Mito popular | Veredicto | Explicación técnica |
|---|---|---|
| `device_config game_overlay` (`downscaleFactor`) + `cmd game mode performance` | **REAL (Alto impacto)** | Reduce píxeles renderizados en Mali-G52 MC2 hasta ~44%–51%; oficialmente reduce carga GPU y calor |
| `cmd package compile -m speed -f <pkg>` (selectivo) | **REAL (Medio-Alto)** | Compila bytecode DEX a código nativo ARM64; elimina stutters JIT y acelera inicio/UI |
| Desactivar **RAM Boost** (virtual RAM en eMMC 5.1) | **REAL (Alto en 4 GB)** | Evita thrashing I/O en almacenamiento eMMC 5.1 lento y reduce tirones |
| `pm disable-user --user 0` en bloatware OEM/telemetría | **REAL (Medio-Alto)** | Libera RAM residente y wakeups de CPU en 4 GB sin riesgo (100% reversible) |
| `settings put global cached_apps_freezer enabled` | **REAL (Medio)** | Congela procesos en caché (cgroup freezer) reduciendo CPU/interrupciones mientras juegas |
| `sm fstrim` | **REAL (Edición/I/O)** | Recupera bloques libres de la eMMC 5.1 y estabiliza escrituras sostenidas |
| `disable_window_blurs 1` + escalas animación `0.5x` | **REAL (UI/Composición)** | Quita desenfoques costosos en Mali-G52 y agiliza la respuesta percibida (no sube FPS en juegos) |
| `cmd power set-fixed-performance-mode-enabled true` | **PARCIAL / MAL ENTENDIDO** | Según Android Developers, **no es overclock ni rendimiento máximo**: fija un reloj *sostenido* inferior para reducir varianza/picos. Útil solo para estabilidad/benchmark |
| "Desbloquear 90 Hz / 120 Hz" | **FALSO (Placebo)** | El panel IPS LCD del Moto G15 está limitado físicamente a **60 Hz** |
| "Overclock CPU/GPU sin root (ADB/SetEdit)" | **FALSO (Placebo)** | SELinux bloquea escrituras a `/sys` y `/proc/ppm` desde UID 2000 (`shell`) |
| "Forzar 4x MSAA" | **DAÑINO** | Multiplica la carga de fragment shaders en Mali-G52 MC2; desploma FPS y calienta más |
| "Desactivar superposiciones HW (Disable HW Overlays)" | **DAÑINO** | Obliga a la GPU a compositar todas las capas en lugar del compositor DPU/HWC hardware |
| "Limitar procesos en segundo plano a 0" | **DAÑINO** | Obliga a matar y recargar todo constantemente desde eMMC 5.1 lenta |
| "Drivers Turnip / Hexagon DSP en GCam" | **FALSO (Hardware incorrecto)** | Turnip es solo para Qualcomm Adreno; Hexagon DSP es solo Snapdragon. Moto G15 es MediaTek Mali-G52 |
| `build.prop` antiguos (`debug.sf.hw=1`, `ro.HOME_APP_ADJ`, etc.) | **PLACEBO (Obsoletos)** | Ignorados o reemplazados en Android 15 |
| Ajustes de kernel (`vm.swappiness`, `read_ahead_kb`, `ged`/`fpsgo` con **Root**) | **REAL (Solo Root)** | Modificables en runtime si el kernel expone el nodo escribible; el módulo incluye guardas |

---

## 4. Qué es posible según nivel de privilegio

| Capacidad | Sin Root (ADB / Shizuku) | Con Root (Magisk / KernelSU) |
|---|---|---|
| Game Mode Downscaling (`game_overlay`) | Sí | Sí |
| ART AOT `speed` selectivo | Sí | Sí |
| Debloat reversible (`pm disable-user`) | Sí | Sí |
| `cached_apps_freezer`, `disable_window_blurs`, scan Wi-Fi/BLE | Sí | Sí |
| `sm fstrim` & `pm trim-caches` | Sí | Sí |
| Inspección Camera2 API en vivo | Sí | Sí |
| `vm.swappiness`, `dirty_ratio`, `read_ahead_kb`, `iostats` | No | Sí (incluido en `magisk-module/`) |
| MediaTek `ged` / `fpsgo` / `ppm` (cuando existan nodos escribibles) | No | Sí (dinámico con backup) |
| Desbloqueo RAW16 en `/vendor/lib64/libmtkcam_metastore.so` | No | Sí (vía `RchrdAriza/moto-g15-raw` con hash exacto) |

---

## 5. Profundización v2.0.0 (100% Sin Root — Android 15)

| Ajuste no-root (Shizuku / ADB) | Namespace / Comando | Efecto real en Moto G15 (4 GB / eMMC 5.1) |
|---|---|---|
| **Phantom Process Killer OFF** | `settings put global settings_enable_monitor_phantom_procs false` + `device_config put activity_manager max_phantom_processes 2147483647` | Evita cierres `Signal 9` en procesos secundarios (Termux, navegadores pesados, apps multitarea) |
| **App Compaction** | `device_config put activity_manager use_compaction true` | Comprime páginas inactivas en caché en RAM antes de que **LMKD** las mate |
| **Ranuras de caché seguras** | `device_config put activity_manager max_cached_processes 48..64` | Evita cierres prematuros por `TOO_MANY_EMPTY_PROCS` (el tope stock típico es 32; **512 sería dañino** en 4 GB) |
| **Persistencia de flags** | `device_config set_sync_disabled_for_tests persistent` | Evita que Google Play Services revierta las flags (se restaura a `none` en `--profile restore`) |
| **USAP Pool** | `device_config put runtime_native_boot usap_pool_enabled true` | Pre-bifurca procesos Zygote para reducir tiempos de arranque en frío |
| **UFFD Concurrent GC** | `device_config put runtime_native_boot enable_uffd_gc_2 true` | Recolección de basura concurrente moderna con menos micro-tirones |
| **Sin profilers/telemetría interna** | `profcollect_native_boot`, `latency_tracker`, `interaction_jank_monitor`, `activity_starts_logging_enabled` | Reduce CPU e I/O sobre la eMMC 5.1 |
| **AdServices / Privacy Sandbox OFF** | `device_config put adservices global_kill_switch true` (+kill-switches) | Libera CPU/RAM de fondo en Android 15 |
| **Mali-G52 SkiaGL Guard** | `debug.hwui.renderer=skiagl`, `render_dirty_regions=true`, `latch_unsignaled=0` | Estabilidad gráfica y menos tearing diagonal en GPUs MediaTek Mali *(se reinicia en cada reboot; se reaplica en 1 toque con el Quick Settings Tile)* |
| **ART AOT Núcleo UI** | `cmd package compile -m speed -f <SystemUI/Launcher/Teclado/Cámara>` + `pm art cleanup` | Acelera transiciones y arranque de apps clave sin llenar la eMMC |
| **Protección por app** | `dumpsys deviceidle whitelist`, `except-idle-whitelist`, `am set-standby-bucket active`, `RUN_ANY_IN_BACKGROUND allow` | Impide que Android suspenda o congele tus apps críticas |
| **Límite físico honesto: LMKD** | *(kernel Linux)* | **No se puede desactivar sin root** (hacerlo congelaría el sistema en 0 MB libres). Combinar Anti-Phantom + Compaction + Whitelist + Debloat resuelve la mayoría de cierres en 4 GB |
