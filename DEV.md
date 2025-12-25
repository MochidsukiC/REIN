承知いたしました。これまでの議論でFIXした内容に基づき、MochiMobileOS向けアプリケーション「REIN」の仕様書を作成します。

-----

# MochiMobileOS アプリケーション「REIN」仕様書

## 1\. 概要

### 1.1. 文書目的

本文書は、MochiMobileOS（以下、OS）上で動作するメッセンジャーアプリケーション「REIN」の機能仕様およびアーキテクチャを定義する。

### 1.2. プロジェクト概要

* **アプリケーション名**: REIN
* **概要**: LINE風のパロディメッセンジャーアプリ。
* **主要機能**:
    * プロフィール機能（自分の情報、友だちの情報）
    * トーク機能（1対1チャット、グループチャット）
    * オフライン対応（閲覧およびメッセージ送信）

### 1.3. 開発基盤

* **OS**: MochiMobileOS
* **開発ガイド**: `EXTERNAL_APP_DEVELOPMENT_GUIDE.md` に準拠する。
* **UI実装**: 吹き出し型UIや入力フォームの実装のため、`HTMLScreen` 基底クラスの活用を強く推奨する。

-----

## 2\. 全体アーキテクチャ (サーバー中心モデル)

本アプリは、オフライン時のUX（閲覧・操作性）を担保するため、サーバーとクライアント（VFS）が役割を分担する「サーバー中心モデル」を採用する。

### 2.1. サーバー (Source of Truth / 正)

* **責務**: 全データのマスター（正）を管理する。
* **管理データ**:
    * 全ユーザーの**プロフィール情報**（表示名、画像URL、ひとこと等）。
    * **友だち関係**（誰と誰が友だちか）。
    * **グループ情報**（グループ名、参加メンバーリスト）。
    * **全てのチャットメッセージ履歴**。
    * **メッセージ配信キュー**: オフラインの受信者宛のメッセージを一時保管し、受信者がオンラインになった際に配信する。

### 2.2. クライアント (VFS - Cache / 複)

* **責務**: サーバーから取得したデータのローカルコピー（キャッシュ）をOSのVFS（仮想ファイルシステム）に保存・管理する。
* **目的**:
    1.  オフライン時でもプロフィールや過去のチャット履歴を閲覧可能にする。
    2.  アプリ起動時や画面表示時のレスポンスを高速化する。
* **管理データ (VFSパス: `appdata/rein/`)**:
    * `my_profile.json`: 自分のプロフィール情報。
    * `friends/{UserID}.json`: 友だちのプロフィール情報。
    * `groups/{GroupID}.json`: 所属グループ情報（メンバーリスト等）。
    * `chats/{RoomID or GroupID}.json`: トーク履歴。
    * `outbox.json`: **送信キュー**（オフライン時に送信操作をしたメッセージの一時保存場所）。

-----

## 3\. 機能仕様

### 3.1. アプリケーション基本仕様 (`IApplication` 実装)

* `getApplicationId()`: `"jp.houlab.mochidsuki.rein"`
* `getName()`: `"REIN"` （ランチャーに表示される名前）
* `getVersion()`: `"1.0.0"`
* `getIcon()`: アプリケーションアイコン（`PImage`）をリソースから読み込む。現在はnull（デフォルト白アイコン）。
* `getEntryScreen(Kernel kernel)`: アプリ起動時に表示されるメイン画面（`ChatListScreen`）を返す。
* `onInitialize(Kernel kernel)`:
    * VFSディレクトリ構造を初期化。
    * `kernel.getServiceManager().registerBackgroundService()` を呼び出し、本アプリをバックグラウンドサービスとして登録する。
    * `kernel.getSIMInfo()` を参照し、UserID (UUID) と初期名を取得。
    * REINServer、REINClientを初期化。
* `onDestroy()`: アプリ終了時のクリーンアップ。

### 3.2. プロフィール機能

