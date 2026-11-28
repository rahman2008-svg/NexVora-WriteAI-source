package com.nexvora.writeai.engine

import android.content.Context
import com.google.ai.edge.gallery.common.processLlmResponse
import com.google.ai.edge.gallery.data.BuiltInTaskId
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.runtime.runtimeHelper
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.google.ai.edge.litertlm.Contents
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

enum class ModelCategory(val title: String, val blurb: String) {
  LIGHTWEIGHT("Lightweight Models", "Smallest download and quickest responses."),
  BALANCED("Balanced Models", "A good mix of writing quality and speed."),
  ADVANCED("Advanced Models", "Best quality for long-form writing; needs a high-memory device."),
}

/** Maps the verified catalog models to the app's three categories. */
fun categoryOf(modelName: String): ModelCategory? =
  when (modelName) {
    "Gemma3-1B-IT" -> ModelCategory.LIGHTWEIGHT
    "Qwen2.5-1.5B-Instruct",
    "Gemma-4-E2B-it" -> ModelCategory.BALANCED
    "Gemma-4-E4B-it" -> ModelCategory.ADVANCED
    else -> null
  }

/** Thin bridge to the existing on-device LiteRT-LM pipeline (no cloud, no API keys). */
class WriteEngine(private val context: Context, private val mm: ModelManagerViewModel) {

  val task: Task?
    get() = mm.getTaskById(BuiltInTaskId.LLM_PROMPT_LAB)

  fun catalog(): List<Model> =
    (task?.models ?: emptyList()).filter { categoryOf(it.name) != null }

  /** Loads the model into memory if it is not loaded yet. Returns an error message or null. */
  suspend fun ensureLoaded(model: Model): String? {
    if (model.instance != null) return null
    val t = task ?: return "AI engine is not ready yet. Please try again in a moment."
    return suspendCancellableCoroutine { cont ->
      mm.initializeModel(
        context = context,
        task = t,
        model = model,
        onDone = { if (cont.isActive) cont.resume(null) },
        onError = { msg -> if (cont.isActive) cont.resume(msg.ifBlank { "Model failed to load." }) },
      )
    }
  }

  /**
   * Runs one generation with a system prompt. [onPartial] receives the full text so far.
   * Returns an error message, or null on success.
   */
  suspend fun generate(
    model: Model,
    systemPrompt: String,
    userInput: String,
    scope: CoroutineScope,
    onPartial: (String) -> Unit,
  ): String? {
    return withContext(Dispatchers.Default) {
      try {
        model.runtimeHelper.resetConversation(
          model = model,
          supportImage = false,
          supportAudio = false,
          systemInstruction = Contents.of(systemPrompt),
        )
        delay(300)
        suspendCancellableCoroutine<String?> { cont ->
          var response = ""
          model.runtimeHelper.runInference(
            model = model,
            input = userInput,
            resultListener = { partial, done, _ ->
              response = processLlmResponse("$response$partial")
              onPartial(response)
              if (done && cont.isActive) cont.resume(null)
            },
            cleanUpListener = { if (cont.isActive) cont.resume(null) },
            onError = { msg -> if (cont.isActive) cont.resume(msg.ifBlank { "Generation failed." }) },
            coroutineScope = scope,
          )
          cont.invokeOnCancellation { model.runtimeHelper.stopResponse(model) }
        }
      } catch (e: Exception) {
        e.message ?: "Generation failed."
      }
    }
  }

  fun stop(model: Model, scope: CoroutineScope) {
    scope.launch(Dispatchers.Default) { model.runtimeHelper.stopResponse(model) }
  }
}
