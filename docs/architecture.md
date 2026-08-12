# 時間管理 アーキテクチャ

更新日: 2026-08-12

## 構成

このアプリは、画面、端末API、保存、計算を分けている。日時計算と利用時間の集計はAndroid APIへ依存しないため、JVMの単体テストで確認できる。通知、利用状況、ウィジェットはAndroid側の境界として実装した。

```text
Compose UI ── MainActivity ── SharedPreferencesSettingsRepository
    │              │
    │              ├── SleepScheduleCalculator ── BedtimeAlarmScheduler
    │              ├── AndroidUsageStatsSource ── UsageEventAggregator
    │              └── WorkManager
    │                    ├── UsageLimitCheckWorker ── NotificationPublisher
    │                    └── WidgetUpdateWorker ── AppWidgetManager
    │
    └── NeruGyakusanUiState / NeruGyakusanActions
```

内部クラスと名前空間には初期の開発名 `NeruGyakusan` が残る。ランチャーへ表示する正式名はリソースの「時間管理」である。個人利用版を課題用アプリとは別のアプリとしてインストールできるよう、アプリIDは `com.example.timemanagement` とした。Kotlinの名前空間は `com.example.nerugyakusan` のまま維持し、動作に不要な一括改名は行わない。

## 責務

| 区分 | 主な実装 | 責務 |
| --- | --- | --- |
| 画面 | `ui/`、`MainActivity.kt` | 3画面の状態表示、入力、許可案内、OS設定への遷移 |
| 計算 | `domain/` | 次の起床予定、就寝目安、利用時間集計、上限到達判定 |
| 保存 | `data/` | バージョン付きJSONの保存、未保存と破損の区別 |
| 就寝通知 | `notifications/` | 通知チャネル、正確なアラーム、再起動後の再登録 |
| 利用時間 | `usage/` | AppOps確認、UsageEvents取得、15分周期の確認 |
| ウィジェット | `widget/` | 表示モデル生成、RemoteViews更新、更新要求の一意化 |

## 起床予定と就寝通知

`SleepScheduleCalculator` は、日付指定予定を曜日予定より優先して次の起床日時を返す。就寝目安は起床日時から目標睡眠時間を引いて求める。

就寝通知を有効にした場合、`BedtimeAlarmScheduler` が未来にある直近の就寝目安を探す。Android 12以上で正確なアラームの特別アクセスがないときは予約せず、UIへ `PermissionRequired` を返す。端末の再起動、時刻変更、タイムゾーン変更、特別アクセス付与は `RescheduleReceiver` が受け取る。

## 利用時間と通知

`AndroidUsageStatsSource` は、当日0:00より前から継続している画面も数えられるよう、前日0:00から `UsageEvents` を取得する。`UsageEventAggregator` が対象期間へ切り詰め、同時に前面だった区間を重複計上しない。

`UsageLimitCheckWorker` は15分周期と手動実行の両方で起動する。対象アプリの本日使用時間が上限以上になり、当日に未通知であれば通知する。通知済み日を保存して、同じ日に二重通知しない。

## 許可案内

Androidは三つの許可を一括で処理しない。アプリは説明ダイアログを次の順で表示する。

1. 通知。Android 13以上では実行時権限ダイアログへ進む。
2. 正確なアラーム。Android 12以上では特別アクセス設定へ進む。
3. 利用状況アクセス。専用の設定画面へ進む。

設定画面から戻るたびに実際の許可状態を読み直す。「あとで」を選んだ項目はその起動中だけ除外し、予定の閲覧と編集は止めない。

## ウィジェット更新

`NeruGyakusanWidgetProvider` は、追加時とOSからの更新通知で `WidgetUpdateWorker` を要求する。アプリ起動、設定保存、利用時間更新、15分周期の確認でも同じ一意作業を要求するため、短時間に複数回発生しても最後の要求へまとめられる。

Workerは次の順で処理する。

1. 登録済みウィジェットIDを取得する。0件なら終了する。
2. 設定を読み、利用状況アクセスを確認する。
3. 必要な場合だけUsageEventsを読む。
4. `WidgetDisplayModelFactory` で表示文を作る。
5. `WidgetRenderer` がRemoteViewsを更新する。

ウィジェットは最大3件だけを表示する。利用状況アクセスがなければ0分を作らず、許可が必要であることを表示する。

## 保存と失敗

設定は `neru_gyakusan_settings` のSharedPreferencesへJSONとして保存する。形式にはバージョン1を付けた。キーがなければ初期設定を返すが、JSON破損や形式不一致は `Corrupt` としてUIへ返す。破損を初期値で上書きせず、利用者が「設定を初期化」を選ぶまで保持する。

ネットワーク権限、広告SDK、解析SDKは使用しない。起床予定、アプリ一覧、利用時間は端末内だけで処理する。
