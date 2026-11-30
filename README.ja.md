# 🎙️ VoiceTask AI — Gemini マルチモーダル API を活用した AI ボイスメモ & タスク自動抽出アプリ

**Language:** [English](README.md) | [日本語](README.ja.md)

**VoiceTask AI** は、録音した音声メモを **Gemini API への 1 回のマルチモーダルリクエスト** で「文字起こし」「要約」「優先度付きアクションアイテム（タスク）」へ変換し、Room でローカルに保存するネイティブ Android アプリです。

外部の音声認識（Speech-to-Text）サービスは使用していません。録音した `.m4a` 音声をそのまま Gemini に送信し、**Structured Outputs（`responseSchema`）** でレスポンスを厳密な JSON スキーマに固定することで、Kotlinx Serialization による型安全なデシリアライズを実現しています。

---

## 🎥 デモ

### スクリーンショット

<table>
  <tr>
    <th align="center">ライトモード</th>
    <th align="center">ダークモード</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/light.png" alt="ホーム画面（ライトモード）" width="280" /></td>
    <td align="center"><img src="docs/dark.png" alt="ホーム画面（ダークモード）" width="280" /></td>
  </tr>
</table>

### デモ動画

録音 → AI 解析（文字起こし・要約・タスク抽出）→ 結果の確認、までの一連の流れです。

<p>
  <img src="docs/demo.gif" alt="デモ：音声メモを録音し、Gemini で解析して要約とタスクを確認する" width="280" />
</p>

<sub>高画質版の動画：<a href="docs/movie.mp4">docs/movie.mp4</a></sub>

---

## ✨ 主な機能

### 🎤 M4A 音声録音とリアルタイム波形表示
- `MediaRecorder`（MPEG-4 コンテナ / AAC エンコーダ → `.m4a`）で音声を録音。
- `maxAmplitude` を 100ms 間隔で取得して `StateFlow` として公開し、Compose 上でリアルタイムに波形を描画。
- マイクのランタイムパーミッション対応、録音のキャンセル・破棄、解析後の一時音声ファイルの自動削除。

### 🤖 音声からの文字起こし・要約・タスク自動抽出
- 音声データ（`audio/mp4`）とプロンプトを 1 回のリクエストで Gemini に送信。
- Gemini は次の項目を含む単一の JSON オブジェクトを返却：
  - `title` — メモ内容を表す簡潔なタイトル
  - `transcript` — 音声の全文文字起こし
  - `summary` — 3 行以内の要約
  - `actionItems[]` — `task`、任意の `dueDate`（ISO 形式の日付または「金曜日」などの自然な表現）、`priority`（`HIGH` / `MEDIUM` / `LOW`）を持つタスク一覧
- 出力言語は話された言語（日本語 / 英語）に自動で追従。
- 防御的なパース処理：未知のキーは無視、優先度は正規化、空のタスクは除外し、シリアライズ / ネットワークエラーは `Result` を通じてユーザー向けのメッセージとして表示。

### 🗂️ Room による永続化と優先度別タスク管理
- メモとアクションアイテムを 1 対多のリレーション（`ForeignKey` + `CASCADE` 削除）で Room に保存。
- メモとアクションアイテムは 1 つの `@Transaction` 内でアトミックに挿入。
- `Flow` を返すクエリにより、ホーム画面のタスク一覧とメモ履歴をリアクティブに更新。
- タスクは優先度バッジ付きで表示され、チェックで完了にでき、完了状態も永続化。

---

## 🛠️ 技術スタック

| カテゴリ | 技術 |
| --- | --- |
| 言語 | Kotlin 2.1 |
| UI | Jetpack Compose、Material 3（ダークテーマ対応）、Navigation Compose |
| アーキテクチャ | MVVM + Repository パターン、`AppContainer` による手動 DI |
| AI / LLM | Google AI SDK for Android（`com.google.ai.client.generativeai`）、Gemini マルチモーダル入力、Structured Outputs（`responseMimeType = "application/json"` + `responseSchema`） |
| 非同期処理 | Kotlin Coroutines、`StateFlow` / `Flow` |
| ローカル DB | Room（**KSP** によるアノテーション処理） |
| シリアライズ | Kotlinx Serialization（JSON） |
| 音声 | Android `MediaRecorder`（AAC / M4A） |
| テスト | JUnit 4 |

## 🏗️ アーキテクチャ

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
│   ├── audio/          # MediaRecorder のラッパーと振幅の StateFlow
│   ├── local/          # Room の Database・DAO・Entity・マッパー、AppContainer
│   └── remote/         # GeminiRepository、レスポンススキーマと DTO
├── domain/
│   └── model/          # ドメインモデル（VoiceMemo、ActionItem、Priority）
└── ui/
    ├── common/         # 共通コンポーザブルとフォーマッタ
    ├── home/           # ホーム画面・録音パネル・タスク一覧と ViewModel
    ├── detail/         # メモ詳細（要約・文字起こし・タスク）と ViewModel
    └── theme/          # Material 3 テーマ
