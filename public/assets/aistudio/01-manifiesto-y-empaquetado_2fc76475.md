# 01 — Manifiesto, identidad y empaquetado

**Artifact analizado:** `ar.tvplayer.tv_5.3.3-5332_2arch_1dpi_083e0dcc43e3c40f06c50bfe2fbb9051_apkmirror.com.apkm`
**Método:** REA (inventario de archive y decode de recursos) + apktool 3.0.1 (decodificación local con smali). El APK **no fue ejecutado**.

---

## 1. Identidad del artifact

| Campo | Valor observado | Evidencia |
|---|---|---|
| Formato externo | `.apkm` (bundle ZIP de APKs divididos, APKMirror v5) | `info.json` (`apkm_version: 5`); REA `open_binary` → `format: zip` |
| SHA-256 del bundle | `d412e990fdcf71c850ebac2e22bfe0e1f54f04ada9a77b52ad7e59410ac1e763` | REA `open_binary` |
| Tamaño del bundle | 9.605.330 bytes | inventario REA, raíz `.` |
| Nombre de la app | TiviMate IPTV Player (Android TV) | `info.json` → `app_name`, `apk_title` |
| Package | `ar.tvplayer.tv` | `AndroidManifest.xml` línea 2; `info.json` → `pname` |
| Versión | 5.3.3 (`versionName`), 5332 (`versionCode`) | `AndroidManifest.xml` vía decode (`metadata`); `info.json` |
| Fecha de publicación declarada | 2026-06-23 20:42:16 | `info.json` → `post_date` |
| Variante | `(arm64-v8a + arm-v7a) (320dpi) (Android 6.0+)` | `info.json` → `variant` |
| Accento de marca | `0088d0` (azul) | `info.json` → `accent_color` |
| Capacidades declaradas | `leanback`, `leanback_standalone` | `info.json` → `capabilities` |
| Origen del paquete | Play Store (`STAMP_TYPE_DISTRIBUTION_APK`, splits requeridos) | `AndroidManifest.xml` líneas 180-184 |
| ID de release / APK (APKMirror) | release 14455303, apk 14455302, derived apk id 3 | `info.json`; manifiesto línea 184 |

---

## 2. Contenido del bundle

Inventario completo de las 11 entradas del ZIP (REA `inspect_artifact` → `inventory/occurrences`, evidencia `ev_e25d973a2eb53dabf14de3387fac18149f273718e1121c7d98ff102d86d512e9`; hash verificado en las 11).

| Entrada | Tamaño declarado | Tipo | Rol |
|---|---:|---|---|
| `base.apk` | 10.694.454 | APK | Código, recursos, manifiesto, assets |
| `split_config.arm64_v8a.apk` | 3.404.515 | APK | Bibliotecas nativas ARM64 |
| `split_config.armeabi_v7a.apk` | 3.146.477 | APK | Bibliotecas nativas ARMv7 |
| `split_config.xhdpi.apk` | 67.001 | APK | Recursos de densidad xhdpi (320 dpi) |
| `info.json` | 1.124 | JSON | Metadata de APKMirror |
| `icon.png` | 1.941 | PNG | Icono del bundle |
| `APKM_installer.url` | 58 | texto | Enlace del instalador |
| `META-INF/APKMIRRO.RSA` | 1.597 | firma | Certificado del bundle |
| `META-INF/APKMIRRO.SF` | 663 | firma | Manifiesto de firma |
| `META-INF/MANIFEST.MF` | 542 | firma | Sumas de los archivos firmados |
| `.` (raíz) | 9.605.330 | ZIP | Contenedor |

**Nota de verifiedad:** REA reportó `hash_status: verified` para cada entrada, pero `signature_verification: "not_performed"` en el decode. La autenticidad del firmante **no fue verificada** en este análisis.

---

## 3. Plataforma y compatibilidad

Observado en `AndroidManifest.xml` y `info.json`:

- `minSdkVersion = 23` (Android 6.0) — coincide con `min_api: 23` de `info.json`.
- `targetSdkVersion = 34` (Android 14) — del decode de recursos (`metadata.target_sdk_version`).
- `compileSdkVersion = 37`, `compileSdkVersionCodename = "17"` — declarado literalmente en el manifiesto (línea 2).
- `uses-feature android.software.leanback` **requerido** (línea 3): la app exige modo Android TV.
- `uses-configuration android:reqNavigation="dpad"` (línea 4): navegación con cruceta/direccional.
- `android.hardware.touchscreen` y `android.hardware.microphone` **no requeridos** (líneas 5-6).
- Arquitecturas: `arm64-v8a`, `armeabi-v7a`. Densidad: 320 dpi (`xhdpi`). Idiomas declarados: 30 (`info.json`).
- `requiredSplitTypes="base__abi,base__density"` (línea 2): el installation requiere los splits ABI y de densidad.

### Flags de la aplicación (línea 44)

