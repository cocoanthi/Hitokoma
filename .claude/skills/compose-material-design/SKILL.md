---
name: compose-material-design
description: Hitokoma の画面（Compose Multiplatform の Screen/Composable）を設計・実装・修正するときに使う。Material Design 3 に極力準拠したレイアウト、色、タイポグラフィ、コンポーネント選定、アクセシビリティの指針。
---

# Material Design 3 準拠の画面設計（Hitokoma）

> テンプレートです。`【要確認】` はチームで決めて埋めてください。
> 公式: https://m3.material.io/ / Compose Material 3 のコンポーネントを使う。

## 1. 前提（リポジトリの現状）

- UI は `shared/src/commonMain` の Compose Multiplatform（`org.jetbrains.compose` 1.6.11）。
- `shared` は `compose.material3`（Compose Multiplatform プラグイン 1.6.11 経由）を使う。Material 2（`androidx.compose.material`）は使わない。
- 既存コードで使用済み: `MaterialTheme`, `Scaffold`, `NavigationBar`, `ModalBottomSheet`, `Button` / `OutlinedButton` / `TextButton`, `OutlinedTextField`。
- 利用可能なコンポーネントは Compose Multiplatform 1.6.11 が提供する Material3 の範囲に限られる（`libs.versions.toml` の `compose-material3` はこれとは別系統で、`shared` からは参照されていない）。新しい API を使う前に、その API が存在するか確認する。存在しない場合は代替を提案し、断定しない。

## 2. 基本原則

1. 色・文字・形は直書きせず、必ず `MaterialTheme.colorScheme` / `typography` / `shapes` から取る。
2. Material3 の標準コンポーネントを優先し、独自コンポーネントは標準で表現できないときだけ作る。
3. 状態（enabled / disabled / error / loading / empty）を必ず設計する。
4. Android と iOS で同じ見た目を共有する。プラットフォーム固有の見た目差は【要確認: 許容するか】。

## 3. テーマ

- アプリ全体を `MaterialTheme(colorScheme, typography, shapes)` で包む。【要確認: テーマ定義ファイルの置き場所。例 `core/ui/theme/`】
- ライト/ダーク両対応にする（`isSystemInDarkTheme()`）。
- ダイナミックカラー（Android 12+）: 【要確認: 採用するか。commonMain では使えないため androidMain での分岐が必要】
- ブランドカラー（seed color）: 【要確認】

## 4. 色

- 主要な役割: `primary` / `onPrimary`、`secondary`、`tertiary`、`surface` / `onSurface`、`surfaceVariant` / `onSurfaceVariant`、`error` / `onError`、`outline`。
- 背景上の文字は対応する `on*` 色を使う（コントラスト確保）。
- 強調の度合いは色の役割で表現する（主要操作は `primary`、補助は `onSurfaceVariant`）。

## 5. タイポグラフィ

- `MaterialTheme.typography` のスケールのみ使う: `display*` / `headline*` / `title*` / `body*` / `label*`。
- 例: 画面見出し `headlineSmall`、セクション見出し `titleMedium`、本文 `bodyMedium`、ボタン/タブ `labelLarge`。
- `fontSize` の直接指定は避ける。ユーザーのフォントサイズ設定で崩れないよう `sp` と折り返しを前提にする。

## 6. レイアウト

- 余白は 4dp 基準（4 / 8 / 12 / 16 / 24 / 32dp）。画面左右の標準余白は 16dp。
- 画面骨格は `Scaffold`（`topBar` / `bottomBar` / `floatingActionButton` / `snackbarHost`）を使う。
- `Scaffold` の `innerPadding` を必ず内容に適用する。
- システムバー/ノッチ対応は `WindowInsets` を使う。
- 画面幅の違いに対応する（コンパクト幅を基準に、広い幅は【要確認: 対応範囲】）。
- タッチターゲットは最小 48dp × 48dp。

## 7. コンポーネント選定

| 用途 | 使うもの |
|---|---|
| 主要操作（画面に 1 つ） | `Button`（Filled）。画面の代表アクションは `FloatingActionButton` も可 |
| 副次操作 | `FilledTonalButton` / `OutlinedButton` |
| 低優先操作 | `TextButton` |
| 文字入力 | `OutlinedTextField`（または `TextField`。画面内で統一する） |
| 画面間の主要ナビゲーション（3〜5 項目） | `NavigationBar` |
| 一時的な補足操作 | `ModalBottomSheet` |
| 重大/破壊的操作の確認（例: 上書き確認） | `AlertDialog`（ボタンは「キャンセル」と具体的な動詞） |
| 軽い通知・エラー | `Snackbar`（`SnackbarHost`） |
| まとまった情報 | `Card`（Elevated / Filled / Outlined のいずれかに統一） |
| 一覧 | `LazyColumn` / `LazyVerticalGrid` に `key` を指定 |
| 読み込み中 | `CircularProgressIndicator` / `LinearProgressIndicator` |

- 1 画面に Filled の主要ボタンを複数置かない。
- アイコンは `Icons`（material-icons）を使い、アイコン単独のボタンには `contentDescription` を付ける。

## 8. 状態と動き

- `UiState` から 3 状態以上を扱う: ロード中 / 空 / エラー / 通常。空状態には説明と次の行動を示す。
- 画面遷移・表示切替は Material の標準モーション（フェード、スライド）に寄せる。独自の派手な演出は避ける。【要確認: アニメーション方針】
- 操作の結果はフィードバックを返す（保存成功は `Snackbar`、失敗は理由を表示）。

## 9. アクセシビリティ

- 文字と背景のコントラスト比は WCAG AA（通常文字 4.5:1）以上。
- 画像には `contentDescription`。装飾のみなら `null`。
- 色だけで状態を伝えない（アイコンや文言を併用）。
- フォント拡大（200%）でレイアウトが崩れないことを確認する。

## 10. 文言

- UI 文字列は日本語。【要確認: 文字列リソース化の方針】
- ボタンは動詞で終わる短い表現にする（例: 「保存」「上書き」）。
- エラーは「何が起きたか＋どうすればよいか」を書く。

## 11. 実装の型

- Screen は ViewModel を受ける入口と、`uiState` とコールバックだけを受ける本体に分け、本体に `Preview` を付ける。
- `Modifier` を最初の省略可能引数にする。

## 12. 画面設計 PR 前チェックリスト

- [ ] 色・文字・形をすべて `MaterialTheme` から取っている
- [ ] Material 2 のコンポーネントを使っていない
- [ ] ライト/ダーク両方で表示を確認した
- [ ] ロード/空/エラー/通常の状態を実装した
- [ ] タッチターゲット 48dp 以上、`contentDescription` を付けた
- [ ] `Scaffold` の `innerPadding` と `WindowInsets` を適用した
- [ ] 使った API が CMP 1.6.11 の Material3 に存在することを確認した
- [ ] 【要確認: 追加項目】