* **自分のプロフィール**:
    * ユーザーは「表示名」「ひとこと」「プロフィール画像」を編集できる。
    * 編集内容はサーバーに更新リクエストとして送信される。
    * サーバーからの更新成功応答後、VFSキャッシュ (`my_profile.json`) も更新される。
* **友だちのプロフィール**:
    * サーバーから取得した友だちリストに基づき、各プロフィール情報をVFS (`friends/`) にキャッシュする。
    * アプリは常にVFSキャッシュを読み込んで画面を表示する。
    * これにより、友だち本人や自端末がオフラインでもプロフィール閲覧が可能である。

### 3.3. トーク機能 (`HTMLScreen` 実装推奨)

* **1対1チャット**: 2者間のチャット。
* **グループチャット**: 3人以上が参加可能なチャット。
    * **UI**: 自分以外の発言者の吹き出し上部には、VFSキャッシュ (`friends/`) から取得した「送信者名」を表示する。
* **メッセージのコピー**:
    * メッセージの長押し（または `MochiOS` API を介したカスタムイベント）により、`kernel.getClipboardManager().copyText()` を呼び出し、メッセージ本文をクリップボードにコピーする。

-----

## 4\. データフロー (オフライン対応)

### 4.1. メッセージ送信 (送信者側)

送信者が「送信」ボタンを押した瞬間のネットワーク状態 (`kernel.getMobileDataSocket().isAvailable()` 等で判定) によって動作が分岐する。

* **Case A: 送信者がオンラインの場合**

    1.  アプリはメッセージを即座に**サーバーへ**送信する。
    2.  サーバーから「受信成功」の応答を受信する。
    3.  アプリはVFSの `chats/{RoomID}.json` キャッシュにメッセージを「送信完了」として追記保存する。
    4.  UI（吹き出し）を更新する。

* **Case B: 送信者がオフラインの場合**

    1.  アプリは**サーバーへの送信に失敗**したことを検知する。
    2.  アプリはメッセージをローカルVFSの `appdata/rein/outbox.json` (送信キュー) に追記保存する。
    3.  UI（吹き出し）は更新するが、「送信中...」（時計マークなど）のインジケーターを表示する。

### 4.2. 送信者のオンライン復帰 (同期)

1.  `ServiceManager` によりバックグラウンドで動作中のアプリが、ネットワーク復帰を検知する (`tick()` または `background()` メソッド内)。
2.  `outbox.json` に溜まっていたメッセージを読み出し、**サーバーへ**送信する。
3.  サーバーから「受信成功」が返ってきたメッセージを `outbox.json` から削除し、UI（該当画面表示時）の「送信中...」インジケーターを消去する。

### 4.3. メッセージ配信 (サーバー側)

サーバーは、送信者からメッセージ（上記 4.1-A または 4.2-2）を受信した際、**受信者**の状態を確認する。

* **受信者がオンラインの場合**: サーバーは即座にメッセージをプッシュ配信する。
* **受信者がオフラインの場合**: サーバーはメッセージを「未配信キュー」に保管する。

#### 4.4. メッセージ受信 (受信者側)
> 1.  受信者のアプリが（起動時またはバックグラウンドサービスで）オンラインになり、サーバーに接続します。
> 2.  サーバーは「未配信キュー」に溜まっていたメッセージをまとめて配信します。
> 3.  受信者のアプリは、受け取ったメッセージをVFS (`chats/`) に保存します。
> 4.  **`kernel.getNotificationManager().addNotification()` を使用し、OSに新着メッセージを通知します。**


はい、もちろんです。通知機能はメッセンジャーアプリの核となる機能ですね。

ご提案いただいた通知機能については、作成した仕様書にすでに組み込まれています。

具体的には、MochiMobileOSの`NotificationManager` を活用し、以下のタイミングでOSに通知を送信する仕様となっています。


-----

## 5\. VFSデータ構造 (`appdata/rein/`)

