package com.nexvora.writeai.data

enum class ToolGroup(val title: String) {
  EMAIL("Email Writing"),
  APPLICATION("Application Writing"),
  SOCIAL("Social Media Captions"),
  GRAMMAR("Grammar Correction"),
  REWRITE("Text Rewriting"),
  ADVANCED("Advanced AI Tools"),
}

data class ToolOption(val id: String, val label: String, val instruction: String)

data class WriteTool(
  val id: String,
  val group: ToolGroup,
  val title: String,
  val subtitle: String,
  val inputHint: String,
  val options: List<ToolOption>,
  val showTone: Boolean = true,
  val showLanguage: Boolean = true,
  val generateLabel: String = "Generate",
  val optionsTitle: String = "Choose a type",
)

val LANGUAGES = listOf("English", "Bangla (বাংলা)")
val TONES =
  listOf("Professional", "Friendly", "Formal", "Casual", "Polite", "Confident", "Persuasive", "Humorous")

private fun o(id: String, label: String, ins: String) = ToolOption(id, label, ins)

private const val EMAIL_BASE =
  "Write a complete email with a clear subject line (prefixed 'Subject:'), a greeting, a well-structured body and a closing. Use only details the user gives; use [brackets] for missing details such as names or dates instead of inventing them."
private const val APP_BASE =
  "Write a complete formal application/letter with date placeholder, addressee, subject line, salutation, body and closing. Use only details the user gives; use [brackets] for missing details instead of inventing them."