| Flag | Valor | Implicación observable |
|---|---|---|
| `android:allowBackup` | `false` | Sin backup automático del sistema |
| `android:largeHeap` | `true` | Solicita heap amplio (coherente con listas/EPG grandes) |
| `android:usesCleartextTraffic` | `true` | Permite tráfico HTTP sin cifrar |
| `android:requestLegacyExternalStorage` | `true` | Acceso legacy a almacenamiento externo |
| `android:preserveLegacyExternalStorage` | `true` | Conserva vistas legacy al actualizar |
| `android:extractNativeLibs` | `false` | Carga `.so` directamente desde el APK |
| `android:supportsRtl` | `false` | Sin diseño RTL a pesar de incluir locale `ar` e `iw` |
| `android:banner` / `icon` / `roundIcon` | `@mipmap/banner`, `@mipmap/ic_launcher`, `@mipmap/ic_launcher_round` | Identidad visual de TV y launcher |
| `android:theme` | `@style/APKTOOL_RENAMED_0x7f1403eb` | Tema global (ofuscado) |
| `android:name` | `.ProtectedTvPlayerApplication` (inferido: `ar.tvplayer.tv.ProtectedTvPlayerApplication`) | Application custom |

---

## 4. Permisos declarados

Todos observados literalmente en `AndroidManifest.xml` líneas 3-43. La "finalidad" es **inferida** del nombre y de los componentes/textos del artifact, no de ejecución.

| Permiso | Finalidad inferida |
|---|---|
| `android.permission.INTERNET` | Acceso a listas IPTV, EPG, actualizaciones, imágenes |
| `android.permission.ACCESS_NETWORK_STATE` | Detectar conectividad |
| `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | Importar listas, logs, carpetas de medios (legacy) |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` | Acceso a medios en Android 13+ |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_SPECIAL_USE` | Servicios en primer plano: sincronización, reproducción, "special use" |
| `RECORD_AUDIO` | Búsqueda por voz / captura de audio (inferido; ver cadenas "Búsqueda por voz") |
| `RECEIVE_BOOT_COMPLETED` | Recepción de arranque (`BootReceiver`, declarado `enabled="false"`) |
| `SCHEDULE_EXACT_ALARM` | Recordatorios y grabaciones programadas exactas |
| `SYSTEM_ALERT_WINDOW` | Ventana sobre otras apps (inferido; popup de recordatorio) |
| `com.android.vending.BILLING` | Compras in-app (Premium) |
| `WAKE_LOCK` | Mantener despierto durante reproducción/sincronización |
| `BIND_GET_INSTALL_REFERRER_SERVICE`, `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_AD_ID` | Atribución/ID publicitario (Play Install Referrer, Firebase/Ads) |
| `ar.tvplayer.tv.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declarado, `signature`) | Permiso propio para receivers dinámicos no exportados (AndroidX) |

`<queries>` (líneas 23-36): declara visibilidad para `OPEN_DOCUMENT`, `OPEN_DOCUMENT_TREE`, `InAppBillingService.BIND` y `BillingOverrideService.BIND`.

---

## 5. Componentes declarados (resumen)

El manifiesto registra **27 activities**, **11 services**, **10 receivers** y **2 providers** (conteo verificado parseando `AndroidManifest.xml` como XML; el detalle funcional está en `02-funcionalidades.md` y `03-pantallas-y-navegacion.md`).

Puntos estructurales:

- **Launcher/TV:** `ar.tvplayer.tv.ui.MainActivity` es `exported=true`, `launchMode=singleTop`, `screenOrientation=landscape`, `supportsPictureInPicture=true`, con `MAIN` + `LAUNCHER` + `LEANBACK_LAUNCHER` (líneas 46-52).
- **Popup de recordatorio:** `ReminderPopupActivity` con `excludeFromRecents=true`, `taskAffinity=ar.tvplayer.tv.reminders`, action `ar.tvplayer.tv.action.REMINDER` (líneas 63-68).
- **Restore:** `RestoreBackupActivity` exportado, filtros `VIEW` para esquemas `file`/`content` y MIME `text/plain` / `application/octet-stream` (líneas 70-79).
- **Login:** `com.parse.ui.login.ParseLoginActivity` con `PARSE_LOGIN_ENABLED=true`, email como username, sin campo nombre (líneas 93-97).
- **ScreenOnService:** `foregroundServiceType="specialUse"`, sub-tipo declarado: *"Enables app auto-start on device wake-up for quick access"* (líneas 103-105).
- **BootReceiver:** `enabled="false"` (línea 106) — no activo por defecto según el manifiesto.
- **Phoenix:** `ar.tvplayer.core.util.RestartProcessActivity`, `android:process=":ar.tvplayer.phoenix"` (línea 112).
- **Facturación:** `com.android.billingclient.api.ProxyBillingActivity` y `V2`, meta `com.google.android.play.billingclient.version = 9.1.0` (líneas 135-137).
- **Providers:** `ar.tvplayer.tv.fileprovider` (FileProvider, `grantUriPermissions=true`, `@xml/file_paths`) y `androidx.startup.InitializationProvider` con inicializadores de EmojiCompat, ProcessLifecycle, ProfileInstaller y OkHttp Platform (líneas 54-62).

