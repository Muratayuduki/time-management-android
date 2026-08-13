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
| `connectedDebugAndroidTest` | Android 17のPixel 7エミュレーターをGalaxy S25相当の360dp幅に設定し、時刻の非重複・整列とウィジェット文言を含む11件が成功 |
| Galaxy S25 | 専用リリース署名版1.0.3をSM-S931Zのユーザー0へ上書きし、起動に成功。1.0.3では登録アプリをスクロール一覧で全件表示する実装へ変更し、利用者の指定により追加検証は省略。権限、バックグラウンドジョブ3件、ウィジェット提供者は1.0.1時点で確認済み。再起動と消費電力は未検証 |
| 起動時許可案内 | 「通知の許可」「1 / 3」「通知を許可」を画面で確認 |
| ウィジェット登録 | `AppWidgetManager.installedProviders`で提供者を確認 |
| 表示名 | `app_name=時間管理`、旧表示名の残存0件 |
| ランチャーアイコン | 追跡済みの旧Androidロボット資産と一致 |
| `lintDebug` | 成功、エラー0件。残る5件は依存ライブラリの更新候補のみ |
| `assembleDebug` | 成功、Debug APK 12,459,620バイトを生成 |
| `assembleRelease` | 成功、専用の4,096ビットRSA鍵で署名したRelease APKを生成 |

単体テストは22件すべて成功した。Debug APKの生成先は `app/build/outputs/apk/debug/app-debug.apk`、常用版は `app/build/outputs/apk/release/app-release.apk` である。前版1.0.1（versionCode 2）はAPK Signature Scheme v2で検証に成功し、SHA-256は `42DA86B62CC1A0516FDCEA032B4C3BF0E574AD0972DE2B0B05CAE5B0B41AECF5` だった。グラフ縮小版1.0.2（versionCode 3）は生成とGalaxy S25への上書き・起動に成功し、利用者の指定により追加検証は省略した。ウィジェット全件表示版1.0.3（versionCode 4）も生成とGalaxy S25への上書き・起動に成功し、追加検証とレビューは利用者の指定により省略した。生成物のメタデータでアプリIDが `com.example.timemanagement`、minSdkが26であることを確認した。

## Android上の制約

- 通知はAndroid 13以上で実行時権限が必要である。
- 正確なアラームと利用状況アクセスは、アプリ内の通常ダイアログだけでは許可できない。利用者がAndroidの設定画面で有効にする。
- WorkManagerの15分周期は正確な実行時刻を保証しない。端末の省電力制御で通知とウィジェット更新が遅れることがある。
- 通常アプリから他アプリを強制停止またはロックしない。時間到達時は通知だけを送る。

## 未確認事項

- 実際の就寝時刻まで待つ正確なアラーム通知
- XまたはTikTokを実際に30分使用したときの通知
- ホーム画面へ配置したウィジェットの最終的な見た目
- Galaxy S25の再起動後におけるアプリ残存、就寝通知の再予約、バックグラウンドジョブの維持
- Galaxy S25で24時間使用したときの消費電力

上の項目は、実装済みと端末で確認済みを混同しないために残している。再起動と24時間使用が可能な時点で実測する。
