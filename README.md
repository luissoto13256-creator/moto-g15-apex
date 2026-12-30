# G15 Apex — Rendimiento Real (Sin Placebos) para Motorola Moto G15 (`lamu`)

Suite completa de optimización **honesta y verificable** diseñada específicamente para el **Motorola Moto G15 / G15 Power (`lamu` / XT2521-x)** con **Android 15**, **MediaTek Helio G81 Extreme (`MT6768`/`MT6769`)**, **Mali-G52 MC2 @ 820 MHz**, **LPDDR4X (4/8 GB)** y almacenamiento **eMMC 5.1**.

Incluye **3 herramientas listas para usar**:
1. **APK nativa `G15Apex-v1.0.0.apk`** — 100% offline (sin permiso `INTERNET`), con integración real **Shizuku (ADB sin root)**, **Root (`su`)** y **generador/exportador ADB**.
2. **Scripts Shell / ADB (`scripts/g15_apex.sh`)** — compatibilidad directa con PC (Linux/macOS/Windows PowerShell), Termux y `rish` con modo `--dry-run`, respaldo y restauración.
3. **Módulo Magisk / KernelSU / APatch (`magisk-module/`)** — ajustes seguros y dinámicos de kernel/VM/eMMC 5.1/MediaTek (`ged`, `fpsgo`, `read_ahead_kb`, `swappiness`) con botón **Action** para rotar entre `balanced` → `gaming` → `editing` **sin desactivar las protecciones térmicas de hardware**.

---

## ¿Por qué el Moto G15 se siente lento? (Investigación real)

- **GPU Mali-G52 MC2 (2 núcleos @ 820 MHz) moviendo FHD+ (1080×2400 = 2.59 MP):** más del doble de carga de píxeles que otros equipos Helio G81 en HD+.
- **Almacenamiento eMMC 5.1 + Motorola RAM Boost:** la RAM virtual sobre eMMC 5.1 es ~10×–20× más lenta que la LPDDR4X y provoca *micro-stutters* continuos en modelos de 4 GB.
- **Panel físico de 60 Hz:** cualquier app o comando que prometa "90 Hz / 120 Hz" es **placebo**.
- **Cámara capada por OEM:** Motorola desactiva `RAW16` en `/vendor/lib64/libmtkcam_metastore.so`, motivo por el que GCam se cierra al abrir sin root.

Lee el análisis técnico completo y la matriz **Verdad vs. Placebo** en [docs/RESEARCH_MOTO_G15.md](docs/RESEARCH_MOTO_G15.md).

---

## Lo que SÍ hace G15 Apex (Cero Placebos)

| Perfil | Acciones reales aplicadas |
|---|---|
| **Gaming Competitivo** | `device_config put game_overlay` (`0.70x`–`0.85x`, hasta **-44% a -51% píxeles GPU** y ~30% menos carga según Android Developers) + `cmd game mode performance` + compilación ART AOT `-m speed` selectiva en juegos + `cached_apps_freezer enabled` + sin blurs ni escaneo Wi-Fi/BLE en segundo plano + `sm fstrim`. *(El Modo Reloj Fijo `set-fixed-performance-mode-enabled` es opcional y se documenta honestamente como estabilidad/anti-picos, NO overclock).* |
| **Edición & Render** | Conserva resolución nativa **1080×2400** (sin downscale) en CapCut/VN/Alight/Lightroom + compilación ART `-m speed` + `sm fstrim` para escrituras eMMC 5.1 sostenidas + aviso de tope HW MediaTek (**2K@30 / 1080p@60**). |
| **Fotografía & Cámara** | Escaneo **Camera2 API en vivo** (nivel HW, exposición manual, FPS, y detección real de `RAW16`) + ART `-m speed` en cámara/editores + guía verificada para **LMC 8.4 R18F1** (`RAW16`, Hexagon DSP `OFF`, Black Level `64`, `pref_vfres_key="1"`). |
| **RAM / Debloat Reversible** | Detector de **RAM Boost / swap** + acceso directo a Ajustes + `sm fstrim` + deshabilitación reversible (`pm disable-user --user 0`) de bloatware OEM/telemetría verificado en Motorola Android 15. |
| **Root (Magisk / KernelSU)** | Ajuste dinámico y respaldado de `vm.swappiness`, `vfs_cache_pressure`, `dirty_ratio`, `read_ahead_kb`, `iostats` y nodos MediaTek `ged`/`fpsgo` **únicamente si el kernel los expone como escribibles**. |

---

## Guía Rápida

