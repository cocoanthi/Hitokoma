---
name: ios-coding-standards
description: Hitokoma の iOS 側（iosApp/ の Swift コード、および shared/ の iosMain の actual 実装）を書く・修正する・レビューするときに適用するコーディング規約。Swift ファイルの追加や編集時に使う。
---

# iOS コーディング規約（Hitokoma）

> テンプレートです。`【要確認】` の項目はチームで決めて埋めてください。
> 現状の `iosApp/` はデフォルトテンプレート（`ContentView.swift` / `iOSApp.swift`）のままで、共有 Compose UI とは未接続です。

## 1. 適用範囲

- `iosApp/` — SwiftUI のアプリシェル。`shared` フレームワークを組み込む。
- `shared/src/iosMain` — `expect/actual` の iOS 実装（Kotlin）。現時点ではディレクトリ自体が未作成。Kotlin の書き方は `android-coding-standards` の共通部分に従う。
- 【要確認: UI を Compose Multiplatform で共有するか、SwiftUI で書くかの方針。本方針により以下 §4 の適用範囲が変わる】

## 2. 命名・フォーマット

- [Swift API Design Guidelines](https://www.swift.org/documentation/api-design-guidelines/) に従う。
- 型・プロトコル: UpperCamelCase / 関数・変数・列挙ケース: lowerCamelCase。
- View は `<Feature>View`、ViewModel は `<Feature>ViewModel`。
- インデント 4 スペース、最大行長 【要確認】。
- フォーマッタ / リンタ（SwiftLint, swift-format）: 【要確認: 未導入】

## 3. アーキテクチャ

- Kotlin 側のレイヤー構成（`presentation → domain ← data`）と整合させる。
- 【要確認】Swift 側のビジネスロジックを持つ場合の構成（View / ViewModel / UseCase / Repository）。
- View にビジネスロジックを書かない。状態と操作は ViewModel 経由にする。

## 4. SwiftUI

- View は小さく保ち、肥大化したら子 View に分割する。
- 状態管理の使い分け: `@State`（View ローカル）/ `@StateObject`・`@Observable`（所有する ViewModel）/ `@Binding`（親から受け取る）。【要確認: 最小 iOS バージョンと `@Observable` の採用可否】
- Preview（`#Preview`）を各 View に用意する。
- 強制アンラップ（`!`）と `try!` は使わない。

## 5. Swift Concurrency

- 非同期処理は `async/await` を使う。UI を更新する型は `@MainActor` を付ける。
- Kotlin の `suspend` 関数 / `Flow` を Swift から呼ぶ際の橋渡し方針: 【要確認: SKIE / KMP-NativeCoroutines などの採用可否】
- 日付は Kotlin 側の `LocalDate`（ISO-8601 文字列 `"2026-08-01"`）と相互変換する際にタイムゾーンを明示する。

## 6. Kotlin Multiplatform との連携

- フレームワーク名・初期化: Koin の起動は 【要確認: iOS 側での `startKoin` 呼び出し位置】。
- `expect/actual` の iOS 実装を追加するとき、`LocalImageStorage` など Android 側 actual と同じ契約（保存先パスを返す等）を満たす。
- フレームワークのビルド確認: `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`

## 7. テスト

- 共通ロジックは `shared/src/commonTest` で担保する。
- Swift 側のテストは XCTest / Swift Testing のどちらか: 【要確認】
- 命名: 【要確認】

## 8. コメント・ドキュメント

- コメントと doc コメント（`///`）は日本語。理由を書き、処理の言い換えは書かない。
- UI 文字列: 【要確認: `Localizable.xcstrings` を使うか】

## 9. PR 前チェックリスト

- [ ] `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` が通る
- [ ] Xcode でビルドでき、警告が増えていない
- [ ] `!` / `try!` を使っていない
- [ ] View にビジネスロジックを置いていない
- [ ] 【要確認: 追加項目】
