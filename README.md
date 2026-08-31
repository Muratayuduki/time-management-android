# 時間管理

起床予定から就寝目安を逆算し、指定したアプリの使用時間が上限へ達したことを知らせる、個人利用向けAndroidアプリです。Galaxy S25を含むAndroid 8.0以降へインストールできます。

課題用アプリとは別にインストールできるよう、アプリIDは `com.example.timemanagement` としています。設定と使用時間の集計は端末内で完結し、インターネットへ送信しません。

## 主な機能

- 曜日ごとの起床時刻と日付指定の予定を登録する
- 目標睡眠時間から次の就寝目安を計算する
- 就寝目安になったら通知する
- 監視するアプリと使用時間の上限を5分単位で設定する
- 当日の使用時間が上限へ達したら、アプリごとに1日1回通知する
- 次の就寝目安と監視アプリ最大3件の使用時間をウィジェットへ表示する

## 使用時間の自動更新

初回起動後は、WorkManagerが約15分ごとに使用時間を自動確認します。次の場合にも更新します。

- アプリの起動または再表示
- 設定の変更
- 画面の「更新」を押したとき
- 定期確認が実行されたとき

AndroidとSamsungの省電力制御により、バックグラウンド更新は15分より遅れる場合があります。秒単位のリアルタイム監視や常駐フォアグラウンドサービスは使用していません。

手動更新だけの場合、アプリを閉じている間の追加消費はほぼありません。自動更新では最大96回/日の確認要求がありますが、処理は端末内の使用履歴の読取りとウィジェット更新だけです。正確な電池消費率は端末設定と利用状況で変わるため、S25で24時間計測して確認します。

## Galaxy S25へ常用版をインストールする

常用版には、プロジェクト専用のリリース署名を使用します。`signing/time-management-release.p12` と `keystore.properties` がそろった環境で、USB接続したS25へインストールする場合は次のコマンドを実行します。

```powershell
.\gradlew.bat assembleRelease
adb -d install -r app\build\outputs\apk\release\app-release.apk
```

インストール後はUSB接続を外しても、端末を再起動してもアプリは残ります。更新版も同じ署名鍵で署名すると、端末内の設定を残したまま上書きできます。

`signing/time-management-release.p12` と `keystore.properties` は秘密情報を含むためGit管理外です。この2ファイルを一組として、暗号化した別媒体へバックアップしてください。署名鍵を失うと同じアプリとして更新できず、アンインストールして入れ直すと端末内の設定も失われます。

## 別PCのAndroid Studioへ移行する

1. `artifacts/time-management-android.zip` を別PCへコピーします。
2. ZIPを任意のASCIIパスへ展開します。例: `C:\vscode\time-management-android`
3. Android Studioで展開したフォルダを開きます。
4. Gradle Syncの完了を待ちます。初回だけGradleと依存ライブラリのダウンロードが必要です。
5. JDKはAndroid StudioのEmbedded JDK、またはJDK 17を選びます。
6. 動作確認だけなら実行対象を `app`、接続先をGalaxy S25にしてRunを押します。常用版は前節の署名ファイルも安全に移し、`assembleRelease` で作成します。

ZIPにはGradle Wrapperを含みます。`local.properties`、Android SDK、JDK、ビルドキャッシュ、`.idea`、`.git`は端末固有または再生成可能なため含めません。

## Galaxy S25で初回に行うこと

1. 開発者向けオプションとUSBデバッグ、またはワイヤレスデバッグを有効にします。
2. 前節のリリースAPKをインストールします。
3. 起動時の案内に従い、通知、アラームとリマインダー、利用状況へのアクセスを許可します。
4. ホーム画面を長押しし、「ウィジェット」から「時間管理」を追加します。

自動更新が大きく遅れる場合は、S25の「設定」→「バッテリー」→「バックグラウンドでの使用を制限」で、「時間管理」が「ディープスリープ中のアプリ」に入っていないか確認してください。ディープスリープではバックグラウンド処理が止まります。最初はOS既定の最適化設定で使用し、「スリープ状態にしないアプリ」への追加は、遅延を確認した場合だけ行います。詳しくは[Samsung公式の説明](https://www.samsung.com/ca/support/mobile-devices/galaxy-phone-sleeping-apps/)を参照してください。

Android Studioでの実機接続手順は、[Android公式手順](https://developer.android.com/studio/run/device)も参照してください。

## 開発環境

- Android Studio
- Kotlin 2.2.10
- Jetpack Compose、Material 3
- WorkManager 2.11.2
- minSdk 26、compileSdk / targetSdk 37
- Gradle 9.5.0
- JDK 17

## コマンドで確認する

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat compileDebugAndroidTestKotlin
.\gradlew.bat lintDebug assembleDebug
.\gradlew.bat assembleRelease
```

デバッグAPKは `app/build/outputs/apk/debug/app-debug.apk`、署名済み常用版は `app/build/outputs/apk/release/app-release.apk` に生成されます。

## 技術資料

- [企画書](docs/proposal.md)
- [機能要求一覧・MoSCoW分析](docs/requirements-moscow.md)
- [仕様書](docs/spec.md)
- [設計資料](docs/architecture.md)
- [UI設計](docs/ui-design.md)
- [開発レポート](docs/development-report.md)
- [発表資料（最終調整版・HTML）](presentation/final-presentation.html)
- [デモ動画（YouTube設定・ウィジェット表示まで）](presentation/time-management-demo.mp4)
