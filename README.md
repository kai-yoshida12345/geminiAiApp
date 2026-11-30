# 🎙️ VoiceTask AI — AI Voice Memo & Action-Item Extractor for Android

> **Rapidly prototyped and built using an AI-accelerated engineering workflow (Kotlin, Jetpack Compose, Gemini CLI / Claude Code) to demonstrate production-ready native Android architecture and multimodal AI integration.**

**VoiceTask AI** is a native Android application that records voice memos, transcribes speech, generates concise summaries, and automatically extracts structured, prioritized action items (to-do tasks) in a single multimodal API call powered by **Google Gemini API**.

---

## 🎥 Demo

*(※ここにAndroid Studioのエミュレータで録画した30秒のGIF動画やスクリーンショットを貼ります)*

| Voice Recording & Waveform | AI Summary & Extracted Tasks | Dark Mode & Task Persistence |
| :---: | :---: | :---: |
| ![Recording Screen](docs/demo_recording.gif) | ![Task Extraction](docs/demo_tasks.png) | ![Dark Mode](docs/demo_dark.png) |

---

## ✨ Key Features

- **One-Tap Voice Recording:** Smooth audio capture (`MediaRecorder` AAC `.m4a`) with real-time amplitude feedback and runtime permission handling.
- **Multimodal Audio-to-JSON Extraction:** Sends raw audio directly to **Gemini 2.5 Flash** using **Structured Outputs (`responseSchema`)**, eliminating separate speech-to-text APIs and guaranteeing type-safe JSON parsing.
- **Automated Action Items:** Automatically extracts tasks with inferred due dates (`Tomorrow`, `Friday`, etc.) and priority levels (`HIGH`, `MEDIUM`, `LOW`).
- **Offline-First Local Persistence:** Stores voice notes, transcripts, and task completion states locally using **Room Database**.
- **Modern Material 3 UI:** Built 100% in **Jetpack Compose** with full Dark Mode support and reactive state updates via **Kotlin Coroutines & StateFlow**.

---

## 🛠️ Tech Stack & Architecture

This project follows **MVVM (Model-View-ViewModel)** and **Clean Architecture** principles to ensure maintainability, testability, and separation of concerns:

- **Language:** Kotlin 2.0+
- **UI Framework:** Jetpack Compose (Material 3)
- **AI / LLM:** Google AI SDK for Android (`gemini-2.5-flash` with Structured Outputs)
- **Concurrency:** Kotlin Coroutines & `StateFlow`
- **Local Database:** Room Persistence Library
- **Serialization:** Kotlinx Serialization
- **Architecture:** MVVM + Repository Pattern

```text
app/src/main/java/com/example/voicetaskai/
├── data/
│   ├── local/          # Room Database, DAO, and Entities
│   ├── remote/         # Gemini API Repository & Response Schemas
│   └── audio/          # MediaRecorder wrapper & amplitude Flow
├── domain/
│   └── model/          # Domain models (VoiceMemo, ActionItem)
└── ui/
    ├── home/           # Home Screen, Task List, Record BottomSheet & ViewModel
    ├── detail/         # Memo Detail, Summary & Full Transcript Screen
    └── theme/          # Material 3 Color, Typography & Theme setup
## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug (or newer)
- JDK 17+
- Android SDK 26+ (Target SDK 35)
- A Google AI Studio API Key ([Get one here](https://aistudio.google.com/))

### Setup Instructions

1. **Clone the repository:**
   ```bash
   git clone git@github.com:YOUR_USERNAME/YOUR_REPO_NAME.git
   cd YOUR_REPO_NAME
   ```

2. **Add your Gemini API Key:**
   Open (or create) the `local.properties` file in the root directory of the project and add your API key:
   ```properties
   GEMINI_API_KEY=your_actual_gemini_api_key_here
   ```
   *(Note: `local.properties` is excluded via `.gitignore` so your key is never committed to version control.)*

3. **Build and Run:**
   Sync the Gradle project in Android Studio and run the `app` configuration on an emulator or physical Android device (API 26+).

---

## ⚡ Development Workflow Note

This application was engineered to showcase **high-velocity native Android development**. By combining senior Kotlin/Android architectural oversight with AI coding agents (**Gemini CLI** / **Claude Code**), the core architecture, multimodal Gemini integration, Room persistence layer, and Material 3 UI were designed, implemented, and tested within a rapid turnaround cycle—demonstrating how fast MVPs and AI features can be shipped without sacrificing code quality.

---

## 📬 Contact & Freelance Availability

Available for short-term and ongoing Android / Kotlin & AI integration projects (MVP development, LLM/Gemini/OpenAI integration, Jetpack Compose UI, and Android bug/Gradle fixes).

- **Upwork:** [Your Upwork Profile URL]
- **Contra:** [Your Contra Profile URL]
