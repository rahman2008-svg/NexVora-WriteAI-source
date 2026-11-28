package com.nexvora.writeai.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.writeai.data.LANGUAGES
import com.nexvora.writeai.engine.PREF_AUTOSAVE
import com.nexvora.writeai.engine.PREF_THEME
import com.nexvora.writeai.engine.PREF_WRITE_LANG
import com.nexvora.writeai.engine.WriteAiViewModel

const val APP_VERSION = "1.0.0"

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  Text(title, color = NV.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
  GlassCard(Modifier.fillMaxWidth()) { content() }
}

@Composable
fun SettingsTab(vm: WriteAiViewModel, mm: ModelManagerViewModel, openModels: () -> Unit, openPremium: () -> Unit, openAbout: () -> Unit) {
  val prefs by vm.prefs.collectAsState()
  val ui by mm.uiState.collectAsState()
  val context = LocalContext.current
  var confirmClear by remember { mutableStateOf(false) }
  val lang = prefs?.get(PREF_WRITE_LANG) ?: "English"
  val theme = prefs?.get(PREF_THEME) ?: "Dark Luxury"
  val autosave = prefs?.get(PREF_AUTOSAVE) != "false"
  val models = remember(ui.tasks) { vm.catalog() }
  val installed = models.filter { ui.modelDownloadStatus[it.name]?.status == ModelDownloadStatusType.SUCCEEDED }
  val current = vm.selectedModel()

  Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Settings", color = NV.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)

    Section("Language") {
      Text("Default writing language", color = NV.TextDim, fontSize = 12.sp)
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (l in LANGUAGES) Pill(l, lang == l) { vm.setPref(PREF_WRITE_LANG, l) } }
    }
    Section("Theme") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (t in listOf("Dark Luxury", "Pure Black")) Pill(t, theme == t) { vm.setPref(PREF_THEME, t) } }
    }
    Section("Default AI Model") {
      if (installed.isEmpty()) Text("No model installed yet.", color = NV.TextDim)
      for (m in installed) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(m.name, color = NV.Text, modifier = Modifier.weight(1f))
        Pill(if (current?.name == m.name) "Default" else "Use", current?.name == m.name) { vm.setDefaultModel(m) }
      }
    }
    Section("Model Management") {
      Text("Download, switch and delete on-device AI models.", color = NV.TextDim, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp)); SoftButton("Open Model Center", openModels)
    }
    Section("Storage Management") {
      Text("Models: ${installed.size} installed • ${formatBytes(installed.sumOf { it.downloadInfo.sizeInBytes })}", color = NV.Text, fontSize = 14.sp)
      Text("Free space: ${formatBytes(vm.freeStorageBytes())}", color = NV.TextDim, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SoftButton("Manage models", openModels)
        SoftButton("Clear history", { confirmClear = true }, danger = true)
      }
    }
    Section("Notifications") {
      Text("Download progress and completion alerts use system notifications.", color = NV.TextDim, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp))
      SoftButton("Open notification settings", {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
      })
    }
    Section("Privacy") {
      Text("Writing is generated on your device. Your text is never uploaded, and no analytics are collected. The internet is used only to download AI models.", color = NV.TextDim, fontSize = 13.sp)
      Spacer(Modifier.height(8.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Save results to history automatically", color = NV.Text, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Switch(autosave, { vm.setPref(PREF_AUTOSAVE, it.toString()) }, colors = SwitchDefaults.colors(checkedTrackColor = NV.Primary))
      }
    }
    Section("Membership") {
      Text("Current plan: Free", color = NV.Text); Spacer(Modifier.height(8.dp)); SoftButton("View plans", openPremium)
    }
    Section("About NexVora WriteAI") {
      Text("Version $APP_VERSION", color = NV.TextDim, fontSize = 13.sp); Spacer(Modifier.height(8.dp)); SoftButton("About", openAbout)
    }
    Spacer(Modifier.height(8.dp))
  }
  if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear all history?") },
    text = { Text("This permanently deletes every saved result. Favorites are kept.") },
    confirmButton = { TextButton({ vm.clearHistory(); confirmClear = false }) { Text("Clear", color = NV.Danger) } },
    dismissButton = { TextButton({ confirmClear = false }) { Text("Cancel") } })
}

@Composable
fun PremiumScreen(onBack: () -> Unit) {
  var showInfo by remember { mutableStateOf(false) }
  data class Plan(val name: String, val status: String, val features: List<String>, val current: Boolean)
  val plans = listOf(
    Plan("Free", "Your current plan", listOf("All 5 core writing tools", "All advanced AI tools", "On-device AI, no API key", "History & Favorites", "English & Bangla"), true),
    Plan("Premium", "Coming soon", listOf("Everything in Free", "Planned: extra writing templates", "Planned: priority access to new tools"), false),
    Plan("Advanced", "Coming soon", listOf("Everything in Premium", "Planned: advanced workflows", "Planned: early access to new models"), false),
  )
  ScreenScaffold("Premium Membership", onBack) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Choose your plan", color = NV.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
      Text("Paid plans are not available yet, and no payment is taken in this version. Everything listed under Free works today.", color = NV.TextDim, fontSize = 13.sp)
      for (p in plans) GlassCard(Modifier.fillMaxWidth(), selected = p.current) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(p.name, color = NV.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
          Text(p.status, color = if (p.current) NV.Success else NV.Accent, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        for (f in p.features) Text("• $f", color = NV.TextDim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
        if (!p.current) { Spacer(Modifier.height(10.dp)); GradientButton("Upgrade to ${p.name}", { showInfo = true }) }
      }
    }
  }
  if (showInfo) AlertDialog(onDismissRequest = { showInfo = false }, title = { Text("Not available yet") },
    text = { Text("Paid plans are not enabled in this version, so nothing was purchased and your plan is unchanged.") },
    confirmButton = { TextButton({ showInfo = false }) { Text("OK") } })
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  ScreenScaffold("About NexVora WriteAI", onBack) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
      NxLogo(96.dp)
      Text("NexVora WriteAI", color = NV.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
      Text("Write Smarter. Create Better.", color = NV.Secondary, fontSize = 14.sp)
      Spacer(Modifier.height(8.dp))
      GlassCard(Modifier.fillMaxWidth()) {
        Text("Developer: Prince AR Abdur Rahman", color = NV.Text, fontSize = 14.sp)
        Text("Publisher: NexVora Lab's Ofc", color = NV.Text, fontSize = 14.sp)
        Text("Version: $APP_VERSION", color = NV.Text, fontSize = 14.sp)
      }
      Text("Developed by Prince AR Abdur Rahman", color = NV.TextDim, fontSize = 13.sp)
      Text("Published by NexVora Lab's Ofc", color = NV.TextDim, fontSize = 13.sp)
      Text("© 2026 NexVora Lab's Ofc. All Rights Reserved.", color = NV.TextDim, fontSize = 12.sp)
      Spacer(Modifier.height(8.dp))
      SoftButton("Legal notices & licenses", {
        context.startActivity(Intent(context, com.google.android.gms.oss.licenses.OssLicensesMenuActivity::class.java))
      })
    }
  }
}
