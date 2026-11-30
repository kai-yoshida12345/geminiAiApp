# 🎙️ VoiceTask AI — AI Voice Memo & Action Item Extractor powered by Gemini Multimodal API

**Language:** [English](README.md) | [日本語](README.ja.md)

**VoiceTask AI** is a native Android app that records voice memos and, in a **single multimodal Gemini API call**, turns raw audio into a transcript, a concise summary, and a list of structured, prioritized action items — all persisted locally with Room.

No separate speech-to-text service is involved: the recorded `.m4a` audio is sent directly to Gemini, and the response is constrained to a strict JSON schema via **Structured Outputs (`responseSchema`)**, so it can be deserialized type-safely with Kotlinx Serialization.

---

## 🎥 Demo

### Screenshots

<table>
  <tr>
    <th align="center">Light Mode</th>
    <th align="center">Dark Mode</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/light.png" alt="Home screen in light mode" width="280" /></td>
    <td align="center"><img src="docs/dark.png" alt="Home screen in dark mode" width="280" /></td>
  </tr>
</table>

### Demo Video

Record → AI analysis (transcription, summary & task extraction) → review the result.

<p>
  <img src="docs/demo.gif" alt="Demo: record a voice memo, analyze it with Gemini, and review the summary and tasks" width="280" />
</p>

<sub>Full-quality video: <a href="docs/movie.mp4">docs/movie.mp4</a></sub>

---

## ✨ Key Features

### 🎤 M4A Audio Recording with Real-Time Waveform
- Captures audio with `MediaRecorder` (MPEG-4 container / AAC encoder → `.m4a`).
- Polls `maxAmplitude` every 100 ms and exposes it as a `StateFlow`, driving a live waveform visualization in Compose.
- Runtime microphone permission handling, cancel/discard support, and automatic cleanup of temporary audio files after analysis.

### 🤖 Transcription, Summarization & Task Extraction from Audio
- Sends raw audio (`audio/mp4`) plus a prompt to Gemini in one request.
- Gemini returns a single JSON object containing:
  - `title` — a short title describing the memo
  - `transcript` — the full transcription
  - `summary` — a summary of up to three lines
  - `actionItems[]` — tasks with `task`, optional `dueDate` (ISO date or natural expression such as "Friday"), and `priority` (`HIGH` / `MEDIUM` / `LOW`)
- Output language follows the spoken language (Japanese or English).
- Defensive parsing: unknown keys are ignored, priorities are normalized, blank tasks are dropped, and serialization / network errors are surfaced as user-friendly messages via `Result`.

### 🗂️ Room Persistence & Priority-Based Task Management
- Memos and action items are stored in Room with a one-to-many relation (`ForeignKey` with `CASCADE` delete).
- Memo + action items are inserted atomically in a single `@Transaction`.
- Reactive `Flow` queries keep the home screen's task list and memo history up to date.
- Tasks are displayed with priority badges and can be checked off; completion state is persisted.

---

## 🛠️ Tech Stack

| Category | Technology |
| --- | --- |
| Language | Kotlin 2.1 |
| UI | Jetpack Compose, Material 3 (with Dark Theme), Navigation Compose |
| Architecture | MVVM + Repository Pattern, manual DI via `AppContainer` |
| AI / LLM | Google AI SDK for Android (`com.google.ai.client.generativeai`), Gemini multimodal input, Structured Outputs (`responseMimeType = "application/json"` + `responseSchema`) |
| Async | Kotlin Coroutines, `StateFlow` / `Flow` |
| Local DB | Room (annotation processing with **KSP**) |
| Serialization | Kotlinx Serialization (JSON) |
| Audio | Android `MediaRecorder` (AAC / M4A) |
| Testing | JUnit 4 |

## 🏗️ Architecture

```text
┌──────────────────────────── UI (Jetpack Compose) ────────────────────────────┐
│  HomeScreen / RecordingPanel            DetailScreen                          │
│        │  collects StateFlow                  │                               │
│  HomeViewModel                          DetailViewModel                       │
└────────┼──────────────────────────────────────┼───────────────────────────────┘
         ▼                                      ▼
┌──────────────────────────────── Data layer ──────────────────────────────────┐
│  AudioRecorder ──(.m4a)──▶ GeminiRepository ──▶ Gemini API (Structured Output)│
│                                   │ GeminiAnalysisResult (JSON → Kotlin)      │
│                                   ▼                                           │
│                       MemoDao (Room) ◀── VoiceMemoEntity / ActionItemEntity   │
└──────────────────────────────────────────────────────────────────────────────┘
                     Entities ⇄ Domain models (VoiceMemo / ActionItem)
```

```text
app/src/main/java/com/example/geminiaiapp/
├── data/
│   ├── audio/          # MediaRecorder wrapper & amplitude StateFlow
│   ├── local/          # Room database, DAO, entities, mappers, AppContainer
│   └── remote/         # GeminiRepository, response schema & DTOs
├── domain/
│   └── model/          # Domain models (VoiceMemo, ActionItem, Priority)
└── ui/
    ├── common/         # Shared composables & formatters
    ├── home/           # Home screen, recording panel, task list & ViewModel
    ├── detail/         # Memo detail (summary, transcript, tasks) & ViewModel
    └── theme/          # Material 3 theme
```

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug (2024.2) or newer
- JDK 17 (required by Android Gradle Plugin 8.7)
- An Android device or emulator running **API 24+** with a microphone
- A Gemini API key from [Google AI Studio](https://aistudio.google.com/)

### Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/<your-username>/<your-repo>.git
   cd <your-repo>
   ```

2. **Add your Gemini API key to `local.properties`**

   Open (or create) `local.properties` in the project root and add:
   ```properties
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
   At build time, the key is read by `app/build.gradle.kts` and exposed as `BuildConfig.GEMINI_API_KEY`.
   `local.properties` is listed in `.gitignore`, so the key is never committed.

   > ⚠️ If the key is missing, the app still builds, but analysis will fail with a message asking you to set `GEMINI_API_KEY` and rebuild.

3. **Build & run**
   - Android Studio: *Sync Project with Gradle Files* → run the `app` configuration.
   - Command line:
     ```bash
     ./gradlew installDebug
     ```

### Running Tests

```bash
./gradlew testDebugUnitTest
```

Unit tests cover Gemini response deserialization (`GeminiResponseParsingTest`) and Room entity ⇄ domain model mapping, including priority conversion (`EntityMapperTest`).

> **Note:** Embedding an API key in an app binary is suitable for prototypes and demos only. For production, route Gemini requests through a backend or use Firebase AI Logic with App Check.

---

## ⚡ Development Workflow Note

This application was engineered to showcase **high-velocity native Android development**. By combining Kotlin/Android architectural oversight with AI coding agents (**Gemini CLI** / **Claude Code**), the core architecture, multimodal Gemini integration, Room persistence layer, and Material 3 UI were designed, implemented, and tested within a rapid turnaround cycle—demonstrating how fast MVPs and AI features can be shipped without sacrificing code quality.

---

## 📬 Contact & Freelance Availability

Available for short-term and ongoing Android / Kotlin & AI integration projects (MVP development, LLM/Gemini/OpenAI integration, Jetpack Compose UI, and Android bug/Gradle fixes).

- **Upwork:** [Your Upwork Profile URL]
- **Contra:** [Your Contra Profile URL]
