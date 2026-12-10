# 11 — Modelo de datos y preferencias reales (dispositivo con root)

**Fecha:** 2026-12-03. **Método:** dispositivo `R52RC08JS2E` con root (Magisk), app en ejecución. Se copiaron `shared_prefs/*.xml`, `TvPlayer.db`, `TvgPrograms.db` y `androidx.work.workdb` a un directorio temporal y se leyeron en modo solo lectura. **No se modificaron** los datos de la app.

> **Privacidad:** se omiten URLs de listas, nombres de canales del usuario y cualquier identificador personal. Solo se documentan esquemas, claves, tipos, valores de configuración y conteos.

---

## 1. SharedPreferences: `ar.tvplayer.tv_preferences.xml`

**Total de entradas: 92.** Todas son OBSERVADAS directamente del archivo. Estas claves resuelven la laguna que los XML de `res/xml/` cifrados dejaban abierta en `06-configuracion-y-preferencias.md`.

### Apariencia, paneles y listas (36)

| Clave | Tipo | Valor |
|---|---|---|
| `dimPastProgramsInChannelsList` | `boolean` | `false` |
| `highlightCurrentChannelInColor` | `boolean` | `true` |
| `highlightCurrentPrograms` | `boolean` | `true` |
| `highlightCurrentProgramsInChannelsList` | `boolean` | `true` |
| `highlightProgressOnly` | `boolean` | `true` |
| `isAnimatedChannelsListPreview` | `boolean` | `true` |
| `isAnimatedChannelsScrolling` | `boolean` | `true` |
| `isInfoPanelCardStyleEnabled` | `boolean` | `false` |
| `isPlayerClockEnabled` | `boolean` | `false` |
| `preferVoiceSearch` | `boolean` | `true` |
| `showAllChannels` | `boolean` | `true` |
| `showAllPlaylists` | `boolean` | `true` |
| `showCatchupIconInChannelsList` | `boolean` | `true` |
| `showChannelNames` | `boolean` | `true` |
| `showChannelNamesInRecent` | `boolean` | `false` |
| `showChannelNumbers` | `boolean` | `true` |
| `showChannelsFromHiddenGroups` | `boolean` | `false` |
| `showClockInInfoPanel` | `boolean` | `true` |
| `showCurrentProgramsInHistory` | `boolean` | `true` |
| `showCurrentTimeIndicatorFullHeight` | `boolean` | `true` |
| `showDateOnClockInInfoPanel` | `boolean` | `true` |
| `showDescriptionWhenSwitchingChannelsOnly` | `boolean` | `true` |
| `showFavoriteChannelsFirst` | `boolean` | `false` |
| `showFavoriteChannelsFirstOnSearch` | `boolean` | `true` |
| `showFavorites` | `boolean` | `true` |
| `showHistoryButton` | `boolean` | `true` |
| `showInfoPanelAtBottom` | `boolean` | `false` |
| `showMediaPropertiesInInfoPanel` | `boolean` | `true` |
| `showMenuHint` | `boolean` | `false` |
| `showPastProgramsWithoutCatchupOnSearch` | `boolean` | `false` |
| `showPlaylistAndGroupNameInInfoPanel` | `boolean` | `true` |
| `showProgramDescriptionInInfoPanel` | `boolean` | `true` |
| `showProgramDescriptionNextToChannels` | `boolean` | `true` |
| `showProgramsNextToChannels` | `boolean` | `true` |
| `showSearchHistory` | `boolean` | `true` |
| `stayOnPlayerChannelsListInPreview` | `boolean` | `true` |

### Otros (14)

| Clave | Tipo | Valor |
|---|---|---|
| `allowNonTvUsage` | `boolean` | `true` |
| `hasMovies` | `boolean` | `true` |
| `hasSeries` | `boolean` | `true` |
| `isInexactLogosMatching` | `boolean` | `false` |
| `prefVersion` | `int` | `1` |
| `recordingsFolder` | `string` | `` |
| `shouldGroupChannelsByPlaylists` | `boolean` | `true` |
| `stayOnChannelsList` | `boolean` | `false` |
| `stayOnPlayerChannelsList` | `boolean` | `false` |
| `switchRateForHighFpsOnly` | `boolean` | `false` |
| `tvPlayerBgMigrationVersion` | `int` | `2` |
| `twoLineChannelTitles` | `boolean` | `false` |
| `twoLineProgramTitles` | `boolean` | `false` |
| `useBackForQuickProgramsReturn` | `boolean` | `true` |

