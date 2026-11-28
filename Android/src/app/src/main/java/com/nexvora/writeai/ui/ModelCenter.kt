package com.nexvora.writeai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.writeai.engine.ModelCategory
import com.nexvora.writeai.engine.WriteAiViewModel
import com.nexvora.writeai.engine.categoryOf

@Composable
fun ModelCenterScreen(
  vm: WriteAiViewModel,
  mm: ModelManagerViewModel,
  onBack: (() -> Unit)?,
  title: String = "LLM Model Download",
  footerAction: (@Composable () -> Unit)? = null,
) {
  val ui by mm.uiState.collectAsState()
  val prefs by vm.prefs.collectAsState()
  val models = remember(ui.tasks) { vm.catalog() }
  var message by remember { mutableStateOf<String?>(null) }
  var deleting by remember { mutableStateOf<Model?>(null) }
  val defaultName = prefs?.get("default_model").orEmpty()
  val selectedName = vm.selectedModel()?.name ?: defaultName

  ScreenScaffold(title, onBack) {
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        val installed = models.filter { ui.modelDownloadStatus[it.name]?.status == ModelDownloadStatusType.SUCCEEDED }
        val used = installed.sumOf { it.downloadInfo.sizeInBytes }
        GlassCard(Modifier.fillMaxWidth()) {
          Text("Download AI Model", color = NV.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(4.dp))
          Text("Choose a model to power NexVora WriteAI. Writing runs fully on your device — no API key, no cloud.", color = NV.TextDim, fontSize = 13.sp)
          Spacer(Modifier.height(10.dp))
          Text("Storage: ${installed.size} installed • ${formatBytes(used)} used • ${formatBytes(vm.freeStorageBytes())} free", color = NV.Accent, fontSize = 12.sp)
          Text("Wi‑Fi recommended for faster downloads.", color = NV.TextDim, fontSize = 12.sp)
        }
      }
      message?.let { m -> item { GlassCard(Modifier.fillMaxWidth()) { Text(m, color = NV.Danger, fontSize = 13.sp) } } }
      if (models.isEmpty()) {
        item { GlassCard(Modifier.fillMaxWidth()) { Text(if (ui.loadingModelAllowlistError.isNotEmpty()) ui.loadingModelAllowlistError else "Loading model catalog…", color = NV.TextDim) } }
      }
      for (cat in ModelCategory.values()) {
        val inCat = models.filter { categoryOf(it.name) == cat }
        if (inCat.isEmpty()) continue
        item {
          Column {
            Text(cat.title, color = NV.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(cat.blurb, color = NV.TextDim, fontSize = 12.sp)
          }
        }
        items(inCat, key = { it.name }) { model ->
          ModelCard(vm, mm, model, selected = model.name == selectedName, onMessage = { message = it }, onDelete = { deleting = model })
        }
      }
      footerAction?.let { f -> item { f() } }
    }
  }

  deleting?.let { m ->
    AlertDialog(
      onDismissRequest = { deleting = null },
      title = { Text("Delete ${m.name}?") },
      text = { Text("This frees ${formatBytes(m.downloadInfo.sizeInBytes)} of storage. You can download it again later.") },
      confirmButton = { TextButton(onClick = { vm.delete(m); deleting = null }) { Text("Delete", color = NV.Danger) } },
      dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun ModelCard(
  vm: WriteAiViewModel,
  mm: ModelManagerViewModel,
  model: Model,
  selected: Boolean,
  onMessage: (String?) -> Unit,
  onDelete: () -> Unit,
) {
  val ui by mm.uiState.collectAsState()
  val initSt by model.initStatusFlow.collectAsState()
  val st = ui.modelDownloadStatus[model.name]
  val type = st?.status ?: ModelDownloadStatusType.NOT_DOWNLOADED
  val installed = type == ModelDownloadStatusType.SUCCEEDED
  var loadError by remember { mutableStateOf<String?>(null) }
  val memLow = mm.isModelMemoryLow(model)

  GlassCard(Modifier.fillMaxWidth(), selected = selected && installed) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(if (selected && installed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
        tint = if (selected && installed) NV.Accent else NV.TextDim, modifier = Modifier.size(22.dp))
      Spacer(Modifier.size(10.dp))
      Column(Modifier.weight(1f)) {
        Text(model.name, color = NV.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        val ram = model.minDeviceMemoryInGb?.let { " • ${it} GB RAM min" } ?: ""
        Text("${formatBytes(model.downloadInfo.sizeInBytes)}$ram", color = NV.TextDim, fontSize = 12.sp)
      }
      if (selected && installed) Text("DEFAULT", color = NV.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    if (memLow) {
      Spacer(Modifier.height(6.dp))
      Text("This device may not have enough memory for this model.", color = NV.Danger, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))

    when (type) {
      ModelDownloadStatusType.IN_PROGRESS -> {
        val total = st?.totalBytes?.takeIf { it > 0 } ?: model.downloadInfo.sizeInBytes
        val frac = if (total > 0) (st!!.receivedBytes.toFloat() / total).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth(), color = NV.Accent, trackColor = Color.White.copy(alpha = 0.1f))
        Spacer(Modifier.height(6.dp))
        val speed = if ((st?.bytesPerSecond ?: 0) > 0) " • ${formatBytes(st!!.bytesPerSecond)}/s" else ""
        Text("${(frac * 100).toInt()}% • ${formatBytes(st?.receivedBytes ?: 0)} of ${formatBytes(total)}$speed", color = NV.TextDim, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        SoftButton("Cancel", onClick = { vm.cancelDownload(model) }, icon = Icons.Outlined.Close)
      }
      ModelDownloadStatusType.UNZIPPING -> Text("Installing model…", color = NV.Accent, fontSize = 13.sp)
      ModelDownloadStatusType.PARTIALLY_DOWNLOADED -> {
        val total = st?.totalBytes?.takeIf { it > 0 } ?: model.downloadInfo.sizeInBytes
        Text("Download paused • ${formatBytes(st?.receivedBytes ?: 0)} of ${formatBytes(total)}", color = NV.TextDim, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          SoftButton("Resume", onClick = { onMessage(vm.download(model)) }, icon = Icons.Outlined.PlayArrow)
          SoftButton("Discard", onClick = { vm.cancelDownload(model) }, icon = Icons.Outlined.Close, danger = true)
        }
      }
      ModelDownloadStatusType.SUCCEEDED -> {
        when (initSt) {
          is Model.InitializationStatus.Initializing -> {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = NV.Accent, trackColor = Color.White.copy(alpha = 0.1f))
            Spacer(Modifier.height(6.dp))
            Text("Loading model into memory…", color = NV.Accent, fontSize = 12.sp)
          }
          is Model.InitializationStatus.Initialized -> Text("Installed • Ready in memory", color = NV.Success, fontSize = 12.sp)
          is Model.InitializationStatus.Failed -> Text("Load failed: ${(initSt as Model.InitializationStatus.Failed).error.message ?: "unknown error"}", color = NV.Danger, fontSize = 12.sp)
          else -> Text("Installed", color = NV.Success, fontSize = 12.sp)
        }
        loadError?.let { Text(it, color = NV.Danger, fontSize = 12.sp) }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!selected) SoftButton("Use this model", onClick = { vm.setDefaultModel(model) }, icon = Icons.Outlined.CheckCircle)
          if (initSt !is Model.InitializationStatus.Initialized && initSt !is Model.InitializationStatus.Initializing)
            SoftButton("Load", onClick = { loadError = null; vm.loadModel(model) { loadError = it } }, icon = Icons.Outlined.PlayArrow)
          SoftButton("Delete", onClick = onDelete, icon = Icons.Outlined.Delete, danger = true)
        }
      }
      else -> {
        if (type == ModelDownloadStatusType.FAILED && !st?.errorMessage.isNullOrBlank()) {
          Text(st!!.errorMessage, color = NV.Danger, fontSize = 12.sp)
          Spacer(Modifier.height(6.dp))
        }
        GradientButton(
          if (type == ModelDownloadStatusType.FAILED) "Retry Download" else "Download Model",
          onClick = { onMessage(vm.download(model)) },
          icon = if (type == ModelDownloadStatusType.FAILED) Icons.Outlined.Refresh else Icons.Outlined.Download,
        )
      }
    }
  }
}
