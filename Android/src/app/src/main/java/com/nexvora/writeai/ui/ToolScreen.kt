package com.nexvora.writeai.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexvora.writeai.data.LANGUAGES
import com.nexvora.writeai.data.TONES
import com.nexvora.writeai.data.toolById
import com.nexvora.writeai.engine.WriteAiViewModel

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
  val shape = RoundedCornerShape(50)
  Text(
    text, color = if (selected) Color.White else NV.TextDim, fontSize = 13.sp,
    modifier = Modifier.clip(shape)
      .background(if (selected) NV.Primary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f), shape)
      .border(1.dp, if (selected) NV.Accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f), shape)
      .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 8.dp),
  )
}

@Composable
fun nvFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = NV.Accent, unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
    cursorColor = NV.Accent, focusedContainerColor = Color.White.copy(alpha = 0.04f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
    focusedPlaceholderColor = NV.TextDim, unfocusedPlaceholderColor = NV.TextDim,
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolScreen(vm: WriteAiViewModel, toolId: String, onBack: () -> Unit, onOpenModels: () -> Unit) {
  val tool = toolById(toolId)
  if (tool == null) { onBack(); return }
  LaunchedEffect(toolId) { if (vm.gen.value.toolId != toolId) vm.openTool(tool) }
  val g by vm.gen.collectAsState()
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val ready = g.toolId == toolId

  ScreenScaffold(tool.title, onBack) {
    Column(
      Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(iconFor(tool.id), null, tint = NV.Accent, modifier = Modifier.size(34.dp))
        Column {
          Text(tool.title, color = NV.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
          Text(tool.subtitle, color = NV.TextDim, fontSize = 13.sp)
        }
      }

      if (tool.options.size > 1) {
        GlassCard(Modifier.fillMaxWidth()) {
          Text(tool.optionsTitle, color = NV.Text, fontWeight = FontWeight.SemiBold)
          Spacer(Modifier.height(8.dp))
          for (opt in tool.options) {
            val sel = g.optionId == opt.id
            Row(
              Modifier.fillMaxWidth().clickable { vm.update { it.copy(optionId = opt.id) } }.padding(vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              androidx.compose.material3.RadioButton(
                selected = sel, onClick = { vm.update { it.copy(optionId = opt.id) } },
                colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = NV.Accent, unselectedColor = NV.TextDim),
              )
              Text(opt.label, color = if (sel) NV.Text else NV.TextDim, fontSize = 15.sp)
            }
          }
        }
      }

      if (tool.showLanguage) {
        Text("Language", color = NV.TextDim, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          for (l in LANGUAGES) Pill(l, g.language == l) { vm.update { it.copy(language = l) }; vm.setPref("write_language", l) }
        }
        if (g.language.startsWith("Bangla")) {
          Text("Bangla quality depends on the selected model; smaller models may make mistakes. Review the result before using it.", color = NV.TextDim, fontSize = 11.sp)
        }
      }
      if (tool.showTone) {
        Text("Tone", color = NV.TextDim, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          for (t in TONES) Pill(t, g.tone == t) { vm.update { it.copy(tone = t) } }
        }
      }

      OutlinedTextField(
        value = if (ready) g.input else "", onValueChange = { v -> vm.update { it.copy(input = v) } },
        placeholder = { Text(tool.inputHint) }, modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
        colors = nvFieldColors(), shape = RoundedCornerShape(16.dp),
      )

      if (g.generating) {
        GradientButton("Stop", onClick = { vm.stopGeneration() }, icon = Icons.Outlined.Stop)
        WritingLoader(if (g.loadingModel) "Loading model into memory…" else "Writing with on-device AI…")
      } else {
        GradientButton(tool.generateLabel, onClick = { vm.generate(tool) }, icon = Icons.Outlined.AutoAwesome)
      }

      g.error?.let { e ->
        GlassCard(Modifier.fillMaxWidth()) {
          Text(e, color = NV.Danger, fontSize = 13.sp)
          if (g.needsModel) { Spacer(Modifier.height(8.dp)); SoftButton("Open Model Center", onClick = onOpenModels) }
        }
      }

      if (g.output.isNotBlank() || g.generating) {
        Text("Result (editable)", color = NV.TextDim, fontSize = 12.sp)
        OutlinedTextField(
          value = g.output, onValueChange = { v -> vm.update { it.copy(output = v) } },
          modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp), colors = nvFieldColors(), shape = RoundedCornerShape(16.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val has = g.output.isNotBlank() && !g.generating
          SoftButton("Copy", { clipboard.setText(AnnotatedString(g.output)) }, icon = Icons.Outlined.ContentCopy, enabled = has)
          SoftButton("Share", {
            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, g.output) }
            context.startActivity(Intent.createChooser(i, "Share"))
          }, icon = Icons.Outlined.Share, enabled = has)
          SoftButton("Regenerate", { vm.generate(tool) }, icon = Icons.Outlined.Refresh, enabled = !g.generating)
          SoftButton("Save", { vm.saveCurrent(tool) }, icon = Icons.Outlined.Save, enabled = has)
          SoftButton(if (g.isFavorite) "Favorited" else "Favorite", { vm.toggleFavorite(tool) },
            icon = if (g.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, enabled = has)
          SoftButton("Clear", { vm.clearGen() }, icon = Icons.Outlined.Delete, danger = true)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}
