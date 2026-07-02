# 設計・技術選定

[README](../README.md) に記載したプロジェクトの目的を実現するための設計方針。

## スコープの前提

- 再生する動画は**端末内のローカルファイルのみ**を対象とする(ネットワーク/ストリーミング再生は非対応)
- ABリピート区間・再生速度などの設定は**永続化しない**(アプリのセッション中のみ保持。アプリを再起動したら初期状態に戻ってよい)
- 個人利用が前提のため、過度な抽象化・堅牢性は追わず、シンプルな実装を優先する

## 技術スタック

| 領域 | 選定 | 理由 |
|---|---|---|
| 言語 | Kotlin | プロジェクト作成時点で設定済み |
| UI | Jetpack Compose | プロジェクト作成時点で設定済み |
| 動画再生 | [Media3 ExoPlayer](https://developer.android.com/media/media3/exoplayer) (`androidx.media3:media3-exoplayer`) | Google公式の再生エンジン。`PlaybackParameters(speed, pitch)` によりピッチ固定のまま再生速度変更が標準機能として可能。ローカル動画ファイルの再生・シークも標準対応 |
| 動画表示 | `androidx.media3:media3-ui-compose` の `PlayerSurface` | Compose UIにネイティブに組み込める。独自の `AndroidView` ラップが不要 |
| バックグラウンド再生 | `androidx.media3:media3-session` の `MediaSessionService` | ExoPlayerをフォアグラウンドサービス上で動かし、アプリがバックグラウンドや画面オフになっても再生を継続する。Android標準のメディア再生アーキテクチャ |
| ファイル選択 | Storage Access Framework (`ActivityResultContracts.OpenDocument`, mime type `video/*`) | 危険権限(`READ_EXTERNAL_STORAGE`など)が不要。ピッカーで選んだURIに対してのみアクセス権を得られ、個人利用アプリとして必要十分 |
| アーキテクチャ | 軽量MVVM (`ViewModel` + `StateFlow`) | 単一画面アプリのため、Repository層やDIコンテナ(Hilt等)は導入しない。ViewModelは`MediaController`経由でサービス内のExoPlayerを操作し、UI状態を`StateFlow`で公開する |
| 永続化 | なし | 前提の通り、設定の保存要件がないため実装しない |

## バックグラウンド再生の実装方針

ExoPlayerのインスタンスはActivity/ViewModelではなく、`MediaSessionService`を継承した`PlaybackService`が保持する。

- `PlaybackService`はフォアグラウンドサービスとして動作し、再生中はシステムに通知(再生/一時停止操作可能な通知)を表示する(Androidの仕様上必須)
- UI(ViewModel)は`MediaController`を介して`PlaybackService`に接続し、再生操作・状態購読を行う。ExoPlayerを直接保持しない
- AB区間ループのポーリング処理も`PlaybackService`側のコルーチンで実行する。Activity/Compose側のライフサイクルに紐付けると、バックグラウンド時にループが止まってしまうため
- マニフェストに`PlaybackService`の宣言、および`FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK`(API 34+)パーミッションの追加が必要

## 画面構成(単一画面)

1. **動画表示エリア**: `PlayerSurface` で動画を表示
2. **シークバー**: 現在位置 / 総時間の表示。A点・B点をシークバー上にマーカー表示
3. **再生コントロール**: 再生/一時停止、「動画を開く」ボタン(SAFピッカー起動)
4. **ABリピート操作**: 「A点セット」「B点セット」「ABクリア」ボタン。A・B両方セットされたらループ再生を自動開始
5. **速度コントロール**: 0.4倍〜2.0倍の範囲のスライダー or ステッパー。現在の倍率を表示

## ABリピートの実装方針

Media3 / ExoPlayerにABリピートのネイティブ機能はないため、自前で実装する。

- `PlaybackService`内のコルーチンループで、再生中は`player.currentPosition` を短い間隔(100ms程度)でポーリングする(バックグラウンド再生時も継続させるため。上記「バックグラウンド再生の実装方針」を参照)
- 現在位置がB点を超えたら `player.seekTo(A点)` を呼ぶ
- A点のみ・B点未設定の状態ではループさせず通常再生する

## 再生速度変更の実装方針

- `ExoPlayer.setPlaybackParameters(PlaybackParameters(speed, /* pitch = */ 1.0f))` を使用し、pitchを常に1.0に固定することでピッチ変更なしの速度変更を実現する
- UI上は0.4倍〜2.0倍の範囲に制限する
- 実機での音質劣化がないか、特に下限の0.4倍付近を実装時に検証する(ExoPlayer内部の時間伸縮処理(Sonic)は極端な倍率で音質が落ちる場合があるため)

## パッケージ構成(案)

```
com.github.takahashishuuhei.mp
├── MainActivity.kt
├── playback/
│   ├── PlaybackService.kt   # MediaSessionService。ExoPlayerとABループ処理を保持
│   └── PlayerViewModel.kt   # MediaController経由でPlaybackServiceを操作、UI状態(StateFlow)の公開
├── ui/
│   ├── PlayerScreen.kt      # 画面全体のCompose UI
│   ├── PlayerUiState.kt     # 再生位置・速度・A/B点などの状態データクラス
│   └── component/           # シークバー、速度コントロールなどの部品
└── theme/                   # 既存のテーマ設定
```

## 今後の検討事項

- ABリピート区間の粒度(フレーム単位 or ミリ秒単位)
- 速度変更のステップ幅(0.05刻み / 0.1刻みなど)UI上の使い勝手
- 対応する動画コーデック・コンテナはExoPlayerの標準サポート範囲に準ずる(必要になれば都度対応を検討)
