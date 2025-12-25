package jp.houlab.mochidsuki.rein.ui;

import jp.houlab.mochidsuki.rein.model.Chat;
import jp.houlab.mochidsuki.rein.model.Group;
import jp.houlab.mochidsuki.rein.model.User;
import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * トーク一覧画面（Processing ネイティブ実装）
 */
public class ChatListScreen implements Screen {
    private final Kernel kernel;
    private final VFSCacheManager cacheManager;
    private final REINClient client;

    // タブの種類
    private enum Tab {
        TALK,    // トーク一覧
        FRIENDS, // 友だち一覧
        GROUPS   // グループ一覧
    }

    private Tab activeTab = Tab.TALK;
    private List<Chat> chats;
    private List<User> friends;
    private List<Group> groups;
    private int scrollOffset = 0;
    private boolean initialized = false;

    // UI定数
    private static final int HEADER_HEIGHT = 60;
    private static final int TAB_HEIGHT = 50;
    private static final int CHAT_ITEM_HEIGHT = 80;
    private static final int MARGIN = 15;

    // 色定義
    private static final int COLOR_PRIMARY = 0xFF06C755;      // LINE緑
    private static final int COLOR_BACKGROUND = 0xFFF5F5F5;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_PRIMARY = 0xFF333333;
    private static final int COLOR_TEXT_SECONDARY = 0xFF666666;
    private static final int COLOR_TEXT_TERTIARY = 0xFF999999;
    private static final int COLOR_BORDER = 0xFFE0E0E0;

    public ChatListScreen(Kernel kernel, VFSCacheManager cacheManager, REINClient client) {
        this.kernel = kernel;
        this.cacheManager = cacheManager;
        this.client = client;
    }

    @Override
    public void setup(PGraphics pg) {
        System.out.println("[ChatListScreen] Setup");
        loadChats();
        initialized = true;
    }

    /**
     * チャットリストを読み込みます
     */
    private void loadChats() {
        chats = cacheManager.loadAllChats();
        // 最後のメッセージ時刻でソート（降順）
        chats.sort((a, b) -> Long.compare(b.getLastMessageTime(), a.getLastMessageTime()));
    }

    @Override
    public void draw(PGraphics pg) {
        if (!initialized) return;

        // 背景
        pg.background(COLOR_BACKGROUND);

        // ヘッダー
        drawHeader(pg);

        // タブバー
        drawTabBar(pg);

        // チャットリスト
        drawChatList(pg);

        // FAB（新規作成ボタン）
        drawFAB(pg);
    }

    /**
     * ヘッダーを描画
     */
    private void drawHeader(PGraphics pg) {
        pg.fill(COLOR_PRIMARY);
        pg.noStroke();
        pg.rect(0, 0, pg.width, HEADER_HEIGHT);

        // タイトル
        pg.fill(COLOR_WHITE);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(24);
        pg.text("REIN", MARGIN, HEADER_HEIGHT / 2);

        // プロフィールボタン
        pg.textAlign(pg.RIGHT, pg.CENTER);
        pg.textSize(20);
        pg.text("👤", pg.width - MARGIN - 50, HEADER_HEIGHT / 2);

        // 設定ボタン
        pg.text("⚙", pg.width - MARGIN, HEADER_HEIGHT / 2);
    }

    /**
     * タブバーを描画
     */
    private void drawTabBar(PGraphics pg) {
        int tabY = HEADER_HEIGHT;
        int tabWidth = pg.width / 3;

        // 背景
        pg.fill(COLOR_WHITE);
        pg.rect(0, tabY, pg.width, TAB_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, tabY + TAB_HEIGHT - 1, pg.width, tabY + TAB_HEIGHT - 1);

        // タブ描画
        String[] tabNames = {"トーク", "友だち", "グループ"};
        Tab[] tabValues = {Tab.TALK, Tab.FRIENDS, Tab.GROUPS};

        for (int i = 0; i < tabNames.length; i++) {
            int x = i * tabWidth;
            boolean isActive = (activeTab == tabValues[i]);

            // テキスト
            pg.fill(isActive ? COLOR_PRIMARY : COLOR_TEXT_SECONDARY);
            pg.textAlign(pg.CENTER, pg.CENTER);
            pg.textSize(16);
            pg.noStroke();
            pg.text(tabNames[i], x + tabWidth / 2, tabY + TAB_HEIGHT / 2);

            // アクティブタブのアンダーライン
            if (isActive) {
                pg.fill(COLOR_PRIMARY);
                pg.rect(x, tabY + TAB_HEIGHT - 3, tabWidth, 3);
            }
        }
    }

