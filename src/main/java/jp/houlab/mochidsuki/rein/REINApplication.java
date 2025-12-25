package jp.houlab.mochidsuki.rein;

import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.REINServer;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.houlab.mochidsuki.rein.ui.ChatListScreen;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.app.IApplication;
import jp.moyashi.phoneos.core.service.hardware.SIMInfo;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PImage;

/**
 * REIN メッセンジャーアプリケーション
 * LINEのプロフィールとトーク機能をパロディ化したアプリ
 */
public class REINApplication implements IApplication {
    private static final String APP_ID = "jp.houlab.mochidsuki.rein";
    private static final String APP_NAME = "REIN";
    private static final String APP_VERSION = "1.0.0";

    private Kernel kernel;
    private VFSCacheManager cacheManager;
    private REINServer server;
    private REINClient client;
    private String userId;

    @Override
    public String getApplicationId() {
        return APP_ID;
    }

    @Override
    public String getName() {
        return APP_NAME;
    }

    @Override
    public String getVersion() {
        return APP_VERSION;
    }

    @Override
    public PImage getIcon() {
        return null;
    }

    @Override
    public void onInitialize(Kernel kernel) {
        System.out.println("[REIN] onInitialize called");
        initializeServices(kernel);
    }

    @Override
    public Screen getEntryScreen(Kernel kernel) {
        if (this.kernel == null) {
            initializeServices(kernel);
        }
        return new ChatListScreen(kernel, cacheManager, client);
    }

    @Override
    public void onDestroy() {
        System.out.println("[REIN] Application destroyed");
    }

    /**
     * サービスを初期化します
     */
    private void initializeServices(Kernel kernel) {
        this.kernel = kernel;

        // VFSCacheManagerを初期化
        this.cacheManager = new VFSCacheManager(kernel.getVFS());
        cacheManager.initializeDirectories();

        // SIM情報からユーザーIDと名前を取得
        SIMInfo simInfo = kernel.getSIMInfo();
        if (simInfo != null && simInfo.isAvailable()) {
            this.userId = simInfo.getOwnerUUID();
            System.out.println("[REIN] User ID: " + userId);
        } else {
            this.userId = "00000000-0000-0000-0000-000000000000";
            System.out.println("[REIN] Using default user ID");
        }

        // サーバーとクライアントを初期化
        this.server = new REINServer(kernel.getVirtualRouter(), cacheManager);
        this.client = new REINClient(kernel.getVirtualRouter(), userId);

        // バックグラウンドサービスとして登録
        kernel.getServiceManager().registerBackgroundService(APP_ID);

        System.out.println("[REIN] Services initialized successfully");
    }

    // ========== ゲッター ==========

    public VFSCacheManager getCacheManager() {
        return cacheManager;
    }

    public REINServer getServer() {
        return server;
    }

    public REINClient getClient() {
        return client;
    }

    public String getUserId() {
        return userId;
    }
}
