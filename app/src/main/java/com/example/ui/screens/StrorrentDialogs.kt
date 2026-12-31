package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.prefs.AppPreferences
import com.example.strorrent.AddonManager
import com.example.strorrent.RealDebridAuth
import com.example.strorrent.RealDebridDeviceLogin
import com.example.strorrent.StrorrentPrefs
import com.example.strorrent.StrorrentSubtitle
import com.example.strorrent.SubtitleRepository
import com.example.strorrent.TorBoxAuth
import com.example.strorrent.TorBoxDeviceLogin
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.TvSelectableRow
import com.example.ui.theme.FocusableTvBox
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.trackTextInput

/** Strorrent settings: playback, subtitles, torrent tunables. Changes are saved immediately. */
@Composable
fun StrorrentOptionsDialog(
  prefs: StrorrentPrefs,
  globalPrefs: AppPreferences,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var tick by remember { mutableIntStateOf(0) }
  fun changed() { tick++ }
  val s = remember(tick) { prefs.read() }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var rdLogin by remember { mutableStateOf<RealDebridDeviceLogin?>(null) }
  var rdStatus by remember { mutableStateOf("") }
  var rdError by remember { mutableStateOf("") }
  var rdBusy by remember { mutableStateOf(false) }
  var rdJob by remember { mutableStateOf<Job?>(null) }
  var tbLogin by remember { mutableStateOf<TorBoxDeviceLogin?>(null) }
  var tbStatus by remember { mutableStateOf("") }
  var tbError by remember { mutableStateOf("") }
  var tbBusy by remember { mutableStateOf(false) }
  var tbJob by remember { mutableStateOf<Job?>(null) }
  val rdScroll = rememberScrollState()
  LaunchedEffect(rdLogin != null, tbLogin != null) {
    if (rdLogin != null || tbLogin != null) {
      delay(120L)
      rdScroll.animateScrollTo(rdScroll.maxValue)
    }
  }
  DisposableEffect(Unit) {
    onDispose {
      rdJob?.cancel()
      tbJob?.cancel()
    }
  }
  fun cancelRdLogin() {
    rdJob?.cancel()
    rdJob = null
    rdLogin = null
    rdBusy = false
  }
  fun cancelTbLogin() {
    tbJob?.cancel()
    tbJob = null
    tbLogin = null
    tbBusy = false
  }
  fun startRdLogin() {
    rdJob?.cancel()
    rdError = ""
    rdStatus = ""
    rdLogin = null
    rdBusy = true
    rdJob = scope.launch {
      val login = RealDebridAuth.startDeviceLogin()
      if (login == null) {
        rdError = context.getString(R.string.strorrent_rd_login_failed)
        rdBusy = false
        rdJob = null
        return@launch
      }
      rdLogin = login
      val deadline = System.currentTimeMillis() + login.expiresInSec * 1000L
      var connected = false
      while (System.currentTimeMillis() < deadline) {
        delay(login.intervalSec * 1000L)
        val creds = RealDebridAuth.pollCredentials(login.deviceCode) ?: continue
        val tokens = RealDebridAuth.requestToken(creds.first, creds.second, login.deviceCode) ?: continue
        prefs.saveRealDebridOauth(
          tokens.accessToken, tokens.refreshToken, creds.first, creds.second, tokens.expiresInSec,
        )
        val account = RealDebridAuth.accountInfo(tokens.accessToken)
        rdLogin = null
        connected = true
        rdStatus = if (account != null && account.username.isNotBlank()) {
          context.getString(R.string.strorrent_rd_login_connected, account.username)
        } else {
          context.getString(R.string.strorrent_rd_login_connected_generic)
        }
        changed()
        break
      }
      if (!connected) {
        rdLogin = null
        rdError = context.getString(R.string.strorrent_rd_login_failed)
      }
      rdBusy = false
      rdJob = null
    }
  }
  fun startTbLogin() {
    tbJob?.cancel()
    tbError = ""
    tbStatus = ""
    tbLogin = null
    tbBusy = true
    tbJob = scope.launch {
      val login = TorBoxAuth.startDeviceLogin()
      if (login == null) {
        tbError = context.getString(R.string.strorrent_tb_login_failed)
        tbBusy = false
        tbJob = null
        return@launch
      }
      tbLogin = login
      val deadline = System.currentTimeMillis() + login.expiresInSec * 1000L
      var connected = false
      while (System.currentTimeMillis() < deadline) {
        delay(login.intervalSec * 1000L)
        val poll = TorBoxAuth.pollToken(login.deviceCode)
        if (!poll.pending && poll.apiKey.isNullOrBlank()) {
          if (poll.error.isNotBlank()) break
          continue
        }
        val token = poll.apiKey ?: continue
        prefs.torboxKey = token
        val account = TorBoxAuth.accountInfo(token)
        tbLogin = null
        connected = true
        tbStatus = if (account != null && account.email.isNotBlank()) {
          context.getString(R.string.strorrent_tb_login_connected, account.email)
        } else {
          context.getString(R.string.strorrent_tb_login_connected_generic)
        }
        changed()
        break
      }
      if (!connected) {
        tbLogin = null
        tbError = context.getString(R.string.strorrent_tb_login_failed)
      }
      tbBusy = false
      tbJob = null
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = palette.panelBg,
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .fillMaxHeight(0.88f)
        .widthIn(max = 760.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxHeight()
          .padding(18.dp)
          .verticalScroll(rdScroll),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text(
            stringResource(R.string.strorrent_options_title),
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 8.dp))

        OptionChips(
          key = "engine",
          label = stringResource(R.string.strorrent_opt_engine),
          options = listOf(
            stringResource(R.string.strorrent_opt_auto) to (s.engine == "auto"),
            "MPV" to (s.engine == "mpv"),
            "ExoPlayer" to (s.engine == "exo"),
          ),
          onSelect = { index ->
            prefs.enginePreference = listOf("auto", "mpv", "exo")[index]
            changed()
          },
        )
        OptionChips(
          key = "lowram",
          label = stringResource(R.string.strorrent_opt_low_ram),
          options = listOf(
            stringResource(R.string.strorrent_opt_auto) to (s.lowRam == "auto"),
            stringResource(R.string.strorrent_opt_low) to (s.lowRam == "low"),
            stringResource(R.string.strorrent_opt_normal) to (s.lowRam == "normal"),
          ),
          onSelect = { index ->
            prefs.lowRamMode = listOf("auto", "low", "normal")[index]
            changed()
          },
        )
        OptionChips(
          key = "seek",
          label = stringResource(R.string.strorrent_opt_seek_step),
          options = listOf(10, 15, 30, 60).map { "${it}s" to (s.seekStep == it) },
          onSelect = { index ->
            prefs.seekStepSec = listOf(10, 15, 30, 60)[index]
            changed()
          },
        )
        OptionChips(
          key = "nextnotice",
          label = stringResource(R.string.strorrent_opt_next_notification),
          options = listOf(10, 20, 30, 60).map { "${it}s" to (s.nextNotice == it) },
          onSelect = { index ->
            prefs.nextVideoNotificationSec = listOf(10, 20, 30, 60)[index]
            changed()
          },
        )
        ToggleRow(
          label = stringResource(R.string.strorrent_opt_ends_at),
          checked = s.showEndsAt,
          tag = "strorrent_opt_ends_at",
        ) {
          prefs.showEndsAt = !s.showEndsAt
          changed()
        }
        ToggleRow(
          label = stringResource(R.string.strorrent_opt_frame_rate),
          checked = globalPrefs.isAutoFrameRateEnabled,
          tag = "strorrent_opt_frame_rate",
        ) {
          viewModel.prefsRepo.setBoolean("isAutoFrameRateEnabled", !globalPrefs.isAutoFrameRateEnabled)
          changed()
        }
        ToggleRow(
          label = stringResource(R.string.strorrent_opt_passthrough),
          checked = globalPrefs.isAudioPassthroughEnabled,
          tag = "strorrent_opt_passthrough",
        ) {
          viewModel.prefsRepo.setBoolean("isAudioPassthroughEnabled", !globalPrefs.isAudioPassthroughEnabled)
          changed()
        }
        OptionChips(
          key = "connections",
          label = stringResource(R.string.strorrent_opt_connections),
          options = listOf(0, 40, 55, 80, 120).map {
            (if (it == 0) stringResource(R.string.strorrent_opt_auto) else it.toString()) to (s.connections == it)
          },
          onSelect = { index ->
            prefs.btMaxConnections = listOf(0, 40, 55, 80, 120)[index]
            changed()
          },
        )
        OptionChips(
          key = "downlimit",
          label = stringResource(R.string.strorrent_opt_speed_limit),
          options = listOf(0, 1500, 2500, 3500).map {
            (if (it == 0) stringResource(R.string.strorrent_opt_auto) else it.toString()) to (s.downKbps == it)
          },
          onSelect = { index ->
            prefs.btDownloadLimitKbps = listOf(0, 1500, 2500, 3500)[index]
            changed()
          },
        )
        OptionChips(
          key = "prefix",
          label = stringResource(R.string.strorrent_opt_prefix),
          options = listOf(0, 2, 4, 8, 12).map {
            (if (it == 0) stringResource(R.string.strorrent_opt_auto) else it.toString()) to (s.prefixMb == it)
          },
          onSelect = { index ->
            prefs.btPrefixMb = listOf(0, 2, 4, 8, 12)[index]
            changed()
          },
        )
        ToggleRow(
          label = stringResource(R.string.strorrent_opt_seek_priority),
          checked = s.seekPriority,
          tag = "strorrent_opt_seek_priority",
        ) {
          prefs.btSeekPriority = !s.seekPriority
          changed()
        }
        OptionChips(
          key = "sublang",
          label = stringResource(R.string.strorrent_opt_subtitle_lang),
          options = listOf(
            stringResource(R.string.language_es) to (s.subtitleLang == "es"),
            stringResource(R.string.language_en) to (s.subtitleLang == "en"),
          ),
          onSelect = { index ->
            prefs.subtitleLanguage = listOf("es", "en")[index]
            changed()
          },
        )
        TextField(
          value = s.opensubtitlesKey,
          onValueChange = { prefs.opensubtitlesApiKey = it; changed() },
          label = { Text(stringResource(R.string.strorrent_opt_os_key)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("strorrent_opt_os_key").trackTextInput(),
        )
        TextField(
          value = s.realdebridKey,
          onValueChange = {
            prefs.realdebridKey = it
            prefs.clearRealDebridOauth()
            changed()
          },
          label = { Text(stringResource(R.string.strorrent_opt_rd_key)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("strorrent_opt_rd_key").trackTextInput(),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) {
          FocusableTvBox(
            onClick = { if (rdBusy) cancelRdLogin() else startRdLogin() },
            tag = "strorrent_opt_rd_login",
          ) {
            Text(
              stringResource(if (rdBusy) R.string.cancel else R.string.strorrent_rd_connect),
              color = palette.accentLight,
              modifier = Modifier.padding(8.dp),
            )
          }
          if (rdStatus.isNotBlank()) {
            Text(rdStatus, color = palette.accentLight, style = MaterialTheme.typography.bodySmall)
          }
          if (rdError.isNotBlank()) {
            Text(rdError, color = palette.danger, style = MaterialTheme.typography.bodySmall)
          }
        }
        rdLogin?.let { login ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp)
              .background(palette.panelHeaderBg, RoundedCornerShape(8.dp))
              .padding(12.dp),
          ) {
            Text(
              stringResource(R.string.strorrent_rd_login_title),
              color = palette.textPrimary,
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              stringResource(R.string.strorrent_rd_login_instructions, login.verificationUrl),
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              login.userCode,
              color = palette.accentLight,
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.padding(vertical = 6.dp).testTag("strorrent_opt_rd_code"),
            )
            Text(
              stringResource(R.string.strorrent_rd_login_waiting),
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        TextField(
          value = s.torboxKey,
          onValueChange = {
            prefs.torboxKey = it
            changed()
          },
          label = { Text(stringResource(R.string.strorrent_opt_tb_key)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("strorrent_opt_tb_key").trackTextInput(),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) {
          FocusableTvBox(
            onClick = { if (tbBusy) cancelTbLogin() else startTbLogin() },
            tag = "strorrent_opt_tb_login",
          ) {
            Text(
              stringResource(if (tbBusy) R.string.cancel else R.string.strorrent_tb_connect),
              color = palette.accentLight,
              modifier = Modifier.padding(8.dp),
            )
          }
          if (tbStatus.isNotBlank()) {
            Text(tbStatus, color = palette.accentLight, style = MaterialTheme.typography.bodySmall)
          }
          if (tbError.isNotBlank()) {
            Text(tbError, color = palette.danger, style = MaterialTheme.typography.bodySmall)
          }
        }
        tbLogin?.let { login ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp)
              .background(palette.panelHeaderBg, RoundedCornerShape(8.dp))
              .padding(12.dp),
          ) {
            Text(
              stringResource(R.string.strorrent_tb_login_title),
              color = palette.textPrimary,
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              stringResource(R.string.strorrent_tb_login_instructions, login.verificationUrl),
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              login.userCode,
              color = palette.accentLight,
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.padding(vertical = 6.dp).testTag("strorrent_opt_tb_code"),
            )
            Text(
              stringResource(R.string.strorrent_tb_login_waiting),
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

private data class StrorrentOptionValues(
  val engine: String,
  val lowRam: String,
  val seekStep: Int,
  val nextNotice: Int,
  val showEndsAt: Boolean,
  val connections: Int,
  val downKbps: Int,
  val prefixMb: Int,
  val seekPriority: Boolean,
  val subtitleLang: String,
  val opensubtitlesKey: String,
  val realdebridKey: String,
  val torboxKey: String,
)

private fun StrorrentPrefs.read() = StrorrentOptionValues(
  engine = enginePreference,
  lowRam = lowRamMode,
  seekStep = seekStepSec,
  nextNotice = nextVideoNotificationSec,
  showEndsAt = showEndsAt,
  connections = btMaxConnections,
  downKbps = btDownloadLimitKbps,
  prefixMb = btPrefixMb,
  seekPriority = btSeekPriority,
  subtitleLang = subtitleLanguage,
  opensubtitlesKey = opensubtitlesApiKey,
  realdebridKey = realdebridKey,
  torboxKey = torboxKey,
)

@Composable
private fun OptionChips(
  key: String,
  label: String,
  options: List<Pair<String, Boolean>>,
  onSelect: (Int) -> Unit,
) {
  val palette = LocalTvPalette.current
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(label, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEachIndexed { index, (text, selected) ->
        FocusableTvChip(
          selected = selected,
          label = text,
          tag = "strorrent_opt_${key}_$index",
          onClick = { onSelect(index) },
        )
      }
    }
  }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, tag: String, onChange: () -> Unit) {
  TvSelectableRow(
    title = label,
    valueText = stringResource(if (checked) R.string.state_on else R.string.state_off),
    tag = tag,
    onClick = onChange,
  )
}

/** Addon manager: toggle built-ins, remove custom addons, install from a manifest URL. */
@Composable
fun StrorrentAddonsDialog(
  onDismiss: () -> Unit,
  onChanged: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val manager = remember { AddonManager(context) }
  val scope = rememberCoroutineScope()
  var addons by remember { mutableStateOf(manager.load()) }
  var url by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = palette.panelBg,
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .fillMaxHeight(0.86f)
        .widthIn(max = 760.dp),
    ) {
      Column(modifier = Modifier.fillMaxHeight().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text(
            stringResource(R.string.strorrent_addons_title),
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 8.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(addons, key = { it.id }) { addon ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TvSelectableRow(
                title = addon.label,
                subtitle = addon.transportUrl.ifBlank { addon.baseUrl },
                valueText = stringResource(if (addon.enabled) R.string.state_on else R.string.state_off),
                selected = addon.enabled,
                tag = "strorrent_addon_row_${addon.id}",
                onClick = {
                  manager.setEnabled(addon.id, !addon.enabled)
                  addons = manager.load()
                  onChanged()
                },
                modifier = Modifier.weight(1f),
              )
              if (!addon.builtin) {
                FocusableTvBox(
                  onClick = {
                    manager.remove(addon.id)
                    addons = manager.load()
                    onChanged()
                  },
                  tag = "strorrent_addon_remove_${addon.id}",
                  modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                  Text(stringResource(R.string.strorrent_addons_remove), color = palette.danger)
                }
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextField(
            value = url,
            onValueChange = { url = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.strorrent_addons_add_hint)) },
            modifier = Modifier.weight(1f).testTag("strorrent_addon_url").trackTextInput(),
          )
          TextButton(
            onClick = {
              if (busy) return@TextButton
              busy = true
              status = ""
              scope.launch {
                val result = manager.install(url)
                busy = false
                status = if (result.isSuccess) {
                  addons = manager.load()
                  url = ""
                  onChanged()
                  context.getString(R.string.strorrent_addons_synced)
                } else {
                  context.getString(R.string.strorrent_addons_sync_failed)
                }
              }
            },
            enabled = !busy,
          ) {
            Text(stringResource(R.string.strorrent_addons_add_button))
          }
        }
        if (status.isNotBlank()) {
          Text(status, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}

/**
 * Subtitle picker shown inside the fullscreen modal for every VOD playback: searches the built-in
 * OpenSubtitles v3 addon (English/Spanish only) plus subtitle addons, applies the selection and
 * remembers the per-video delay.
 */
@Composable
fun StrorrentSubtitlesPanel(
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val session = uiState.session
  val prefs = remember { StrorrentPrefs(context) }
  val repository = remember { SubtitleRepository(context) }
  val videoKey = session.subtitleVideoKey
  var loading by remember { mutableStateOf(false) }
  var results by remember { mutableStateOf<List<StrorrentSubtitle>>(emptyList()) }
  var offsetMs by remember(videoKey) { mutableLongStateOf(viewModel.strorrentSubtitleOffset(videoKey)) }

  LaunchedEffect(videoKey, session.subtitleTitle, session.subtitleSeason, session.subtitleEpisode) {
    loading = true
    results = runCatching {
      repository.searchFor(
        titles = listOf(session.subtitleTitle, session.subtitleAltTitle).filter { it.isNotBlank() },
        year = session.subtitleYear,
        type = session.subtitleType,
        imdbId = session.subtitleImdbId,
        season = session.subtitleSeason,
        episode = session.subtitleEpisode,
        prefs = prefs,
      )
    }.getOrElse { emptyList() }
    loading = false
  }

  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        stringResource(R.string.strorrent_subtitles_offset, offsetMs),
        color = palette.textSecondary,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.weight(1f),
      )
      FocusableTvChip(
        selected = false,
        label = "-500 ms",
        tag = "strorrent_sub_minus",
        onClick = {
          offsetMs -= 500
          viewModel.setStrorrentSubtitleOffset(videoKey, offsetMs)
        },
      )
      FocusableTvChip(
        selected = false,
        label = "+500 ms",
        tag = "strorrent_sub_plus",
        onClick = {
          offsetMs += 500
          viewModel.setStrorrentSubtitleOffset(videoKey, offsetMs)
        },
      )
      FocusableTvChip(
        selected = false,
        label = "0",
        tag = "strorrent_sub_reset",
        onClick = {
          offsetMs = 0L
          viewModel.setStrorrentSubtitleOffset(videoKey, 0L)
        },
      )
    }
    if (loading) {
      Text(stringResource(R.string.strorrent_subtitles_loading), color = palette.textSecondary)
    } else if (results.isEmpty()) {
      Text(stringResource(R.string.strorrent_subtitles_empty), color = palette.textSecondary)
    }
    LazyColumn(modifier = Modifier.fillMaxWidth().height(230.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      item(key = "none") {
        TvSelectableRow(
          title = stringResource(R.string.strorrent_subtitle_none),
          tag = "strorrent_sub_none",
          onClick = {
            viewModel.applyStrorrentSubtitle(null)
            onDismiss()
          },
        )
      }
      itemsIndexed(results, key = { index, sub -> "${sub.provider}:${sub.id}:$index" }) { index, sub ->
        TvSelectableRow(
          title = "${sub.language.uppercase()} • ${sub.label}",
          subtitle = sub.provider,
          tag = "strorrent_sub_$index",
          onClick = {
            viewModel.applyStrorrentSubtitle(sub)
            onDismiss()
          },
        )
      }
    }
  }
}