### Opción A — APK en el teléfono (recomendada, sin PC tras iniciar Shizuku)
1. Descarga [`G15Apex-v1.0.0.apk`](releases/v1.0.0/G15Apex-v1.0.0.apk) (53 KB, [checksums](releases/v1.0.0/SHA256SUMS.txt)) e instálala.
2. *(Opcional pero recomendado)* Instala e inicia **Shizuku** mediante *Depuración inalámbrica* (Android 15 no necesita root ni PC).
3. Abre **G15 Apex**, toca el badge superior derecho (`SHIZUKU · AUTORIZAR`) y concede el permiso.
4. En **Estado**, revisa tu RAM, swap/RAM Boost, temperatura, Hz reales y capacidad Camera2/RAW16.
5. Ve a **Perfiles**, elige el factor de downscale (`0.75x` recomendado = `810×1800`, `-44%` píxeles GPU) y aplica.
   - Si usas el perfil Gaming, **reinicia el juego** para que Android aplique el redimensionado del backbuffer.

> **Privacidad:** `G15Apex.apk` **NO** declara el permiso `android.permission.INTERNET`. No envía telemetría ni muestra anuncios.

### Opción B — Desde PC con ADB (Linux / macOS / Windows)
```bash
# Diagnóstico completo (sin modificar nada)
./scripts/run_from_pc.sh --diag

# Vista previa segura (dry-run)
./scripts/run_from_pc.sh --dry-run --profile gaming --factor 0.75

# Aplicar Gaming (reinicia tus juegos después)
./scripts/run_from_pc.sh --profile gaming --factor 0.75

# Aplicar Edición & Render
./scripts/run_from_pc.sh --profile editing

# Aplicar por juego específico
./scripts/run_from_pc.sh --downscale 0.75 --pkg com.dts.freefiremax
./scripts/run_from_pc.sh --compile-speed com.dts.freefiremax

# Revisar / aplicar / revertir debloat OEM reversible
./scripts/run_from_pc.sh --debloat-check
./scripts/run_from_pc.sh --debloat-apply
./scripts/run_from_pc.sh --debloat-restore

# Restaurar todo al estado original
./scripts/run_from_pc.sh --profile restore
```

En **Windows PowerShell**:
```powershell
.\scripts\run_from_pc.ps1 --diag
.\scripts\run_from_pc.ps1 --profile gaming --factor 0.75
.\scripts\run_from_pc.ps1 --profile restore
```

### Opción C — Root (Magisk / KernelSU / APatch)
1. Flashea [`G15-Apex-Magisk-v1.0.0.zip`](releases/v1.0.0/G15-Apex-Magisk-v1.0.0.zip) (3.8 KB).
2. El instalador verifica `lamu` / `mt6768` / `mt6769` antes de instalar.
3. Inicia en modo `balanced`. Pulsa el botón **Action** dentro de Magisk/KernelSU para alternar `balanced` → `gaming` → `editing`.
4. Revisa el registro real en `/data/adb/modules/g15_apex/applied.log`.
5. **Desbloqueo RAW16 para GCam:** este repositorio **no** redistribuye binarios propietarios de vendor. Si deseas habilitar `RAW16` en `/vendor/lib64/libmtkcam_metastore.so` (solo con build `VVTA35.51-153` exacto verificado por SHA-256), usa el proyecto comunitario [`RchrdAriza/moto-g15-raw`](https://github.com/RchrdAriza/moto-g15-raw) junto con [scripts/gcam/G15_LMC84_R18F1_VERIFIED_SETTINGS.txt](scripts/gcam/G15_LMC84_R18F1_VERIFIED_SETTINGS.txt).

---

## Compilar desde código fuente

No se requieren descargas de Gradle ni Maven — compila con Android SDK puro (`aapt2`, `aidl`, `javac`, `d8`, `zipalign`, `apksigner`):

```bash
export ANDROID_HOME=/path/to/android-sdk
./app/build.sh
# Salida: app/build/G15Apex-v1.0.0.apk
```

Ejecutar pruebas de verificación:
```bash
./tests/test_suite.sh
```

---

## Créditos y Licencias

- Licencia del código de este proyecto: **MIT** ([LICENSE](LICENSE)).
- Protocolo IPC de Shizuku (`moe.shizuku.server.*`, `moe.shizuku.api.BinderContainer`): compatible con la especificación Apache-2.0 de [RikkaApps/Shizuku-API](https://github.com/RikkaApps/Shizuku-API).
- Documentación de Camera HAL / RAW16 en Moto G15 (`lamu`): referencia al trabajo de [RchrdAriza/moto-g15-raw](https://github.com/RchrdAriza/moto-g15-raw).
- Lista base de debloat Motorola: referencia a [erwinkramer/motorola-debloat-list](https://github.com/erwinkramer/motorola-debloat-list).
- Intervenciones Game Mode y Fixed Performance Mode: documentación oficial de [Android Developers](https://developer.android.com/games/optimize/adpf/gamemode/gamemode-interventions).

> **Nota de seguridad:** Todos los ajustes sin root son reversibles con `--profile restore` / `pm enable`. Los ajustes root conservan los límites térmicos de hardware del SoC MediaTek y no realizan overvolting ni desactivan el apagado de emergencia térmico.
