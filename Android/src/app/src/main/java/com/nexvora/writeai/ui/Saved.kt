package com.nexvora.writeai.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexvora.writeai.data.toolById
import com.nexvora.writeai.engine.GenState
import com.nexvora.writeai.engine.WriteAiViewModel
import java.text.DateFormat
import java.util.Date

private fun fmt(t: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(t))

@Composable
fun HistoryTab(vm: WriteAiViewModel, openSaved: (String, Long) -> Unit) {
  val list by vm.history.collectAsState()
  val q by vm.historyQuery.collectAsState()
  var confirmClear by remember { mutableStateOf(false) }
  Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row {
      Text("History", color = NV.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
      if (list.isNotEmpty() || q.isNotBlank()) SoftButton("Clear all", { confirmClear = true }, icon = Icons.Outlined.Delete, danger = true)
    }
    OutlinedTextField(q, { vm.historyQuery.value = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search history") },
      singleLine = true, colors = nvFieldColors(), shape = RoundedCornerShape(16.dp))
    if (list.isEmpty()) Text(if (q.isBlank()) "No history yet. Your saved writing will appear here." else "No results for \"$q\".", color = NV.TextDim)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(list, key = { it.id }) { h ->
        GlassCard(Modifier.fillMaxWidth(), onClick = { openSaved("history", h.id) }) {
          Text("${h.toolTitle} • ${h.optionLabel}", color = NV.Accent, fontSize = 12.sp)
          Text(h.output, color = NV.Text, fontSize = 14.sp, maxLines = 3)
          Spacer(Modifier.height(4.dp))
          Row { Text(fmt(h.createdAt), color = NV.TextDim, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("Delete", color = NV.Danger, fontSize = 12.sp, modifier = Modifier.clickable { vm.deleteHistory(h.id) }.padding(4.dp)) }
        }
      }
    }
  }
  if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("Clear all history?") },
    text = { Text("This permanently deletes every saved result. Favorites are kept.") },
    confirmButton = { TextButton({ vm.clearHistory(); confirmClear = false }) { Text("Clear", color = NV.Danger) } },
    dismissButton = { TextButton({ confirmClear = false }) { Text("Cancel") } })
}

@Composable
fun FavoritesTab(vm: WriteAiViewModel, openSaved: (String, Long) -> Unit) {
  val list by vm.favorites.collectAsState()
  val q by vm.favoriteQuery.collectAsState()
  Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text("Favorites", color = NV.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    OutlinedTextField(q, { vm.favoriteQuery.value = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search favorites") },
      singleLine = true, colors = nvFieldColors(), shape = RoundedCornerShape(16.dp))
    if (list.isEmpty()) Text(if (q.isBlank()) "No favorites yet. Tap Favorite on a result to keep it here." else "No results for \"$q\".", color = NV.TextDim)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(list, key = { it.id }) { f ->
        GlassCard(Modifier.fillMaxWidth(), onClick = { openSaved("favorite", f.id) }) {
          Text("${f.toolTitle} • ${f.optionLabel}", color = NV.Secondary, fontSize = 12.sp)
          Text(f.output, color = NV.Text, fontSize = 14.sp, maxLines = 3)
          Text(fmt(f.createdAt), color = NV.TextDim, fontSize = 11.sp)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedDetailScreen(vm: WriteAiViewModel, type: String, id: Long, onBack: () -> Unit, openTool: (String) -> Unit) {
  val isHistory = type == "history"
  var title by remember { mutableStateOf("Saved writing") }
  var toolId by remember { mutableStateOf("") }
  var optionLabel by remember { mutableStateOf("") }
  var input by remember { mutableStateOf("") }
  var language by remember { mutableStateOf("English") }
  var tone by remember { mutableStateOf("Professional") }
  var text by remember { mutableStateOf("") }
  var loaded by remember { mutableStateOf(false) }
  var missing by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }
  var savedFlag by remember { mutableStateOf(false) }
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current

  LaunchedEffect(type, id) {
    if (isHistory) vm.loadHistory(id)?.let { title = it.toolTitle; toolId = it.toolId; optionLabel = it.optionLabel; input = it.input; language = it.language; tone = it.tone; text = it.output; loaded = true } ?: run { missing = true }
    else vm.loadFavorite(id)?.let { title = it.toolTitle; toolId = it.toolId; optionLabel = it.optionLabel; input = it.input; language = it.language; tone = it.tone; text = it.output; loaded = true } ?: run { missing = true }
  }

  ScreenScaffold(title, onBack) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      if (missing) Text("This item no longer exists.", color = NV.TextDim)
      if (loaded) {
        Text(optionLabel, color = NV.Accent, fontSize = 13.sp)
        if (input.isNotBlank()) { Text("Original input", color = NV.TextDim, fontSize = 12.sp); Text(input, color = NV.TextDim, fontSize = 13.sp, maxLines = 4) }
        OutlinedTextField(text, { text = it; savedFlag = false }, Modifier.fillMaxWidth().heightIn(min = 220.dp), colors = nvFieldColors(), shape = RoundedCornerShape(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SoftButton(if (savedFlag) "Saved" else "Save changes", { if (isHistory) vm.updateHistory(id, text) else vm.updateFavorite(id, text); savedFlag = true }, icon = Icons.Outlined.Save)
          SoftButton("Copy", { clipboard.setText(AnnotatedString(text)) }, icon = Icons.Outlined.ContentCopy)
          SoftButton("Share", {
            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
            context.startActivity(Intent.createChooser(i, "Share"))
          }, icon = Icons.Outlined.Share)
          if (isHistory) SoftButton("Add to Favorites", {
            if (isHistory) vm.favoriteFromHistory(com.nexvora.writeai.data.WritingHistory(id, toolId, title, optionLabel, input, text, language, tone))
          }, icon = Icons.Outlined.FavoriteBorder)
          val tool = toolById(toolId)
          if (tool != null) SoftButton("Reopen in tool", {
            val opt = tool.options.firstOrNull { it.label == optionLabel } ?: tool.options.first()
            vm.openTool(tool, GenState(toolId = tool.id, optionId = opt.id, input = input, language = language, tone = tone, output = text, historyId = if (isHistory) id else null))
            openTool(tool.id)
          }, icon = Icons.Outlined.Edit)
          SoftButton("Delete", { confirmDelete = true }, icon = Icons.Outlined.Delete, danger = true)
        }
      }
    }
  }
  if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete this item?") },
    confirmButton = { TextButton({ if (isHistory) vm.deleteHistory(id) else vm.deleteFavorite(id); confirmDelete = false; onBack() }) { Text("Delete", color = NV.Danger) } },
    dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
}
