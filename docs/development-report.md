# 時間管理 開発レポート

更新日: 2026-08-13

## 開発環境

| 項目 | 内容 |
| --- | --- |
| IDE | Android Studio |
| 言語 | Kotlin 2.2.10 |
| UI | Jetpack Compose、Material 3 |
| Android Gradle Plugin | 9.3.1 |
| 対象SDK | compileSdk / targetSdk 37、minSdk 26 |
| アプリID | `com.example.timemanagement` |
| 非同期処理 | Kotlin Coroutines、WorkManager 2.11.2 |
| 保存 | SharedPreferences、JSON形式 |

## 実装内容

起床予定は曜日ごとの通常予定と日付指定予定に分けた。同じ日には日付指定を優先する。目標睡眠時間は4時間から12時間まで30分単位、監視アプリの上限は5分から240分まで5分単位で変更できる。

利用時間はUsageEventsから集計する。同じアプリで複数Activityが切り替わる場合も、前面区間を重複計上しない。上限通知は対象アプリごとに1日1回とした。

起動時には未許可の項目を一段階ずつ案内する。ホーム画面ウィジェットには、次の就寝目安と監視対象最大3件の本日使用時間を表示する。表示名は動作確認後の指摘を反映して「時間管理」へ変更し、ランチャーアイコンはAndroid Studio既定のAndroidロボットへ戻した。

## Red-Green-Refactor

外から確認できる振る舞いを先に失敗させた。

| 対象 | Red | Green |
| --- | --- | --- |
| 起床逆算 | 05:30起床と7時間睡眠で22:30になるテスト | `SleepScheduleCalculator`を実装 |
| 利用時間 | 画面遷移で二重計上しないテスト | `UsageEventAggregator`を実装 |
| 上限通知 | 29分では通知せず30分で通知するテスト | `UsageLimitEvaluator`を実装 |
| 設定保存 | 初期値、往復保存、破損を区別する計装テスト | バージョン付きJSON保存を実装 |
| 許可案内 | 1 / 3、理由、「あとで」、次の操作を確認するComposeテスト | `PermissionPrompt`とダイアログを実装 |
| ウィジェット | 22:30、18 / 30分、未許可、3件上限のテスト | 表示モデルとWorkerを実装 |
| 表示名とアイコン | 旧名と変更済みアイコンを検出する境界確認 | 「時間管理」と旧Androidロボット資産へ修正 |

## 検証記録

| 確認 | 結果 |
| --- | --- |
| `testDebugUnitTest` | 成功 |
| `compileDebugAndroidTestKotlin` | 成功 |
| `connectedDebugAndroidTest` | 個人利用版をAndroid 17のPixel 7エミュレーターへインストールし、9件成功 |
| Galaxy S25 | ADB一覧に接続がなく、インストールと消費電力は未検証 |
| 起動時許可案内 | 「通知の許可」「1 / 3」「通知を許可」を画面で確認 |
| ウィジェット登録 | `AppWidgetManager.installedProviders`で提供者を確認 |
| 表示名 | `app_name=時間管理`、旧表示名の残存0件 |
| ランチャーアイコン | 追跡済みの旧Androidロボット資産と一致 |
| `lintDebug` | 成功、エラー0件。残る5件は依存ライブラリの更新候補のみ |
| `assembleDebug` | 成功、Debug APK 12,459,620バイトを生成 |

単体テストは22件すべて成功した。Debug APKの生成先は `app/build/outputs/apk/debug/app-debug.apk` である。生成物のメタデータでアプリIDが `com.example.timemanagement`、minSdkが26であることを確認した。

## Android上の制約

- 通知はAndroid 13以上で実行時権限が必要である。
- 正確なアラームと利用状況アクセスは、アプリ内の通常ダイアログだけでは許可できない。利用者がAndroidの設定画面で有効にする。
- WorkManagerの15分周期は正確な実行時刻を保証しない。端末の省電力制御で通知とウィジェット更新が遅れることがある。
- 通常アプリから他アプリを強制停止またはロックしない。時間到達時は通知だけを送る。

## 未確認事項

- 実際の就寝時刻まで待つ正確なアラーム通知
- XまたはTikTokを実際に30分使用したときの通知
- ホーム画面へ配置したウィジェットの最終的な見た目
- Galaxy S25でのインストール、権限付与、24時間の消費電力

上の項目は、実装済みと端末で確認済みを混同しないために残している。S25をADB接続した後に実測する。