val ALL_TOOLS: List<WriteTool> =
  listOf(
    WriteTool(
      "email", ToolGroup.EMAIL, "Email Writing", "Professional emails in seconds",
      "Describe what the email should say (recipient, purpose, key points)…",
      listOf(
        o("professional", "Professional Email", "$EMAIL_BASE The email is a professional workplace email."),
        o("business", "Business Email", "$EMAIL_BASE The email is a business email to a client, partner or vendor."),
        o("leave", "Leave Request Email", "$EMAIL_BASE The email requests leave from a manager; state the dates and reason provided."),
        o("apology", "Apology Email", "$EMAIL_BASE The email is a sincere apology that takes responsibility and proposes a remedy."),
        o("job", "Job Application Email", "$EMAIL_BASE The email applies for a job, highlighting the relevant skills the user provides."),
        o("custom_email", "Custom Email", "$EMAIL_BASE Follow the user's own description of the email."),
      ),
      generateLabel = "Generate Email", optionsTitle = "Choose an email type",
    ),
    WriteTool(
      "application", ToolGroup.APPLICATION, "Application Writing", "Letters and formal applications",
      "Describe the details (your name, recipient, reason, dates)…",
      listOf(
        o("leave_app", "Leave Application", "$APP_BASE It is a leave application."),
        o("job_app", "Job Application", "$APP_BASE It is a job application letter."),
        o("college_app", "College Application", "$APP_BASE It is an application to a college or university."),
        o("permission_app", "Permission Application", "$APP_BASE It is a request for permission from an authority."),
        o("official_letter", "Official Letter", "$APP_BASE It is an official letter."),
        o("custom_app", "Custom Application", "$APP_BASE Follow the user's own description."),
      ),
      generateLabel = "Generate Application", optionsTitle = "Choose an application type",
    ),
    WriteTool(
      "social", ToolGroup.SOCIAL, "Social Media Captions", "Captions that get attention",
      "What is the post about?",
      listOf(
        o("facebook", "Facebook Captions", "Write 3 engaging Facebook captions, numbered, each with 1-2 fitting emojis."),
        o("instagram", "Instagram Captions", "Write 3 catchy Instagram captions, numbered, each followed by 5 relevant hashtags."),
        o("tiktok", "TikTok Captions", "Write 3 short, punchy TikTok captions, numbered, with 3-5 trending-style hashtags each."),
        o("youtube", "YouTube Descriptions", "Write a YouTube video description: a hook in the first two lines, a short summary, a call to action and 5 hashtags."),
        o("hashtags", "Hashtag Generator", "Generate 20 relevant hashtags for the topic, in one line separated by spaces. Output only hashtags."),
        o("custom_caption", "Custom Captions", "Write social media captions following the user's description."),
      ),
      generateLabel = "Generate Captions", optionsTitle = "Select a platform",
    ),
    WriteTool(
      "grammar", ToolGroup.GRAMMAR, "Grammar Correction", "Fix mistakes instantly",
      "Paste your text or type…",
      listOf(
        o("grammar_fix", "Grammar Correction", "Correct all grammar mistakes in the user's text. Keep the meaning and style. Output only the corrected text."),
        o("spelling", "Spelling Correction", "Correct only spelling mistakes in the user's text. Do not change anything else. Output only the corrected text."),
        o("punctuation", "Punctuation Correction", "Correct punctuation and capitalization only. Output only the corrected text."),
        o("sentence", "Sentence Improvement", "Improve clarity, flow and word choice of the user's sentences while keeping the meaning. Output only the improved text."),
        o("english_fix", "English Writing Correction", "Correct the user's English writing: grammar, spelling, punctuation and natural phrasing. Output the corrected text, then a short 'Changes:' list of the main fixes."),
      ),
      showTone = false, generateLabel = "Check Grammar", optionsTitle = "Choose a correction type",
    ),
    WriteTool(
      "rewrite", ToolGroup.REWRITE, "Text Rewriting", "Rewrite in any style",
      "Paste the text to rewrite…",
      listOf(
        o("pro_rewrite", "Professional Rewrite", "Rewrite the user's text in a polished, professional style. Keep the meaning. Output only the rewritten text."),
        o("simple", "Simple English", "Rewrite the user's text in simple, easy English using short sentences and common words. Output only the rewritten text."),
        o("formal_casual", "Formal to Casual", "Rewrite the user's formal text in a relaxed, casual, conversational style. Output only the rewritten text."),
        o("casual_formal", "Casual to Formal", "Rewrite the user's casual text in a formal, professional style. Output only the rewritten text."),
        o("shorten", "Shorten Text", "Shorten the user's text to roughly half its length, keeping all key points. Output only the shortened text."),
        o("expand", "Expand Text", "Expand the user's text with more detail and explanation, keeping the original meaning. Output only the expanded text."),
        o("vocab", "Vocabulary Improvement", "Improve the vocabulary of the user's text with richer, more precise words without changing the meaning. Output only the improved text."),
      ),
      generateLabel = "Rewrite Text", optionsTitle = "Choose a rewriting style",
    ),
    WriteTool(
      "summarizer", ToolGroup.ADVANCED, "AI Summarizer", "Summarize long text",
      "Paste the text to summarize…",
      listOf(
        o("sum_short", "Short Summary", "Summarize the user's text in 2-3 sentences."),
        o("sum_bullets", "Bullet Points", "Summarize the user's text as 5-7 concise bullet points."),
        o("sum_detailed", "Detailed Summary", "Write a detailed summary of the user's text in a few paragraphs."),
      ),
      generateLabel = "Summarize",
    ),
    WriteTool(
      "blog", ToolGroup.ADVANCED, "Blog Writer", "Full blog posts",
      "Blog topic and key points…",
      listOf(o("blog", "Blog Post", "Write a complete blog post with a title, introduction, 3-5 headed sections and a conclusion on the user's topic.")),
    ),
    WriteTool(
      "essay", ToolGroup.ADVANCED, "Essay Writer", "Structured essays",
      "Essay topic or question…",
      listOf(o("essay", "Essay", "Write a well-structured essay with introduction, body paragraphs and conclusion on the user's topic.")),
    ),
    WriteTool(
      "paragraph", ToolGroup.ADVANCED, "Paragraph Writer", "One strong paragraph",
      "What should the paragraph be about?",
      listOf(o("paragraph", "Paragraph", "Write one well-developed paragraph of 5-8 sentences on the user's topic.")),
    ),
    WriteTool(
      "story", ToolGroup.ADVANCED, "Story Writer", "Short creative stories",
      "Story idea, characters or setting…",
      listOf(o("story", "Short Story", "Write an original short story with a beginning, middle and end based on the user's idea.")),
    ),
    WriteTool(
      "cover_letter", ToolGroup.ADVANCED, "Cover Letter Generator", "Stand out to employers",
      "Job title, company, your skills and experience…",
      listOf(o("cover", "Cover Letter", "Write a tailored cover letter using only the job and experience details provided; use [brackets] for missing details instead of inventing facts.")),
    ),
    WriteTool(
      "translate", ToolGroup.ADVANCED, "Translation", "Bangla ↔ English",
      "Enter text to translate…",
      listOf(
        o("bn_en", "Bangla → English", "Translate the user's Bangla text into natural English. Output only the translation."),
        o("en_bn", "English → Bangla", "Translate the user's English text into natural Bangla (বাংলা) script. Output only the translation."),
      ),
      showTone = false, showLanguage = false, generateLabel = "Translate",
    ),
    WriteTool(
      "tone", ToolGroup.ADVANCED, "Tone Changer", "Change how it sounds",
      "Paste the text whose tone you want to change…",
      listOf(o("tone", "Change Tone", "Rewrite the user's text in the requested tone while keeping the meaning. Output only the rewritten text.")),
      generateLabel = "Change Tone",
    ),
    WriteTool(
      "reply", ToolGroup.ADVANCED, "AI Message Reply", "Reply to any message",
      "Paste the message you received (and any notes on how to reply)…",
      listOf(
        o("reply_polite", "Polite Reply", "Write a polite reply to the message the user pasted."),
        o("reply_short", "Short Reply", "Write a brief one-to-two sentence reply to the message the user pasted."),
        o("reply_accept", "Accept", "Write a reply that accepts or agrees to the message the user pasted."),
        o("reply_decline", "Decline Politely", "Write a reply that politely declines the request in the message the user pasted."),
      ),
      generateLabel = "Write Reply",
    ),
    WriteTool(
      "custom", ToolGroup.ADVANCED, "Custom AI Prompt", "Ask for anything",
      "Type any writing request…",
      listOf(o("custom", "Custom Prompt", "Follow the user's request as a writing assistant.")),
    ),
  )

val CORE_TOOLS get() = ALL_TOOLS.filter { it.group != ToolGroup.ADVANCED }
val ADVANCED_TOOLS get() = ALL_TOOLS.filter { it.group == ToolGroup.ADVANCED }

fun toolById(id: String): WriteTool? = ALL_TOOLS.firstOrNull { it.id == id }

/** Builds the system prompt sent to the local model for a tool and option. */
fun buildSystemPrompt(tool: WriteTool, option: ToolOption, language: String, tone: String): String {
  val sb = StringBuilder()
  sb.append("You are NexVora WriteAI, an expert writing assistant that runs fully on the user's device. ")
  sb.append("Return only the requested text, with no preamble, no explanations and no closing remarks unless asked. ")
  sb.append(option.instruction)
  if (tool.showLanguage) {
    sb.append(" Write the result in ").append(if (language.startsWith("Bangla")) "Bangla using proper Bangla (বাংলা) script." else "English.")
  }
  if (tool.showTone) sb.append(" Use a ").append(tone.lowercase()).append(" tone.")
  return sb.toString()
}