    /**
     * リストを描画（タブに応じて内容を切り替え）
     */
    private void drawChatList(PGraphics pg) {
        int listY = HEADER_HEIGHT + TAB_HEIGHT;
        int listHeight = pg.height - listY;

        // クリッピング領域を設定
        pg.pushMatrix();
        pg.translate(0, listY - scrollOffset);

        switch (activeTab) {
            case TALK:
                drawTalkList(pg, listY, listHeight);
                break;
            case FRIENDS:
                drawFriendsList(pg, listY, listHeight);
                break;
            case GROUPS:
                drawGroupsList(pg, listY, listHeight);
                break;
        }

        pg.popMatrix();
    }

    /**
     * トーク一覧を描画
     */
    private void drawTalkList(PGraphics pg, int listY, int listHeight) {
        if (chats == null || chats.isEmpty()) {
            drawEmptyState(pg, listY, listHeight, "💬", "トークがありません", "右下のボタンから新しいトークを開始できます");
        } else {
            for (int i = 0; i < chats.size(); i++) {
                drawChatItem(pg, chats.get(i), i * CHAT_ITEM_HEIGHT);
            }
        }
    }

    /**
     * 友だち一覧を描画
     */
    private void drawFriendsList(PGraphics pg, int listY, int listHeight) {
        if (friends == null || friends.isEmpty()) {
            drawEmptyState(pg, listY, listHeight, "👥", "友だちがいません", "友だちを追加してトークを始めましょう");
        } else {
            for (int i = 0; i < friends.size(); i++) {
                drawFriendItem(pg, friends.get(i), i * CHAT_ITEM_HEIGHT);
            }
        }
    }

    /**
     * グループ一覧を描画
     */
    private void drawGroupsList(PGraphics pg, int listY, int listHeight) {
        if (groups == null || groups.isEmpty()) {
            drawEmptyState(pg, listY, listHeight, "👪", "グループがありません", "友だちを招待してグループを作成しましょう");
        } else {
            for (int i = 0; i < groups.size(); i++) {
                drawGroupItem(pg, groups.get(i), i * CHAT_ITEM_HEIGHT);
            }
        }
    }

    /**
     * 友だちアイテムを描画
     */
    private void drawFriendItem(PGraphics pg, User friend, int y) {
        // 背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, CHAT_ITEM_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, y + CHAT_ITEM_HEIGHT - 1, pg.width, y + CHAT_ITEM_HEIGHT - 1);

        // アイコン（円）
        int iconSize = 50;
        int iconX = MARGIN + iconSize / 2;
        int iconY = y + CHAT_ITEM_HEIGHT / 2;

        pg.fill(0xFFDDDDDD);
        pg.noStroke();
        pg.ellipse(iconX, iconY, iconSize, iconSize);

        // アイコン（絵文字）
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(24);
        pg.text("👤", iconX, iconY);

        // テキスト領域
        int textX = MARGIN * 2 + iconSize;
        int textY = y + CHAT_ITEM_HEIGHT / 2;

        // 名前
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(16);
        String displayName = friend.getDisplayName() != null ? friend.getDisplayName() : "Unknown";
        pg.text(displayName, textX, textY - 10);

        // ステータスメッセージ
        String statusMessage = friend.getStatusMessage();
        if (statusMessage != null && !statusMessage.isEmpty()) {
            pg.fill(COLOR_TEXT_SECONDARY);
            pg.textSize(14);
            if (statusMessage.length() > 30) {
                statusMessage = statusMessage.substring(0, 30) + "...";
            }
            pg.text(statusMessage, textX, textY + 15);
        }
    }

    /**
     * グループアイテムを描画
     */
    private void drawGroupItem(PGraphics pg, Group group, int y) {
        // 背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, CHAT_ITEM_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, y + CHAT_ITEM_HEIGHT - 1, pg.width, y + CHAT_ITEM_HEIGHT - 1);

        // アイコン（円）
        int iconSize = 50;
        int iconX = MARGIN + iconSize / 2;
        int iconY = y + CHAT_ITEM_HEIGHT / 2;

        pg.fill(0xFFCCEEFF);
        pg.noStroke();
        pg.ellipse(iconX, iconY, iconSize, iconSize);

        // アイコン（絵文字）
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(24);
        pg.text("👪", iconX, iconY);

        // テキスト領域
        int textX = MARGIN * 2 + iconSize;
        int textY = y + CHAT_ITEM_HEIGHT / 2;

        // グループ名
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(16);
        String groupName = group.getGroupName() != null ? group.getGroupName() : "グループ";
        pg.text(groupName, textX, textY - 10);

        // メンバー数
        pg.fill(COLOR_TEXT_SECONDARY);
        pg.textSize(14);
        int memberCount = group.getMemberIds() != null ? group.getMemberIds().size() : 0;
        pg.text(memberCount + "人のメンバー", textX, textY + 15);
    }