### Reproducción y pantalla (14)

| Clave | Tipo | Valor |
|---|---|---|
| `autoPlayChannelsOnChannelsList` | `boolean` | `false` |
| `autoPlayChannelsOnChannelsListInOverlay` | `boolean` | `false` |
| `autoPlayNextEpisode` | `boolean` | `true` |
| `isAmlogicFixEnabled` | `boolean` | `false` |
| `isAudioPassthroughEnabled` | `boolean` | `false` |
| `isAutoFrameRateEnabled` | `boolean` | `false` |
| `isAutoFrameRateEnabledForVod` | `boolean` | `false` |
| `isTunneledPlaybackEnabled` | `boolean` | `false` |
| `selectSurroundAudioTrackByDefault` | `boolean` | `false` |
| `showBlackScreen` | `boolean` | `false` |
| `showVideoResolution` | `boolean` | `false` |
| `stayOnSearchScreen` | `boolean` | `false` |
| `switchScreenRefreshRate` | `boolean` | `true` |
| `switchScreenResolution` | `boolean` | `false` |

### Guía EPG y sincronización (13)

| Clave | Tipo | Valor |
|---|---|---|
| `autoPlayChannelsOnTvGuide` | `boolean` | `false` |
| `defaultTvgSourceId` | `long` | `1` |
| `isAnimatedTvGuidePreview` | `boolean` | `true` |
| `isLastTvGuideUpdateSuccess` | `boolean` | `true` |
| `isPreviewOnTvGuideEnabled` | `boolean` | `true` |
| `lastTvGuideUpdateChannelCount` | `int` | `4441` |
| `lastTvGuideUpdateTime` | `long` | `1793043089861` |
| `requirePinForTvGuide` | `boolean` | `false` |
| `shouldStoreProgramDescriptions` | `boolean` | `true` |
| `shouldUpdateTvGuideOnAppStart` | `boolean` | `false` |
| `shouldUpdateTvGuideOnPlaylistsChange` | `boolean` | `false` |
| `showTvGuideButton` | `boolean` | `true` |
| `stayOnTvGuideInPreview` | `boolean` | `true` |

### Mapeo de teclas y búsqueda (6)

| Clave | Tipo | Valor |
|---|---|---|
| `useDownInLive` | `boolean` | `false` |
| `useDownUpForVideoSeeking` | `boolean` | `false` |
| `useLeftInLive` | `boolean` | `false` |
| `useLeftRightForVideoSeeking` | `boolean` | `false` |
| `useRwFfPauseInCatchup` | `boolean` | `true` |
| `useRwInLive` | `boolean` | `false` |

### Control parental / PIN (6)

| Clave | Tipo | Valor |
|---|---|---|
| `dontRequireForChannelsOnly` | `boolean` | `false` |
| `requirePinForChannelOptions` | `boolean` | `false` |
| `requirePinForGroupOptions` | `boolean` | `false` |
| `requirePinForPlaylists` | `boolean` | `false` |
| `requirePinForSettings` | `boolean` | `false` |
| `showPastProgramsWithoutCatchupInHistory` | `boolean` | `false` |

### General / arranque (3)

| Clave | Tipo | Valor |
|---|---|---|
| `confirmExitBySecondBack` | `boolean` | `false` |
| `switchToPipOnHome` | `boolean` | `false` |
| `wakeUpOnReminder` | `boolean` | `false` |

### `ar.tvplayer.tv_no_backup.xml`

| Clave | Tipo | Valor |
|---|---|---|
| `lastOptimizeFtsTime` | `long` | `1793043090820` |
| `acceptedTermsOfUseVersion` | `int` | `1` |
| `unscheduledTvGuideUpdateTime` | `long` | `1793577540000` |
| `p30` | `int` | `1` |
| `p40` | `int` | `0` |
| `p10` | `long` | `1796355334956` |
| `p20` | `string` | `` |
| `p11` | `long` | `1796355335943` |
| `prefVersion` | `int` | `1` |
| `tvGuideUpdateCounter` | `long` | `1` |
| `migrateFts` | `boolean` | `false` |
| `lastMaintainEpgTime` | `long` | `1793043090820` |
| `tvgProgramsBgMigrationVersion` | `int` | `1` |

