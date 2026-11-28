package com.nexvora.writeai.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.edge.gallery.R

object NV {
  val Bg = Color(0xFF080714)
  val Surface = Color(0xFF101027)
  val Primary = Color(0xFF702CFF)
  val Secondary = Color(0xFFA855F7)
  val Accent = Color(0xFF00D5FF)
  val Text = Color(0xFFFFFFFF)
  val TextDim = Color(0xFFA9A6C5)
  val Danger = Color(0xFFFF5C7A)
  val Success = Color(0xFF3DDC97)
  val Brand = Brush.horizontalGradient(listOf(Primary, Accent))
  val BrandDiag = Brush.linearGradient(listOf(Primary, Secondary, Accent))
}

@Composable
fun WriteTheme(pureBlack: Boolean = false, content: @Composable () -> Unit) {
  val bg = if (pureBlack) Color.Black else NV.Bg
  MaterialTheme(
    colorScheme = darkColorScheme(
      primary = NV.Primary, secondary = NV.Secondary, tertiary = NV.Accent,
      background = bg, surface = NV.Surface, onBackground = NV.Text, onSurface = NV.Text,
      onPrimary = Color.White, surfaceVariant = NV.Surface, onSurfaceVariant = NV.TextDim,
      error = NV.Danger,
    ),
    content = content,
  )
}

@Composable
fun AppBackground(content: @Composable () -> Unit) {
  Box(
    Modifier.fillMaxSize().background(
      Brush.verticalGradient(listOf(Color(0xFF14083A), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    )
  ) { content() }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  selected: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  val border =
    if (selected) BorderStroke(1.5.dp, NV.BrandDiag) else BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
  var m = modifier.clip(shape).background(Color.White.copy(alpha = if (selected) 0.10f else 0.06f), shape).border(border, shape)
  if (onClick != null) m = m.clickable { onClick() }
  Column(m.padding(16.dp), content = content)
}

@Composable
fun GradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  loading: Boolean = false,
) {
  val shape = RoundedCornerShape(16.dp)
  Box(
    modifier.fillMaxWidth().height(52.dp).clip(shape)
      .background(NV.Brand, shape).alpha(if (enabled) 1f else 0.45f)
      .clickable(enabled = enabled && !loading) { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
      else if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
      Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
  }
}

@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, danger: Boolean = false, enabled: Boolean = true) {
  val shape = RoundedCornerShape(14.dp)
  val c = if (danger) NV.Danger else NV.Text
  Row(
    modifier.clip(shape).background(Color.White.copy(alpha = 0.07f), shape)
      .border(1.dp, Color.White.copy(alpha = 0.12f), shape).alpha(if (enabled) 1f else 0.4f)
      .clickable(enabled = enabled) { onClick() }.padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
  ) {
    if (icon != null) Icon(icon, null, tint = c, modifier = Modifier.size(16.dp))
    Text(text, color = c, fontSize = 13.sp, fontWeight = FontWeight.Medium)
  }
}

@Composable
fun NxLogo(size: Dp = 72.dp) {
  Box(
    Modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
      .background(Brush.linearGradient(listOf(Color(0xFF080714), Color(0xFF2A0F7A))))
      .border(2.dp, NV.BrandDiag, RoundedCornerShape(size * 0.28f)),
    contentAlignment = Alignment.Center,
  ) { Image(painterResource(R.drawable.icon), null, Modifier.size(size * 0.95f)) }
}

@Composable
fun ScreenScaffold(
  title: String,
  onBack: (() -> Unit)? = null,
  actions: @Composable () -> Unit = {},
  content: @Composable () -> Unit,
) {
  AppBackground {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
      Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = Color.White) }
        } else Spacer(Modifier.width(12.dp))
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        actions()
      }
      Box(Modifier.weight(1f)) { content() }
    }
  }
}

/** Animated three-dot "AI is writing" loader. */
@Composable
fun WritingLoader(label: String) {
  val t = rememberInfiniteTransition(label = "loader")
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    for (i in 0..2) {
      val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 150, easing = LinearEasing), RepeatMode.Reverse), label = "d$i")
      Box(Modifier.size(9.dp).alpha(a).background(NV.Brand, CircleShape))
    }
    Text(label, color = NV.TextDim, fontSize = 13.sp)
  }
}

fun iconFor(toolId: String): ImageVector =
  when (toolId) {
    "email" -> Icons.Outlined.Email
    "application" -> Icons.Outlined.Description
    "social" -> Icons.Outlined.Tag
    "grammar" -> Icons.Outlined.Spellcheck
    "rewrite" -> Icons.Outlined.SwapHoriz
    "summarizer" -> Icons.Outlined.Notes
    "blog", "essay", "paragraph" -> Icons.Outlined.Edit
    "story" -> Icons.Outlined.MenuBook
    "cover_letter" -> Icons.Outlined.Description
    "translate" -> Icons.Outlined.Translate
    "tone" -> Icons.Outlined.Tune
    "reply" -> Icons.Outlined.Reply
    else -> Icons.Outlined.AutoAwesome
  }

fun formatBytes(b: Long): String =
  when {
    b >= 1_000_000_000L -> String.format("%.1f GB", b / 1e9)
    b >= 1_000_000L -> String.format("%.0f MB", b / 1e6)
    else -> String.format("%.0f KB", b / 1e3)
  }