    /**
     * 空の状態を描画
     */
    private void drawEmptyState(PGraphics pg, int y, int height, String icon, String title, String subtitle) {
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(48);
        pg.text(icon, pg.width / 2, y + height / 2 - 40);

        pg.textSize(16);
        pg.text(title, pg.width / 2, y + height / 2 + 20);

        pg.textSize(12);
        pg.text(subtitle, pg.width / 2, y + height / 2 + 50);
    }

    /**
     * チャットアイテムを描画
     */
    private void drawChatItem(PGraphics pg, Chat chat, int y) {
        // 背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, CHAT_ITEM_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, y + CHAT_ITEM_HEIGHT - 1, pg.width, y + CHAT_ITEM_HEIGHT - 1);

        // アイコン（円）
        int iconSize = 50;
        int iconX = MARGIN + iconSize / 2;
        int iconY = y + CHAT_ITEM_HEIGHT / 2;

        pg.fill(0xFFDDDDDD);
        pg.noStroke();
        pg.ellipse(iconX, iconY, iconSize, iconSize);

        // アイコン（絵文字）
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(24);
        pg.text("👤", iconX, iconY);

        // テキスト領域
        int textX = MARGIN * 2 + iconSize;
        int textY = y + CHAT_ITEM_HEIGHT / 2;

        // 名前
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.TOP);
        pg.textSize(16);
        String chatName = getChatName(chat);
        pg.text(chatName, textX, textY - 20);

        // 最終メッセージ
        pg.fill(COLOR_TEXT_SECONDARY);
        pg.textSize(14);
        String lastMessage = chat.getLastMessageText() != null ? chat.getLastMessageText() : "メッセージがありません";
        if (lastMessage.length() > 30) {
            lastMessage = lastMessage.substring(0, 30) + "...";
        }
        pg.text(lastMessage, textX, textY + 5);

