# System Architecture
## Overview
 * **Audio & STT**: AudioRecord (16kHz mono PCM) -> VadEngine / SileroVad -> SherpaOnnxEngine / VoskEngine with SystemSpeechFallback and VocabularyInjector.
 * **Text & Routing**: TextNormalizer + Transliterator -> 5-tier ExecutionRouter (CommandsEngine -> AppActionMatcher -> MacroEngine -> AiIntentParser -> AgentLoop).
 * **Multi-Provider AI**: AiOrchestrator across Anthropic (Claude), xAI (Grok), Groq, Google (Gemini), and OpenAI (ChatGPT) with per-pool chains, timeouts, and CircuitBreaker.
 * **UI & Overlay Automation**: AutomationAccessibilityService + SelectorResolver (8-stage) + ActionDispatcher + NumberedOverlay + ShizukuBridge + OcrBridge.
 * **Chat Console**: Jetpack Compose UI (ChatConsoleActivity, ChatConsoleViewModel, ChatOverlayService) backed by Room SQLite.
