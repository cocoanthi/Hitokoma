---
name: android-code-evaluation
description: Hitokoma の Android/Kotlin コード（差分、PR、ファイル）を評価・レビューするときに使う。android-coding-standards の規約に照らして観点別に採点し、指摘を重要度付きで出す。
---

# Android コード評価（Hitokoma）

> テンプレートです。`【要確認】` はチームで決めて埋めてください。評価基準の正本は `android-coding-standards` です。

## 手順

1. 対象を特定する（`git diff`、PR、指定ファイル）。対象外のコードは評価しない。
2. `android-coding-standards` を読み、下記の観点で確認する。
3. 指摘は「重要度・ファイル:行・問題・修正案」で出す。確認できていない点は「未確認」と明記し、推測で断定しない。
4. 最後に観点別スコアと総評を出す。

## 評価観点（各 5 点満点）

| 観点 | 確認内容 |
|---|---|
| アーキテクチャ | `presentation → domain ← data` の依存方向、`feature/<name>/{domain,presentation}` 配置、commonMain への Android API 混入なし |
| 正しさ | 1日1枚ルール（`SaveDailyPhotoUseCase` / `PhotoAlreadyExistsException`）の維持、日付・タイムゾーン処理、null/空状態 |
| 状態管理 | `StateFlow<UiState>` 公開、`MutableStateFlow` が private、`update { copy }` での更新、派生値は UiState 側 |
| Compose | State hoisting、`Modifier` 引数、`remember`/`LaunchedEffect` のキー、Preview 可能性 |
| 非同期 | `viewModelScope` 使用、`GlobalScope` 不使用、例外が `Result` で返るか、キャンセル安全性 |
| ビルド・依存 | バージョンは `libs.versions.toml`、Koin 定義の漏れ、Room スキーマ変更の影響 |
| テスト | UseCase / ViewModel の状態遷移のテスト有無、Fake の再利用 |
| 可読性 | 命名、日本語コメント（理由を書く）、不要コード |

## 重要度

- **Blocker**: クラッシュ、データ破損、1日1枚ルール違反、レイヤー依存の逆転
- **Major**: テスト欠落、状態管理の誤用、リーク・キャンセル漏れ
- **Minor**: 命名、コメント、軽微な冗長
- **Nit**: 好みの範囲。【要確認: Nit を出すか】

## 出力フォーマット

```
## 総評
(2〜3行)

## スコア
アーキテクチャ: x/5 ... 合計: xx/40

## 指摘
- [Blocker] path/File.kt:42 — 問題 / 修正案
- 未確認: ...

## 良かった点
- ...
```

## 合否基準

- 【要確認: 例 Blocker 0 件かつ合計 28 点以上】
