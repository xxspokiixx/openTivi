# Anime: JKAnime catalog filter, lazy servers, Skip Intro / Play Next, Back to detail

Objective: hide JKAnime "Por estrenar" from catalog; speed server list (lazy resolve); anime Skip Intro/Play Next; Back returns to the anime detail dialog; test JustPlayer anime playback.
Branch: `feat/ui-ux-overhaul-stremio` (after v0.7.2). Runner: JDK 21 gradle wrapper. QA devices: P610 (`R52RC08JS2E`) and SHIELD (`192.168.100.22:5555`) only.

## Specs
S1. User request (verbatim): "para jkanime no muestres el catalogo 'por estrenar' , muestra los ultimos subidos o algo asi. Tambien verifica con justplayer la reproduccion de anime. en hisense no esta reproduciendo con justplayer\ntarda mucho en hisense en mostrar los servidores.\nimplementa el skip intro y play next como tenemos en las demas secciones.\ncuando le demos back del player queremos regresar a la ventana del anime que estamos viendo por si el server no funciona, actualmente te manda a la pantalla principal del catalogo"
S2. JKAnime directory catalog filters out entries with status `notyet` / estado "Por estrenar"; real recent/airing entries remain, and titles with no episodes show zero episodes (no fake E1).
S3. Anime scrapers return episode servers without eagerly resolving each host (TioAnime/JKAnime/AnimeFLV lazy extraction); direct resolution happens only when a server is tapped, with direct fast paths for YouUpload/MP4Upload and direct m3u8/mp4 URLs.
S4. Anime playback uses openTivi VOD session: Skip Intro (90s window) and Play Next/auto-next (resolves next episode server, preferring the same server name, with WebView fallback); Back from fullscreen returns to the Anime detail dialog of the current title with its servers.
S5. JustPlayer engine anime playback verified; Hisense not available per test constraint.

## Tasks
T1 (S2-S4): implement and test.

## Log
L1 (2027-01-01): quoted in S1.
L2 (2027-01-01): implemented JKAnime notyet filter in parseJkDirectoryHtml; lazy server extraction in TioAnimeScraper/JkAnimeScraper/AnimeFlvScraper (directStreamUrl/streamMimeType null, streamReferer=page URL); StreamExtractor fast paths for direct m3u8/mp4 and YouUpload/MP4Upload (parse og:video/jw file without probing); AnimePlayRequest + TvPlayerViewModel.playAnime/advanceAnimeEpisode (90s introEndMs, next episode metadata, auto-next via onPlaybackEnded and skipToNextEpisode, preferred same server, WebView fallback); AnimeViewModel keeps detail state, reopenDetailAfterPlayback on isVodPlaying false; AnimeScreen accepts AnimePlayRequest/isVodPlaying; MainActivity wires playAnime and isVodPlaying.
L3 (2027-01-01): QA P610: AnimeFLV servers list now appears without waiting for host extraction; JK directory filter/no fake E1 built; P610 devDebug with JustPlayer engine: YouUpload resolution on device was slow/flaky (Cloudflare challenge triggers WebViewFetcher; after timeout falls back to in-app WebView player). JustPlayer engine path itself compiles and uses the shared ExoPlayer pipeline with headers; direct playback from TioAnime was previously verified with mpvRx on 0.7.1. Back-to-detail wiring built; release pending final device check.