        // 時刻
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.textAlign(pg.RIGHT, pg.TOP);
        pg.textSize(12);
        String timeStr = formatTime(chat.getLastMessageTime());
        pg.text(timeStr, pg.width - MARGIN, textY - 20);
    }

    /**
     * チャット名を取得
     */
    private String getChatName(Chat chat) {
        // TODO: 実際の友だち名を取得
        if (chat.getType() == Chat.ChatType.GROUP) {
            return "グループチャット";
        }
        return "Friend";
    }

    /**
     * 時刻をフォーマット
     */
    private String formatTime(long timestamp) {
        if (timestamp == 0) return "";

        long now = System.currentTimeMillis();
        long diff = now - timestamp;

        // 今日の場合は時刻のみ
        if (diff < 24 * 60 * 60 * 1000) {
            java.util.Date date = new java.util.Date(timestamp);
            return String.format("%02d:%02d", date.getHours(), date.getMinutes());
        }

        // それ以外は日付
        java.util.Date date = new java.util.Date(timestamp);
        return String.format("%d/%d", date.getMonth() + 1, date.getDate());
    }

    /**
     * FABを描画
     */
    private void drawFAB(PGraphics pg) {
        int fabSize = 56;
        int fabX = pg.width - MARGIN - fabSize / 2;
        int fabY = pg.height - MARGIN - fabSize / 2;

        // 影（簡易版）
        pg.fill(0, 0, 0, 50);
        pg.noStroke();
        pg.ellipse(fabX + 2, fabY + 4, fabSize, fabSize);

        // ボタン
        pg.fill(COLOR_PRIMARY);
        pg.ellipse(fabX, fabY, fabSize, fabSize);

        // アイコン
        pg.fill(COLOR_WHITE);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(24);
        pg.text("✏", fabX, fabY);
    }

    @Override
    public void mousePressed(PGraphics pg, int mouseX, int mouseY) {
        System.out.println("[ChatListScreen] mousePressed called at (" + mouseX + ", " + mouseY + ")");
        // ヘッダーボタンのクリック判定
        if (mouseY < HEADER_HEIGHT) {
            // プロフィールボタン
            if (mouseX > pg.width - MARGIN - 80 && mouseX < pg.width - MARGIN - 30) {
                openProfile();
                return;
            }
            // 設定ボタン
            if (mouseX > pg.width - MARGIN - 30) {
                openSettings();
                return;
            }
        }

        // タブバーのクリック判定
        if (mouseY >= HEADER_HEIGHT && mouseY < HEADER_HEIGHT + TAB_HEIGHT) {
            int tabWidth = pg.width / 3;
            int clickedTab = mouseX / tabWidth;
            Tab[] tabValues = {Tab.TALK, Tab.FRIENDS, Tab.GROUPS};
            if (clickedTab >= 0 && clickedTab < tabValues.length) {
                switchTab(tabValues[clickedTab]);
            }
            return;
        }

        // FABのクリック判定
        int fabSize = 56;
        int fabX = pg.width - MARGIN - fabSize / 2;
        int fabY = pg.height - MARGIN - fabSize / 2;
        float dist = kernel.getScreenManager().getCurrentScreen() != null ?
            (float) Math.sqrt(Math.pow(mouseX - fabX, 2) + Math.pow(mouseY - fabY, 2)) : 0;

        if (dist < fabSize / 2) {
            createNewChat();
            return;
        }

        // リストアイテムのクリック判定
        int listY = HEADER_HEIGHT + TAB_HEIGHT;
        if (mouseY > listY) {
            int clickedIndex = (mouseY - listY + scrollOffset) / CHAT_ITEM_HEIGHT;
            handleListItemClick(clickedIndex);
        }
    }

    /**
     * タブを切り替えます
     */
    private void switchTab(Tab newTab) {
        if (activeTab == newTab) return;

        System.out.println("[ChatListScreen] Switching to tab: " + newTab);
        activeTab = newTab;
        scrollOffset = 0;

        // タブに応じてデータを読み込む
        switch (newTab) {
            case TALK:
                loadChats();
                break;
            case FRIENDS:
                loadFriends();
                break;
            case GROUPS:
                loadGroups();
                break;
        }
    }

    /**
     * 友だちリストを読み込みます
     */
    private void loadFriends() {
        friends = cacheManager.loadAllFriends();
        System.out.println("[ChatListScreen] Loaded " + friends.size() + " friends");
    }

    /**
     * グループリストを読み込みます
     */
    private void loadGroups() {
        groups = new ArrayList<>();
        // TODO: VFSCacheManagerにloadAllGroups()を実装
        System.out.println("[ChatListScreen] Loaded " + groups.size() + " groups");
    }

    /**
     * リストアイテムのクリックを処理します
     */
    private void handleListItemClick(int index) {
        switch (activeTab) {
            case TALK:
                if (chats != null && index >= 0 && index < chats.size()) {
                    openChat(chats.get(index));
                }
                break;
            case FRIENDS:
                if (friends != null && index >= 0 && index < friends.size()) {
                    openFriendProfile(friends.get(index));
                }
                break;
            case GROUPS:
                if (groups != null && index >= 0 && index < groups.size()) {
                    openGroupChat(groups.get(index));
                }
                break;
        }
    }

    /**
     * 友だちのプロフィールを開きます
     */
    private void openFriendProfile(User friend) {
        System.out.println("[ChatListScreen] Opening friend profile: " + friend.getUserId());
        ProfileScreen profileScreen = new ProfileScreen(kernel, cacheManager, client, friend.getUserId());
        kernel.getScreenManager().pushScreen(profileScreen);
    }

    /**
     * グループチャットを開きます
     */
    private void openGroupChat(Group group) {
        System.out.println("[ChatListScreen] Opening group chat: " + group.getGroupId());
        String myUserId = client != null ? "user_id" : "default_user";
        ChatScreen chatScreen = new ChatScreen(kernel, group.getGroupId(), cacheManager, client, myUserId);
        kernel.getScreenManager().pushScreen(chatScreen);
    }

    /**
     * プロフィール画面を開く
     */
    private void openProfile() {
        System.out.println("[ChatListScreen] Opening profile");
        ProfileScreen profileScreen = new ProfileScreen(kernel, cacheManager, client,
                client != null ? "user_id" : "default_user");
        kernel.getScreenManager().pushScreen(profileScreen);
    }

    /**
     * 設定を開く
     */
    private void openSettings() {
        System.out.println("[ChatListScreen] Opening settings");
        // TODO: 設定画面の実装
    }

    /**
     * 新規トークを作成
     */
    private void createNewChat() {
        System.out.println("[ChatListScreen] Creating new chat");
        FriendSelectScreen selectScreen = new FriendSelectScreen(kernel, cacheManager, client);
        kernel.getScreenManager().pushScreen(selectScreen);
    }

    /**
     * トークを開く
     */
    private void openChat(Chat chat) {
        System.out.println("[ChatListScreen] Opening chat: " + chat.getChatId());
        String myUserId = client != null ? "user_id" : "default_user";
        ChatScreen chatScreen = new ChatScreen(kernel, chat.getChatId(), cacheManager, client, myUserId);
        kernel.getScreenManager().pushScreen(chatScreen);
    }

    @Override
    public void tick() {
        // 定期的にチャットリストを更新
    }

    @Override
    public void mouseDragged(PGraphics pg, int mouseX, int mouseY) {
        // スクロール処理（簡易版）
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

    private void goBack() {
        if (kernel != null && kernel.getScreenManager() != null) {
            kernel.getScreenManager().popScreen();
        }
    }

    @Override
    public void cleanup(PGraphics pg) {
        System.out.println("[ChatListScreen] Cleanup");
    }

    @Override
    public String getScreenTitle() {
        return "REIN - トーク";
    }
}
