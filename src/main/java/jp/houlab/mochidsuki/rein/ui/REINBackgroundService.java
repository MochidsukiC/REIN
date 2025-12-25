package jp.houlab.mochidsuki.rein.ui;

import jp.houlab.mochidsuki.rein.model.Message;
import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.service.hardware.MobileDataSocket;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PGraphics;

import java.util.List;

/**
 * REINのバックグラウンドサービス
 * オフライン時の送信キュー管理と新着メッセージの通知を行います
 */
public class REINBackgroundService implements Screen {
    private final Kernel kernel;
    private final VFSCacheManager cacheManager;
    private final REINClient client;

    private int tickCounter = 0;
    private boolean wasOnline = false;

    public REINBackgroundService(Kernel kernel, VFSCacheManager cacheManager, REINClient client) {
        this.kernel = kernel;
        this.cacheManager = cacheManager;
        this.client = client;
    }

    @Override
    public void setup(PGraphics pg) {
        System.out.println("[REIN Background] Service initialized");
    }

    @Override
    public void backgroundInit() {
        System.out.println("[REIN Background] Background service initialized");

        // 初回起動時にオンライン状態をチェック
        checkAndSyncOutbox();
    }

    @Override
    public void background() {
        // 5秒ごとに同期処理を実行（60 FPS想定で300フレーム）
        tickCounter++;
        if (tickCounter % 300 == 0) {
            performBackgroundSync();
        }
    }

    @Override
    public void tick() {
        // バックグラウンドでも実行される軽量な処理
        // ネットワーク状態の変化を検知
        checkNetworkStateChange();
    }

    @Override
    public void draw(PGraphics pg) {
        // フォアグラウンド時の描画（バックグラウンドサービスでは基本的に使用しない）
        pg.background(255);
        pg.fill(0);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(16);
        pg.text("REIN Background Service", pg.width / 2, pg.height / 2);
    }

    /**
     * バックグラウンド同期処理を実行します
     */
    private void performBackgroundSync() {
        // オフライン送信キューをチェック
        checkAndSyncOutbox();

        // TODO: サーバーから未配信メッセージを取得
        // TODO: 友だちリストを更新
    }

    /**
     * ネットワーク状態の変化を検知します
     */
    private void checkNetworkStateChange() {
        MobileDataSocket socket = kernel.getMobileDataSocket();
        boolean isOnline = socket != null && socket.isAvailable();

        // オフライン→オンラインに変化した場合
        if (!wasOnline && isOnline) {
            System.out.println("[REIN Background] Network came online");
            onNetworkRestored();
        }

        wasOnline = isOnline;
    }

    /**
     * ネットワークが復帰した時の処理
     */
    private void onNetworkRestored() {
        // 送信キューを同期
        checkAndSyncOutbox();

        // 通知を表示
        kernel.getNotificationManager().addNotification(
                "REIN",
                "ネットワーク復帰",
                "ネットワークに再接続しました",
                1  // 優先度: 通常
        );
    }

    /**
     * 送信キューをチェックして同期します
     */
    private void checkAndSyncOutbox() {
        MobileDataSocket socket = kernel.getMobileDataSocket();
        if (socket == null || !socket.isAvailable()) {
            // オフラインの場合は何もしない
            return;
        }

        // 送信キューを読み込み
        List<Message> outbox = cacheManager.loadOutbox();
        if (outbox.isEmpty()) {
            return;
        }

        System.out.println("[REIN Background] Syncing " + outbox.size() + " messages from outbox");

        // 各メッセージを送信
        for (Message message : outbox) {
            try {
                // サーバーに送信
                client.sendMessage(message.getChatId(), message.getContent());

                // 送信成功したらキューから削除
                cacheManager.removeFromOutbox(message.getMessageId());

                // チャット履歴に追加（送信済みフラグを立てる）
                message.setSent(true);
                cacheManager.addMessageToChat(message.getChatId(), message);

                System.out.println("[REIN Background] Message sent successfully: " + message.getMessageId());

            } catch (Exception e) {
                System.err.println("[REIN Background] Failed to send message: " + e.getMessage());
                // 送信に失敗した場合はキューに残す
                break;
            }
        }
    }

    /**
     * 新着メッセージを通知します
     */
    public void notifyNewMessage(Message message, String senderName) {
        kernel.getNotificationManager().addNotification(
                "REIN",
                senderName != null ? senderName : "新着メッセージ",
                message.getContent(),
                2  // 優先度: 高
        );
    }

    @Override
    public void onForeground() {
        System.out.println("[REIN Background] Service brought to foreground");
    }

    @Override
    public void onBackground() {
        System.out.println("[REIN Background] Service moved to background");
    }

    @Override
    public void mousePressed(PGraphics pg, int mouseX, int mouseY) {
        // バックグラウンドサービスでは使用しない
    }

    @Override
    public void mouseDragged(PGraphics pg, int mouseX, int mouseY) {
        // バックグラウンドサービスでは使用しない
    }

    @Override
    public void mouseReleased(PGraphics pg, int mouseX, int mouseY) {
        // バックグラウンドサービスでは使用しない
    }

    @Override
    public void keyPressed(PGraphics pg, char key, int keyCode) {
        // バックグラウンドサービスでは使用しない
    }

    @Override
    public void cleanup(PGraphics pg) {
        System.out.println("[REIN Background] Service cleaned up");
    }

    @Override
    public String getScreenTitle() {
        return "REIN Background Service";
    }
}