```
appdata/rein/
├── my_profile.json          # 自分のプロフィールキャッシュ
├── outbox.json              # オフライン時送信キュー
|
├── friends/                 # 友だちのプロフィールキャッシュ
│   ├── {UserID_A}.json
│   └── {UserID_B}.json
|
├── groups/                  # グループ情報のキャッシュ
│   ├── {GroupID_1}.json
│   └── {GroupID_2}.json
|
└── chats/                   # チャット履歴のキャッシュ
    ├── {RoomID_A-B}.json    (1:1チャット)
    └── {GroupID_1}.json     (グループチャット)
```

-----

## 6\. MochiMobileOS 活用サービス一覧

本アプリの実装には、以下のOS標準サービス（`kernel` 経由）の利用を必須とする。

| サービス | 用途 |
| :--- | :--- |
| **`HTMLScreen`** | チャットUI（吹き出し）、入力フォーム、JS-Javaブリッジ（`MochiOS` API） |
| **`VFS`** | 全データのローカルキャッシュ（`readFile`, `writeFile`） |
| **`ServiceManager`** | `registerBackgroundService` による常駐化（オフライン同期、BG受信） |
| **`NotificationManager`** | 新着メッセージのOS通知 (`addNotification`) |
| **`MobileDataSocket`** | ネットワークのオンライン/オフライン状態判定 |
| **`SIMInfo`** | 初回アカウント登録時のユーザーID (UUID) と名前の取得 |
| **`ClipboardManager`** | メッセージのコピー機能 (`copyText`) |
| **`Screen` (`tick`, `background`)**| `ServiceManager` によるバックグラウンド処理の実行 |
| **`PermissionManager`** | (将来拡張) 画像選択（`STORAGE`） |
| **`ActivityManager (Intent)`** | (将来拡張) 画像選択（`ACTION_PICK`） |
| **`NotificationManager`** | **新着メッセージのOS通知 (`addNotification`)** |

-----

## 7\. TODO

### 7.1. UI機能の未実装
- [x] ChatListScreen: タブ切り替え機能（トーク/友だち/グループ）
- [x] ChatListScreen: 友だち選択画面（新規トーク作成時）
- [ ] ChatListScreen: 設定画面
- [ ] ChatScreen: チャット名の取得（友だち名をVFSキャッシュから取得）
- [ ] ChatScreen: 送信者名の取得（グループチャット時）
- [ ] ChatScreen: メッセージ長押しでコピー機能
- [ ] ProfileScreen: プロフィール画像変更機能

### 7.2. バックグラウンド機能の未実装
- [ ] REINBackgroundService: サーバーから未配信メッセージを取得
- [ ] REINBackgroundService: 友だちリストを更新

### 7.3. 通信機能の未実装
- [ ] REINClient: リクエストIDベースのコールバック呼び出し
- [ ] REINClient: 受信メッセージのVFSキャッシュ保存と通知表示
- [ ] REINServer: オンライン/オフライン判定ロジック

-----

## 8\. 問題点

現在確認されている問題はありません。

-----

## 9\. 変更履歴

### 2025-12-25
- **IApplication インターフェース準拠対応**
  - `REINApplication.java` を MMOS の正しい `IApplication` インターフェースに準拠させる修正
  - メソッド名変更: `getApplicationName()` → `getName()`, `createMainScreen()` → `getEntryScreen(Kernel)` など
  - `VFSCacheManager.java`: VFSクラスのインポートパスを `jp.moyashi.phoneos.core.service.VFS` に修正
  - `REINServer.java`: `packet.getLong()` を `((Number) packet.get()).longValue()` に修正
  - `REINBackgroundService.java`: `NotificationManager.addNotification()` の引数を正しい形式に修正
- **タブ切り替え・新規チャット作成機能**
  - `ChatListScreen.java`: 「トーク」「友だち」「グループ」タブの切り替え機能を実装
  - `ChatListScreen.java`: 各タブごとのリスト表示（友だち一覧、グループ一覧）を実装
  - `FriendSelectScreen.java`: 新規作成（+ボタンから友だちを選択して新規チャット作成）
- **ビルド・配置**
  - `mvn package` でJARビルド成功
  - `mochi_os_data/apps/REIN-1.0-SNAPSHOT.jar` に配置完了