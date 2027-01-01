# Anime: AnimeFLV HLS/Byse servers and JKAnime episodes 404

Objective: resolve/play AnimeFLV HLS and Byse servers and stop JKAnime 404 errors for episodes/links.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.7.1). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "los servidores HLS y byse marcan , 'could not resolve a direct stream for...'.\njkanime no está cargando episodios ni links , sale un error que dice 'HTTP 404 fetching...'"
S2. HLS: StreamExtractor must accept a valid `#EXTM3U` playlist even if the first media segment preflight is rejected by CDN (allow player to attempt with Referer), so AnimeFLV HLS servers stop saying "Could not resolve...".
S3. Byse/JS-protected hosts: when direct resolution fails but an http embed URL exists, open an in-app WebView player (`AnimeWebPlayerActivity`) with JS/cookies/media playback and the embed's Referer instead of showing "Could not resolve a direct stream".
S4. JKAnime: detail page with no `#proxep`/episode count must return zero episodes (no fabricated E1 causing HTTP 404 fetching .../1/); shows with episodes still list 1..latest.
S5. Build/tests, QA P610 + Shield, commit/push/release v0.7.2 (versionCode 80), HANDOFF + Engram.

## Tasks
T1 (S2-S4): StreamExtractor relax HLS, AnimeWebPlayerActivity + manifest + AnimeViewModel fallback, JKAnime empty episodes.
T2 (S5): tests, QA, release.

## Log
L1 (2027-01-01): request quoted in S1.
L2 (2027-01-01): HLS playlist accepted regardless of first-segment preflight; JKAnime fetchAnimeDetail returns emptyList when maxEp <= 0 (removed maxEp=1 fallback); added `AnimeWebPlayerActivity` (Programmatic WebView: JS/domStorage/mediaPlaybackRequiresUserGesture=false/third-party cookies/fullscreen chrome/back handling, manifest internal + Theme.Player) and AnimeViewModel fallback launching it with embedUrl + referer when resolveDirectStream is null (Byse/Voe/StreamSB/Okru etc.).
L3 (2027-01-01): QA P610: AnimeFLV episode server list (Voe/MP4Upload/HLS) loads; HLS server clicked now resolves (mpv opens HLS URL and requests segments; this environment's CDN returns 403 on segments via Cloudflare, so playback blocked here but resolution no longer says Could not resolve). Byse fallback launched WebView process (in-app). JKAnime empty-episode guard built; release 0.7.2 pending final install.
