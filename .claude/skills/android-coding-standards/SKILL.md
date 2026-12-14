---
name: android-coding-standards
description: Hitokoma の Android 側（androidApp/ と shared/ の androidMain、および commonMain の Kotlin/Compose コード）を書く・修正する・レビューするときに適用するコーディング規約。Kotlin ファイルの追加や編集時に使う。
---

# Android コーディング規約（Hitokoma）

> テンプレートです。`【要確認】` の項目はチームで決めて埋めてください。

## 1. 適用範囲

- `androidApp/` — 薄いシェル。ロジックは置かず、`shared` の `App()` を呼ぶだけに保つ。
- `shared/src/commonMain` — 共通の Kotlin / Compose コード。Android 固有 API（`android.*`、`Context`）を import しない。
- `shared/src/androidMain` — `expect/actual` の Android 実装と Android 固有処理（例: WorkManager の Worker）。

## 2. 命名・フォーマット

- 公式の [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html) に従う。
- パッケージは `jp.pinolab.hitokoma.<layer or feature>`。ディレクトリ構成と一致させる。
- クラス: PascalCase / 関数・変数: camelCase / 定数: UPPER_SNAKE_CASE。
- Composable 関数は PascalCase（例: `PhotoSelectorScreen`）。
- ViewModel は `<Feature>ViewModel`、状態は `<Feature>UiState`、ユースケースは `<動詞><対象>UseCase`。
- インデント 4 スペース、最大行長 【要確認: 120 など】。
- 静的解析（ktlint / detekt）: 【要確認: 未導入。導入する場合は `gradle/libs.versions.toml` にバージョンを追加】

## 3. アーキテクチャ

- レイヤーと依存方向: `presentation → domain ← data`。`domain` は他レイヤーに依存しない。
- 新機能は `feature/<name>/{domain,presentation}` に置く。複数機能で共有する契約のみトップレベルの `domain/` `data/` に置く。
- UseCase は `class X(...) { suspend operator fun invoke(...): Result<T> }` とし、`runCatching` で包む。
- ViewModel は `StateFlow<UiState>` を公開し、内部の `MutableStateFlow` は private（`_uiState`）。状態更新は `update { it.copy(...) }`。
- UiState の派生値（例: `canSave`）は UiState のプロパティとして持つ。
- 業務上の失敗は専用の例外クラスで表現し、ViewModel 側で汎用エラーと区別して扱う（例: `PhotoAlreadyExistsException`）。

## 4. Compose

- Screen は ViewModel を受け取る入口と、状態とコールバックだけを受け取る本体に分け、本体を Preview 可能にする。
- 状態は下へ、イベントは上へ（State hoisting）。Composable 内で永続化・ビジネスロジックを実行しない。
- `Modifier` は最初の省略可能引数として受け取り、デフォルト値は `Modifier`。
- `remember` / `LaunchedEffect` のキーを明示する。
- UI 文字列: 【要確認: 現状は日本語リテラル直書き。リソース化する場合の方針を記載】

## 5. 非同期処理

- `viewModelScope` で起動し、`GlobalScope` は使わない。
- 日付/時刻は `kotlinx-datetime`（`LocalDate`、`Clock`）。`java.time` / `java.util.Date` は commonMain で使わない。
- Flow の収集は UI 層で `collectAsState` 系を使う。【要確認: `collectAsStateWithLifecycle` の採用可否】

## 6. 依存関係・ビルド

- 依存のバージョンは `gradle/libs.versions.toml` に集約し、各 `build.gradle.kts` に直書きしない。
- DI は Koin。定義は `di/Modules.kt`、起動は `di/Koin.kt`。
- 永続化は Room（KMP）。スキーマ変更時は 【要確認: マイグレーション方針】。
- `compileSdk` / `targetSdk` 35、`minSdk` 24 を下回る API を前提にしない。

## 7. テスト

- 共通ロジックのテストは `shared/src/commonTest`（`kotlin-test`）。Fake は `XxxFakes.kt` に集約する。
- 命名: 【要確認: 例 `` `対象_条件_期待結果` ``】
- 実行: `./gradlew :shared:testDebugUnitTest`、全ターゲットは `./gradlew :shared:allTests`。
- UseCase と ViewModel の状態遷移は必ずテストを書く。

## 8. コメント・ドキュメント

- コメントと KDoc は日本語。なぜそうするか（理由）を書き、処理の言い換えは書かない。
- 公開 UseCase の `invoke` には `@param` と `@return` を書く。

## 9. PR 前チェックリスト

- [ ] `./gradlew :shared:testDebugUnitTest` が通る
- [ ] `./gradlew :androidApp:assembleDebug` が通る
- [ ] commonMain に Android 固有 API を持ち込んでいない
- [ ] バージョンは `libs.versions.toml` に追加した
- [ ] 【要確認: 追加項目】