---

## 6. Dependencias y librerías detectadas

Observado por paquetes en el código descompilado y entradas del manifiesto:

| Librería / subsistema | Evidencia |
|---|---|
| AndroidX (core, lifecycle, work, room, startup, profileinstaller, emoji2, window extensions) | providers/servicios en `AndroidManifest.xml` líneas 53-62, 143-161 |
| Room (incluye `androidx.room3.MultiInstanceInvalidationService`) | manifiesto líneas 155, 159 |
| WorkManager (`SystemForegroundService`, `SystemJobService`) | manifiesto líneas 53, 143-154 |
| OkHttp (`okhttp3.internal.platform.PlatformInitializer`) | manifiesto línea 61 |
| Glide con integración OkHttp | meta `com.bumptech.glide.integration.okhttp3.OkHttpGlideModule` (línea 134) |
| Firebase (Crashlytics, Remote Config, Sessions, Analytics, Installations, ABT, DataTransport) | `ComponentDiscoveryService`, meta líneas 120-133 |
| Google Play Billing 9.1.0 | meta línea 135; activities de ProxyBilling |
| Google Play Install Referrer / Ads services | permisos y `queries` (líneas 31-41) |
| Parse (`com.parse.ui.login.ParseLoginActivity`) | actividad líneas 93-97 |
| Google Mobile Ads / Measurement (`AppMeasurementReceiver`, `AppMeasurementService`, `AppMeasurementJobService`) | líneas 138-140 |
| Android.ext.adservices | `uses-library` opcional, línea 156 |

**Límites:** la presencia de un paquete en smali o en el manifiesto prueba que está *empaquetado/declarado*, no que una función concreta se ejecute en una pantalla determinada.

---

## 7. Decode de recursos (evidencia REA)

| Métrica | Valor |
|---|---|
| Decode (REA `decode_android_resources`, `apktool 3.0.1`) | 817 archivos proyectados, cobertura `partial` |
| Cadenas default (`values/strings.xml`) | 934 proyectadas (1 omitida por markup no soportado) |
| Cadenas `es` | 870 proyectadas (1 omitida por markup) |
| Locale `en` | No existe como carpeta; el default es inglés |
| Archivos decodificados localmente | 7.473 (184 layouts, 5.539 en `smali_classes3`, smali de la app en `smali/`) |
| Evidencia REA | `ev_bcb10d58d12ccbfa5b85174796d32e1f9cda356e3be85e60d573bfca83edbceb` |

**Advertencia de seguridad del proveedor:** REA informó que apktool 3.0.1 precede al fix 3.0.2 de CVE-2026-39973 (las rutas decoded podrían escapar del directorio de salida). El decode se hizo sobre un artifact local provisto por el usuario; se reporta el aviso tal cual sin extrapolar.

---

## 7.1 Verificación criptográfica (añadido con apksigner)

`apksigner verify --print-certs` sobre los cuatro APKs extraídos del bundle:

| APK | Resultado |
|---|---|
| `base.apk` | **Verifies**; v1=true, v2=true, v3=true, v3.1=false, v4=false, SourceStamp=true; 1 firmante |
| `split_config.arm64_v8a.apk` | Firma verificada, mismo certificado |
| `split_config.armeabi_v7a.apk` | Firma verificada, mismo certificado |
| `split_config.xhdpi.apk` | Firma verificada, mismo certificado |

- Firmante: `CN=Alexey Rabets, L=Minsk, C=BY`; SHA-256 del certificado `cafa2c5e0affcc243b4df23d1a69720a78a92412afc210a051b88ca68fca2c5b`; RSA 1024 bits.
- Source Stamp: `CN=Android, OU=Android, O=Google Inc., L=Mountain View, ST=California, C=US`; SHA-256 `3257d599a49d2c961a471ca9843f59d341a405884583fc087df4237b733bbd6d`.
- Herramienta: SDK build-tools 34.0.0 (`AppData\Local\Android\Sdk\build-tools\34.0.0\apksigner.bat`). `aapt2 dump badging` confirmó de forma independiente `package=ar.tvplayer.tv`, `versionCode=5332`, `versionName=5.3.3`, `minSdk=23`, `targetSdk=34`, `reqNavigation=2` y 22 permisos.

Esto sustituye la limitación inicial de REA (`signature_verification: not_performed`): la firma de los cuatro APKs **sí quedó verificada**.

## 8. Límites y lagunas

- No se validó la cadena de confianza del certificado frente a una identidad externa; solo se comprobó la integridad criptográfica y se leyó el DN del firmante.
- No se ejecutó la app: permisos, servicios y flujos están documentados como **declaraciones estáticas**, no como comportamiento observado.
- Los nombres de recursos están ofuscados (`APKTOOL_RENAMED_0x7f...`); las referencias se identifican por ID hexadecimal.
- JADX MCP JAR no está configurado en REA: el análisis de código se hizo leyendo smali, no con decompilación Java. Por eso no hay pseudocódigo Java en esta serie de documentos.
- No se consultó red, ni se instaló el paquete en ningún dispositivo.
