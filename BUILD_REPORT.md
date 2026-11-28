# NexVora WriteAI 1.0.0 — Implementation & Build Report

## IMPORTANT: verification status
This environment has no Android SDK, no Gradle distribution and no network access.
**The project has NOT been compiled, no APK was built, nothing was run on a device, and no AI generation was tested.**
All code was written against APIs read directly from the source, but compile errors are possible.
Run the included GitHub Actions workflow (or `./gradlew :app:assembleDebug`) first and fix anything it reports.

## Implemented
- Identity: applicationId `com.nexvora.writeai`, versionName 1.0.0, versionCode 1, minSdk 31 (unchanged), app label/strings rebranded, new vector logo + adaptive launcher icon + dark splash.
- Engine: existing LiteRT-LM pipeline kept (LlmModelHelper, downloader, DownloadWorker, ModelManagerViewModel). New `WriteEngine` calls resetConversation (system prompt per tool) + runInference.
- Model catalog: bundled offline `assets/model_allowlist.json` (no network fetch) with only the 4 verified models: Gemma3-1B-IT (584 MB), Qwen2.5-1.5B-Instruct (1.6 GB), Gemma-4-E2B-it (2.6 GB), Gemma-4-E4B-it (3.7 GB); URLs/sizes/RAM are the original allowlist values.
- Model Download Center: categories, size/RAM, progress, speed, cancel, resume (for interrupted downloads), retry, install/load status, switch default, delete, storage info.
- Writing tools: Email, Application, Social, Grammar, Rewrite + Summarizer, Blog, Essay, Paragraph, Story, Cover Letter, Translation (both directions), Tone Changer, Message Reply, Custom Prompt — each with a system prompt, language (English/Bangla), tone, editable result, Copy/Share/Regenerate/Save/Favorite/Clear.
- Room DB: WritingHistory, FavoriteWriting, WritingPreferences; search, edit, delete, clear, favorites.
- Screens: splash, onboarding + model setup, home dashboard, Write, History, Favorites, Settings, Premium, About, saved-item detail. Bottom navigation.
- Privacy: Firebase analytics disabled, FCM/notification receivers, camera/calendar/audio/media permissions and deep links removed from the manifest.
- CI: `.github/workflows/build_android.yaml` builds debug (and release if signing secrets exist) and uploads `NexVora-WriteAI.apk`.

## Honest limitations
- Pause: the existing downloader supports Cancel (discards partial data) and Resume of interrupted downloads, not a manual pause.
- Premium: no billing exists. Plans are shown as "Coming soon"; no prices, no fake purchases, plan stays Free.
- Bangla quality depends on the chosen model; the UI says so.
- Firebase/Google dependency artifacts, MCP, OAuth and unused Gallery screens are still in the source tree (disabled/unreachable, not deleted) because removing them without a compiler risked breaking the engine. Safe to prune after a green build.
- Some unused original strings/resources still contain the old name; they are not reachable from the UI.
- Third-party licence screen is kept under About > "Legal notices & licenses". Original Apache-2.0 LICENSE file must stay in the repository.

## Unverified (needs a real build/device)
Compilation, startup, splash, onboarding, model download/install/load, real generation (English/Bangla), all tools, Room persistence across restart, error states.
