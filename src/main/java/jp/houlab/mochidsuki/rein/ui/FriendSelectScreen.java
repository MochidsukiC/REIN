package jp.houlab.mochidsuki.rein.ui;

import jp.houlab.mochidsuki.rein.model.Chat;
import jp.houlab.mochidsuki.rein.model.User;
import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * 友だち選択画面
 * 新規チャット作成時に友だちを選択するための画面
 */
public class FriendSelectScreen implements Screen {
    private final Kernel kernel;
    private final VFSCacheManager cacheManager;
    private final REINClient client;

    private List<User> friends;
    private int scrollOffset = 0;
    private boolean initialized = false;

    // UI定数
    private static final int HEADER_HEIGHT = 60;
    private static final int ITEM_HEIGHT = 70;
    private static final int MARGIN = 15;

    // 色定義
    private static final int COLOR_PRIMARY = 0xFF06C755;
    private static final int COLOR_BACKGROUND = 0xFFF5F5F5;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_PRIMARY = 0xFF333333;
    private static final int COLOR_TEXT_SECONDARY = 0xFF666666;
    private static final int COLOR_TEXT_TERTIARY = 0xFF999999;
    private static final int COLOR_BORDER = 0xFFE0E0E0;

    public FriendSelectScreen(Kernel kernel, VFSCacheManager cacheManager, REINClient client) {
        this.kernel = kernel;
        this.cacheManager = cacheManager;
        this.client = client;
    }

    @Override
    public void setup(PGraphics pg) {
        System.out.println("[FriendSelectScreen] Setup");
        loadFriends();
        initialized = true;
    }

    /**
     * 友だちリストを読み込みます
     */
    private void loadFriends() {
        friends = cacheManager.loadAllFriends();
        System.out.println("[FriendSelectScreen] Loaded " + friends.size() + " friends");
    }

    @Override
    public void draw(PGraphics pg) {
        if (!initialized) return;

        // 背景
        pg.background(COLOR_BACKGROUND);

        // ヘッダー
        drawHeader(pg);

        // 友だちリスト
        drawFriendList(pg);
    }

    /**
     * ヘッダーを描画
     */
    private void drawHeader(PGraphics pg) {
        pg.fill(COLOR_PRIMARY);
        pg.noStroke();
        pg.rect(0, 0, pg.width, HEADER_HEIGHT);

        // 戻るボタン
        pg.fill(COLOR_WHITE);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(24);
        pg.text("←", MARGIN, HEADER_HEIGHT / 2);

        // タイトル
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(20);
        pg.text("友だちを選択", pg.width / 2, HEADER_HEIGHT / 2);
    }

    /**
     * 友だちリストを描画
     */
    private void drawFriendList(PGraphics pg) {
        int listY = HEADER_HEIGHT;
        int listHeight = pg.height - listY;

        pg.pushMatrix();
        pg.translate(0, listY - scrollOffset);

        if (friends == null || friends.isEmpty()) {
            drawEmptyState(pg, listY, listHeight);
        } else {
            for (int i = 0; i < friends.size(); i++) {
                drawFriendItem(pg, friends.get(i), i * ITEM_HEIGHT);
            }
        }

        pg.popMatrix();
    }

    /**
     * 空の状態を描画
     */
    private void drawEmptyState(PGraphics pg, int y, int height) {
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(48);
        pg.text("👥", pg.width / 2, y + height / 2 - 40);

        pg.textSize(16);
        pg.text("友だちがいません", pg.width / 2, y + height / 2 + 20);

        pg.textSize(12);
        pg.text("まずは友だちを追加しましょう", pg.width / 2, y + height / 2 + 50);
    }

    /**
     * 友だちアイテムを描画
     */
    private void drawFriendItem(PGraphics pg, User friend, int y) {
        // 背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, ITEM_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, y + ITEM_HEIGHT - 1, pg.width, y + ITEM_HEIGHT - 1);

        // アイコン
        int iconSize = 45;
        int iconX = MARGIN + iconSize / 2;
        int iconY = y + ITEM_HEIGHT / 2;

        pg.fill(0xFFDDDDDD);
        pg.noStroke();
        pg.ellipse(iconX, iconY, iconSize, iconSize);

        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(22);
        pg.text("👤", iconX, iconY);

        // 名前
        int textX = MARGIN * 2 + iconSize;
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(16);
        String displayName = friend.getDisplayName() != null ? friend.getDisplayName() : "Unknown";
        pg.text(displayName, textX, iconY);
    }

    @Override
    public void mousePressed(PGraphics pg, int mouseX, int mouseY) {
        System.out.println("[FriendSelectScreen] mousePressed at (" + mouseX + ", " + mouseY + ")");

        // 戻るボタン
        if (mouseY < HEADER_HEIGHT) {
            if (mouseX < 60) {
                goBack();
                return;
            }
        }

        // 友だちアイテムのクリック
        int listY = HEADER_HEIGHT;
        if (mouseY > listY) {
            int clickedIndex = (mouseY - listY + scrollOffset) / ITEM_HEIGHT;
            if (friends != null && clickedIndex >= 0 && clickedIndex < friends.size()) {
                selectFriend(friends.get(clickedIndex));
            }
        }
    }

    /**
     * 友だちを選択してチャットを作成
     */
    private void selectFriend(User friend) {
        System.out.println("[FriendSelectScreen] Selected friend: " + friend.getUserId());

        // 自分のユーザーIDを取得
        String myUserId = getMyUserId();

        // チャットIDを生成（小さい方のIDを先に）
        String chatId;
        if (myUserId.compareTo(friend.getUserId()) < 0) {
            chatId = myUserId + "_" + friend.getUserId();
        } else {
            chatId = friend.getUserId() + "_" + myUserId;
        }

        // 既存のチャットがあるか確認
        Chat existingChat = cacheManager.loadChat(chatId);
        if (existingChat == null) {
            // 新規チャットを作成
            Chat newChat = new Chat(chatId, Chat.ChatType.DIRECT);
            newChat.addMember(myUserId);
            newChat.addMember(friend.getUserId());
            cacheManager.saveChat(newChat);
            System.out.println("[FriendSelectScreen] Created new chat: " + chatId);
        }

        // チャット画面を開く
        ChatScreen chatScreen = new ChatScreen(kernel, chatId, cacheManager, client, myUserId);
        kernel.getScreenManager().pushScreen(chatScreen);
    }

    /**
     * 自分のユーザーIDを取得
     */
    private String getMyUserId() {
        User myProfile = cacheManager.loadMyProfile();
        if (myProfile != null) {
            return myProfile.getUserId();
        }
        // フォールバック
        return "default_user";
    }

    /**
     * 前の画面に戻る
     */
    private void goBack() {
        if (kernel != null && kernel.getScreenManager() != null) {
            kernel.getScreenManager().popScreen();
        }
    }

    @Override
    public void tick() {
    }

    @Override
    public void mouseDragged(PGraphics pg, int mouseX, int mouseY) {
    }

    @Override
    public void mouseReleased(PGraphics pg, int mouseX, int mouseY) {
    }

    @Override
    public void keyPressed(PGraphics pg, char key, int keyCode) {
        if (key == 27) { // ESC
            goBack();
        }
    }

    @Override
    public void cleanup(PGraphics pg) {
        System.out.println("[FriendSelectScreen] Cleanup");
    }

    @Override
    public String getScreenTitle() {
        return "友だちを選択";
    }
}
