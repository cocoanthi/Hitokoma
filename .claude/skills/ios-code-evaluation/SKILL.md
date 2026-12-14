---
name: ios-code-evaluation
description: Hitokoma の iOS コード（Swift の差分、PR、ファイル、および iosMain の actual 実装）を評価・レビューするときに使う。ios-coding-standards の規約に照らして観点別に採点し、指摘を重要度付きで出す。
---

# iOS コード評価（Hitokoma）

> テンプレートです。`【要確認】` はチームで決めて埋めてください。評価基準の正本は `ios-coding-standards` です。
> 現状 `iosApp/` はデフォルトテンプレートのままのため、アーキテクチャ観点は方針確定後に具体化してください。

## 手順

1. 対象を特定する（`git diff`、PR、指定ファイル）。対象外のコードは評価しない。
2. `ios-coding-standards` を読み、下記の観点で確認する。
3. 指摘は「重要度・ファイル:行・問題・修正案」で出す。確認できていない点は「未確認」と明記し、推測で断定しない。
4. 最後に観点別スコアと総評を出す。

## 評価観点（各 5 点満点）

| 観点 | 確認内容 |
|---|---|
| アーキテクチャ | View にロジックなし、Kotlin 側レイヤーとの整合、【要確認: Swift 側の構成方針】 |
| 安全性 | `!` / `try!` / `as!` の不使用、オプショナルの適切な扱い |
| SwiftUI | 状態管理の使い分け（`@State` / `@StateObject` / `@Binding`）、View の分割、`#Preview` |
| 並行処理 | `async/await`、UI 更新側の `@MainActor`、Task のキャンセル、データ競合 |
| KMP 連携 | `expect/actual` の契約一致、Kotlin の suspend/Flow の橋渡し、日付のタイムゾーン明示 |
| テスト | ロジックのテスト有無、【要確認: XCTest / Swift Testing】 |
| 可読性 | Swift API Design Guidelines に沿った命名、日本語コメント（理由を書く） |
| 国際化・UI 文字列 | 【要確認: `Localizable.xcstrings` の方針】 |

## 重要度

- **Blocker**: クラッシュ要因（強制アンラップ等）、データ破損、メインスレッド違反
- **Major**: テスト欠落、状態管理の誤用、Task リーク
- **Minor**: 命名、コメント、軽微な冗長
- **Nit**: 好みの範囲。【要確認: Nit を出すか】

## 出力フォーマット

```
## 総評
(2〜3行)

## スコア
アーキテクチャ: x/5 ... 合計: xx/40

## 指摘
- [Blocker] path/File.swift:42 — 問題 / 修正案
- 未確認: ...

## 良かった点
- ...
```

## 合否基準

- 【要確認: 例 Blocker 0 件かつ合計 28 点以上】

## 補足

- SwiftUI＋Clean Architecture＋Swift Concurrency 前提のより詳細なレビューが必要な場合は、プラグインの `ios-code-review:ios-code-review` を併用できる。