```

---

## 💡 設計・技術選定のポイント

### 1. MVVM + Repository パターンの採用理由
- **責務の分離**：UI（Compose）は `StateFlow` を購読して描画するだけにとどめ、状態管理は ViewModel、Gemini API と Room へのアクセスは Repository / DAO に集約しています。画面の追加や API の差し替えが他の層に波及しにくい構成です。
- **テスト容易性**：Room の Entity とドメインモデル（`VoiceMemo` / `ActionItem`）を分離し、変換処理を純粋な関数（`toDomain()` / `toEntity()`）として実装。Android 実機に依存しない JVM の単体テストで検証しています。
- **軽量な DI**：小規模アプリのため Hilt などは導入せず、`AppContainer` による手動 DI で依存関係を明示しています。規模の拡大に合わせて Hilt へ移行しやすい形にしています。

### 2. Gemini API の Structured Outputs による JSON スキーマの強制
- **自由形式のテキストではなくスキーマで出力を固定**：`responseMimeType = "application/json"` と `responseSchema` を指定し、Kotlin の DTO（`GeminiAnalysisResult`）と 1 対 1 で対応するスキーマを定義。プロンプトだけに頼る方式と比べ、「JSON の前後に説明文が付く」「キー名が揺れる」といった LLM 特有の不安定さを抑えています。
- **値の制約もスキーマで表現**：`priority` は `Schema.enum` で `HIGH` / `MEDIUM` / `LOW` に限定し、`dueDate` は `nullable = true` で「期限の言及なし」を `null` として表現しています。
- **それでも壊れた場合への備え**：`ignoreUnknownKeys = true` による前方互換性、優先度の正規化（大文字化・不正値は `MEDIUM` にフォールバック）、空タスクの除外、`SerializationException` をユーザー向けエラーメッセージに変換する処理を実装。これらの挙動は単体テスト（`GeminiResponseParsingTest`）で担保しています。
- **1 リクエストで完結**：文字起こし・要約・タスク抽出を 1 回のマルチモーダルリクエストで行うことで、API 呼び出し回数と待ち時間を削減しています。

### 3. Room の外部キー制約によるデータ整合性
- **`ForeignKey` + `onDelete = CASCADE`**：メモを削除すると関連するアクションアイテムも DB レベルで自動削除され、親のいない「孤立したタスク」が残りません。`memoId` にはインデックスを付与し、結合・削除時の性能も考慮しています。
- **`@Transaction` によるアトミックな保存**：メモを挿入して採番された ID をアクションアイテムに設定し、まとめて挿入する処理を 1 トランザクションで実行。途中で失敗しても、メモだけが保存されるといった中途半端な状態になりません。
- **リアクティブな UI 更新**：DAO が `Flow` を返すため、タスクの完了切り替えやメモ削除が即座に全画面へ反映されます。

### 4. その他の配慮
- **リソース管理**：解析に使った一時音声ファイルは、成功・失敗にかかわらず `finally` で削除します。
- **コルーチンのキャンセル**：`CancellationException` は握りつぶさずに再スローし、構造化された並行処理の性質を維持しています。
- **API キーの扱い**：キーは `local.properties`（`.gitignore` 対象）から `BuildConfig` に注入し、リポジトリにコミットされない構成にしています。

---

## 🚀 セットアップ

### 前提条件
- Android Studio Ladybug（2024.2）以降
- JDK 17（Android Gradle Plugin 8.7 の要件）
- マイク付きの **API 24 以上** の Android 端末またはエミュレータ
- [Google AI Studio](https://aistudio.google.com/) で取得した Gemini API キー

### 手順

1. **リポジトリをクローン**
   ```bash
   git clone https://github.com/<your-username>/<your-repo>.git
   cd <your-repo>
   ```

2. **`local.properties` に Gemini API キーを設定**

   プロジェクト直下の `local.properties` を開き（なければ作成し）、次の 1 行を追加します：
   ```properties
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
   ビルド時に `app/build.gradle.kts` がこの値を読み込み、`BuildConfig.GEMINI_API_KEY` として参照できるようにします。
   `local.properties` は `.gitignore` に含まれているため、API キーがコミットされることはありません。

   > ⚠️ キーが未設定でもビルドは成功しますが、解析時に「`GEMINI_API_KEY` を設定して再ビルドしてください」というエラーメッセージが表示されます。

3. **ビルドと実行**
   - Android Studio：*Sync Project with Gradle Files* を実行し、`app` 構成を実行します。
   - コマンドライン：
     ```bash
     ./gradlew installDebug
     ```

### テストの実行

```bash
./gradlew testDebugUnitTest
```

単体テストでは、Gemini レスポンスのデシリアライズ（`GeminiResponseParsingTest`）と、優先度の変換を含む Room Entity ⇄ ドメインモデルの相互変換（`EntityMapperTest`）を検証しています。

> **補足：** API キーをアプリのバイナリに埋め込む方式は、プロトタイプやデモ用途に限定しています。本番環境では、バックエンド経由で Gemini を呼び出すか、Firebase AI Logic と App Check を組み合わせる構成を推奨します。

---

## ⚡ 開発プロセスについて

本アプリは、**ネイティブ Android アプリをスピーディーに開発できること** を示す目的で制作しました。Kotlin / Android のアーキテクチャ設計とレビューは自身で行い、実装には AI コーディングエージェント（**Gemini CLI** / **Claude Code**）を活用しています。アーキテクチャ設計、Gemini マルチモーダル連携、Room による永続化層、Material 3 の UI までを短期間で設計・実装・テストしており、コード品質を保ちながら MVP や AI 機能をすばやく形にできることを実証しています。

---

## 📬 お問い合わせ・案件のご相談

Android / Kotlin および AI 連携の案件を、短期・継続ともに承っています（MVP 開発、LLM / Gemini / OpenAI 連携、Jetpack Compose による UI 実装、Android の不具合修正や Gradle 関連の対応など）。

- **Upwork:** [[クラウドワークス](https://crowdworks.jp/public/employees/1958010?ref=login_header)]
- **Contra:** [Your Contra Profile URL]
