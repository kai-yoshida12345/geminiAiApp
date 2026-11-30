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