`ar.tvplayer.tv_playlist_categories_prefs.xml` solo contiene `prefVersion=1`.

### Discrepancia UI ↔ SharedPreferences (importante)

Algunos controles mostrados en la UI como apagados tienen valor `true` en SharedPreferences: `shouldStoreProgramDescriptions` (UI: *Store program descriptions* off), `useRwFfPauseInCatchup` (UI: *Use RW/FF/Pause…* off) y `switchScreenRefreshRate` (no visible). Estos controles aparecen con icono de candado porque la cuenta no tiene Premium; **el estado visual de un control bloqueado no es el valor real**. Para valores efectivos, manda SharedPreferences.

---

## 2. Esquemas Room observados

### TvPlayer.db — 39 tablas

Base principal: listas, canales, grupos, VOD, EPG sources, recordatorios, grabaciones e historial.

| Tabla | Filas | Columnas (`nombre:tipo`) |
|---|---:|---|
| `channel_group_links` | 7656 | `id:INTEGER`, `channel_id:INTEGER`, `group_id:INTEGER` |
| `channel_group_options` | 0 | `id:INTEGER`, `type:INTEGER`, `playlist_id:INTEGER`, `group_id:INTEGER`, `custom_group_name:TEXT`, `sorting:INTEGER`, `prev_sorting:INTEGER`, `is_visible:INTEGER`, `is_blocked:INTEGER`, `are_favorites_only:INTEGER`, `use_external_player:INTEGER`, `manual_position:INTEGER`, `tvg_time_offset:INTEGER` |
| `channel_groups` | 67 | `id:INTEGER`, `playlist_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `name:TEXT`, `is_custom:INTEGER`, `position_in_playlist:INTEGER`, `deleted_time:INTEGER` |
| `channel_manual_positions` | 0 | `id:INTEGER`, `channel_id:INTEGER`, `type:INTEGER`, `playlist_id:INTEGER`, `group_id:INTEGER`, `position:INTEGER` |
| `channel_tvg_bindings` | 4441 | `id:INTEGER`, `channel_id:INTEGER`, `tvg_channel_id:INTEGER`, `is_tvg_updated:INTEGER` |
| `channels` | 7656 | `id:INTEGER`, `playlist_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `name:TEXT`, `custom_name:TEXT`, `url:TEXT`, `logo:TEXT`, `original_group_id:INTEGER`, `tvg_id:TEXT`, `tvg_name:TEXT`, `tvg_shift:INTEGER`, `tvg_ch_no:INTEGER`, `drm_scheme:TEXT`, `drm_license_url:TEXT`, `server_timezone:TEXT`, `catchup_type:INTEGER`, `catchup_hours:INTEGER`, `catchup_source:TEXT`, `position_in_playlist:INTEGER`, `position_in_group:INTEGER`, `is_visible:INTEGER`, `is_blocked:INTEGER`, `is_favorite:INTEGER`, `last_turn_on_time:INTEGER`, `last_group_id:INTEGER`, `last_group_type_id:INTEGER`, `last_group_playlist_id:INTEGER`, `watch_time:INTEGER`, `audio_track_selection:TEXT`, `video_track_selection:TEXT`, `closed_captions_selection:TEXT`, `display_mode:INTEGER`, `audio_offset:INTEGER`, `user_tvg_id:TEXT`, `user_tvg_source_id:INTEGER`, `user_tvg_time_offset:INTEGER`, `blocked_tvg_ids:TEXT`, `audio_decoder_priority:INTEGER`, `video_decoder_priority:INTEGER`, `use_external_player:INTEGER`, `deleted_time:INTEGER` |
| `channels_fts` | 7656 | `name:?`, `custom_name:?` |
| `channels_fts_docsize` | 7656 | `docid:INTEGER`, `size:BLOB` |
| `channels_fts_segdir` | 1 | `level:INTEGER`, `idx:INTEGER`, `start_block:INTEGER`, `leaves_end_block:INTEGER`, `end_block:INTEGER`, `root:BLOB` |
| `channels_fts_segments` | 36 | `blockid:INTEGER`, `block:BLOB` |
| `channels_fts_stat` | 1 | `id:INTEGER`, `value:BLOB` |
| `dummy` | 0 | `id:INTEGER`, `column1:INTEGER`, `column2:INTEGER` |
| `episode_last_played_positions` | 0 | `id:INTEGER`, `series_id:INTEGER`, `episode_xc_id:INTEGER`, `position_ms:INTEGER`, `duration_ms:INTEGER` |
| `history_programs` | 0 | `id:INTEGER`, `channel_id:INTEGER`, `program_start_seconds:INTEGER`, `program_stop_seconds:INTEGER`, `program_title:TEXT`, `program_desc:TEXT`, `last_turn_on_time:INTEGER` |
| `last_played_positions` | 0 | `id:INTEGER`, `channel_id:INTEGER`, `program_start_seconds:INTEGER`, `position_ms:INTEGER`, `last_update_time:INTEGER` |
| `movie_categories` | 45 | `id:INTEGER`, `playlist_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `stalker_genre_id:INTEGER`, `stalker_type:TEXT`, `item_count:INTEGER`, `name:TEXT`, `is_visible:INTEGER`, `manual_position:INTEGER`, `position_in_playlist:INTEGER`, `max_movie_added_time:INTEGER`, `deleted_time:INTEGER` |
| `movies` | 22558 | `id:INTEGER`, `playlist_id:INTEGER`, `category_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `stalker_json:TEXT`, `name:TEXT`, `url:TEXT`, `image:TEXT`, `rating:REAL`, `added_time:INTEGER`, `drm_scheme:TEXT`, `drm_license_url:TEXT`, `position_in_category:INTEGER`, `audio_track_selection:TEXT`, `video_track_selection:TEXT`, `closed_captions_selection:TEXT`, `display_mode:INTEGER`, `audio_offset:INTEGER`, `is_favorite:INTEGER`, `last_turn_on_time:INTEGER`, `last_played_position_ms:INTEGER`, `duration_ms:INTEGER`, `deleted_time:INTEGER` |
| `movies_fts` | 22558 | `name:?` |
| `movies_fts_docsize` | 22558 | `docid:INTEGER`, `size:BLOB` |
| `movies_fts_segdir` | 1 | `level:INTEGER`, `idx:INTEGER`, `start_block:INTEGER`, `leaves_end_block:INTEGER`, `end_block:INTEGER`, `root:BLOB` |
| `movies_fts_segments` | 92 | `blockid:INTEGER`, `block:BLOB` |
| `movies_fts_stat` | 1 | `id:INTEGER`, `value:BLOB` |
| `my_programs` | 0 | `id:INTEGER`, `channel_id:INTEGER`, `program_start_seconds:INTEGER`, `program_stop_seconds:INTEGER`, `program_title:TEXT`, `program_desc:TEXT` |
| `playlist_tvg_source_assignments` | 1 | `id:INTEGER`, `playlist_id:INTEGER`, `tvg_source_id:INTEGER`, `priority:INTEGER` |
| `playlists` | 1 | `id:INTEGER`, `name:TEXT`, `url:TEXT`, `is_vod:INTEGER`, `is_enabled:INTEGER`, `auto_update:INTEGER`, `update_interval_hours:INTEGER`, `last_update_time:INTEGER`, `include_tv_channels:INTEGER`, `include_vod:INTEGER`, `is_expanded:INTEGER`, `is_expanded_in_movies:INTEGER`, `is_expanded_in_series:INTEGER`, `tvg_urls:TEXT`, `tvg_shift:INTEGER`, `server_timezone:TEXT`, `expiration_date:INTEGER`, `max_connections:INTEGER`, `channel_count:INTEGER`, `movie_count:INTEGER`, `series_count:INTEGER`, `catchup_type:INTEGER`, `catchup_hours:INTEGER`, `catchup_source:TEXT`, `user_catchup_type:INTEGER`, `user_catchup_hours:INTEGER`, `user_catchup_time_offset:INTEGER`, `is_visible_in_all_channels:INTEGER`, `is_visible_in_all_favorites:INTEGER`, `logos_priority:INTEGER`, `groups_sorting:INTEGER`, `prev_groups_sorting:INTEGER`, `movie_groups_sorting:INTEGER`, `prev_movie_groups_sorting:INTEGER`, `series_groups_sorting:INTEGER`, `prev_series_groups_sorting:INTEGER`, `position:INTEGER`, `stalker_token:TEXT`, `user_agent:TEXT`, `are_new_groups_visible:INTEGER`, `are_new_movie_groups_visible:INTEGER`, `are_new_series_groups_visible:INTEGER` |
| `recordings` | 0 | `id:INTEGER`, `parent_id:INTEGER`, `start_seconds:INTEGER`, `stop_seconds:INTEGER`, `file_path:TEXT`, `channel_id:INTEGER`, `original_channel_name:TEXT`, `program_start_seconds:INTEGER`, `program_stop_seconds:INTEGER`, `program_title:TEXT`, `program_desc:TEXT`, `custom_recording_name:TEXT`, `repeat_rules:TEXT`, `last_played_position_ms:INTEGER`, `status:INTEGER`, `audio_track_selection:TEXT`, `video_track_selection:TEXT`, `closed_captions_selection:TEXT`, `display_mode:INTEGER`, `audio_offset:INTEGER` |
| `reminders` | 0 | `id:INTEGER`, `channel_id:INTEGER`, `program_start_seconds:INTEGER`, `program_stop_seconds:INTEGER`, `program_title:TEXT`, `program_desc:TEXT` |
| `room_master_table` | 1 | `id:INTEGER`, `identity_hash:TEXT` |
| `search_queries` | 0 | `id:INTEGER`, `query:TEXT`, `time:INTEGER` |
| `series` | 2658 | `id:INTEGER`, `playlist_id:INTEGER`, `category_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `stalker_json:TEXT`, `name:TEXT`, `image:TEXT`, `rating:REAL`, `last_modified_time:INTEGER`, `position_in_category:INTEGER`, `audio_track_selection:TEXT`, `video_track_selection:TEXT`, `closed_captions_selection:TEXT`, `display_mode:INTEGER`, `audio_offset:INTEGER`, `is_favorite:INTEGER`, `last_turn_on_time:INTEGER`, `last_episode_xc_id:INTEGER`, `deleted_time:INTEGER` |
| `series_categories` | 13 | `id:INTEGER`, `playlist_id:INTEGER`, `xc_id:INTEGER`, `stalker_id:INTEGER`, `stalker_genre_id:INTEGER`, `stalker_type:TEXT`, `item_count:INTEGER`, `name:TEXT`, `is_visible:INTEGER`, `manual_position:INTEGER`, `position_in_playlist:INTEGER`, `max_series_last_modified_time:INTEGER`, `deleted_time:INTEGER` |
| `series_fts` | 2658 | `name:?` |
| `series_fts_docsize` | 2658 | `docid:INTEGER`, `size:BLOB` |
| `series_fts_segdir` | 1 | `level:INTEGER`, `idx:INTEGER`, `start_block:INTEGER`, `leaves_end_block:INTEGER`, `end_block:INTEGER`, `root:BLOB` |
| `series_fts_segments` | 14 | `blockid:INTEGER`, `block:BLOB` |
| `series_fts_stat` | 1 | `id:INTEGER`, `value:BLOB` |
| `sqlite_sequence` | 12 | `name:?`, `seq:?` |
| `tvg_channels` | 2711 | `id:INTEGER`, `xmltv_channel_id:TEXT`, `icon_url:TEXT`, `tvg_source_id:INTEGER` |
| `tvg_sources` | 1 | `id:INTEGER`, `playlist_id:INTEGER`, `type:INTEGER`, `name:TEXT`, `url:TEXT`, `time_offset:INTEGER`, `etag:TEXT`, `last_modified:TEXT`, `last_file_size:INTEGER`, `last_update_time:INTEGER` |

### TvgPrograms.db — 8 tablas

Programación XMLTV; la tabla `tvg_programs` contiene 171.419 filas en este dispositivo.

| Tabla | Filas | Columnas (`nombre:tipo`) |
|---|---:|---|
| `room_master_table` | 1 | `id:INTEGER`, `identity_hash:TEXT` |
| `sqlite_sequence` | 1 | `name:?`, `seq:?` |
| `tvg_programs` | 171419 | `id:INTEGER`, `tvg_channel_id:INTEGER`, `start_epoch_seconds:INTEGER`, `stop_epoch_seconds:INTEGER`, `title:TEXT`, `desc:TEXT`, `title_length:INTEGER`, `desc_length:INTEGER` |
| `tvg_programs_fts` | 171419 | `title:?` |
| `tvg_programs_fts_docsize` | 171419 | `docid:INTEGER`, `size:BLOB` |
| `tvg_programs_fts_segdir` | 1 | `level:INTEGER`, `idx:INTEGER`, `start_block:INTEGER`, `leaves_end_block:INTEGER`, `end_block:INTEGER`, `root:BLOB` |
| `tvg_programs_fts_segments` | 438 | `blockid:INTEGER`, `block:BLOB` |
| `tvg_programs_fts_stat` | 1 | `id:INTEGER`, `value:BLOB` |

### androidx.work.workdb — 9 tablas

WorkManager; confirma los workers programados.

| Tabla | Filas | Columnas (`nombre:tipo`) |
|---|---:|---|
| `Dependency` | 0 | `work_spec_id:TEXT`, `prerequisite_id:TEXT` |
| `Preference` | 2 | `key:TEXT`, `long_value:INTEGER` |
| `SystemIdInfo` | 1 | `work_spec_id:TEXT`, `generation:INTEGER`, `system_id:INTEGER` |
| `WorkName` | 2 | `name:TEXT`, `work_spec_id:TEXT` |
| `WorkProgress` | 0 | `work_spec_id:TEXT`, `progress:BLOB` |
| `WorkSpec` | 2 | `id:TEXT`, `state:INTEGER`, `worker_class_name:TEXT`, `input_merger_class_name:TEXT`, `input:BLOB`, `output:BLOB`, `initial_delay:INTEGER`, `interval_duration:INTEGER`, `flex_duration:INTEGER`, `run_attempt_count:INTEGER`, `backoff_policy:INTEGER`, `backoff_delay_duration:INTEGER`, `last_enqueue_time:INTEGER`, `minimum_retention_duration:INTEGER`, `schedule_requested_at:INTEGER`, `run_in_foreground:INTEGER`, `out_of_quota_policy:INTEGER`, `period_count:INTEGER`, `generation:INTEGER`, `next_schedule_time_override:INTEGER`, `next_schedule_time_override_generation:INTEGER`, `stop_reason:INTEGER`, `trace_tag:TEXT`, `backoff_on_system_interruptions:INTEGER`, `required_network_type:INTEGER`, `required_network_request:BLOB`, `requires_charging:INTEGER`, `requires_device_idle:INTEGER`, `requires_battery_not_low:INTEGER`, `requires_storage_not_low:INTEGER`, `trigger_content_update_delay:INTEGER`, `trigger_max_content_delay:INTEGER`, `content_uri_triggers:BLOB` |
| `WorkTag` | 3 | `tag:TEXT`, `work_spec_id:TEXT` |
| `android_metadata` | 1 | `locale:TEXT` |
| `room_master_table` | 1 | `id:INTEGER`, `identity_hash:TEXT` |

### Workers programados (`WorkSpec`)

| nombre | estado | clase | intervalo (ms) | tag |
|---|---:|---|---:|---|
| `f1c77b44` | 0 | `ar.tvplayer.core.domain2.PeriodicWorker` | 3600000 | `ar.tvplayer.core.domain2.PeriodicWorker` |
| `341f4f08` | 2 | `ar.tvplayer.core.data.repositories.UpdatePlaylistsWorker` | 0 | `ar.tvplayer.core.data.repositories.UpdatePlaylistsWorker` |

### Datos de configuración no sensibles

- `playlists`: 1 fila — nombre `channs`, `is_vod=0`, `is_enabled=1`, `auto_update=0`, `update_interval_hours=24`, `include_tv_channels=1`, `include_vod=1` (URL redactada).
- `tvg_sources`: 1 fila — fuente XMLTV, `type=1`, `time_offset=0` (URL redactada).
- `room_master_table.identity_hash` de `TvPlayer.db`: `a965950a9bc5f03804c2bb1802ba2c4a`.
- Conteos coherentes con la UI: 7.656 canales, 22.558 películas, 2.658 series, 67 grupos de canales, 2.711 canales XMLTV y 171.419 programas.

---

## 3. Límites

- Los datos provienen de **un dispositivo concreto y una lista de usuario**; no son valores por defecto del APK, salvo cuando coinciden con los resources/declaraciones analizadas.
- Se copiaron los archivos mientras la app estaba abierta; el WAL estaba vacío en el momento de la copia. No se garantiza instantánea transaccional perfecta.
- No se descifró el dex: las clases de dominio se conocen por los nombres de workers y por el manifiesto, no por decompilación.
- Se omitieron deliberadamente URLs, nombres de canales y rutas personales.
