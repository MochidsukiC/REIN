package jp.houlab.mochidsuki.rein.ui;

import jp.houlab.mochidsuki.rein.model.User;
import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PGraphics;

/**
 * プロフィール画面（Processing ネイティブ実装）
 * 自分のプロフィールを表示・編集します
 */
public class ProfileScreen implements Screen {
    private final Kernel kernel;
    private final VFSCacheManager cacheManager;
    private final REINClient client;
    private final String userId;

    private User profile;
    private String displayName = "";
    private String statusMessage = "";
    private boolean initialized = false;
    private int activeField = -1; // 0: displayName, 1: statusMessage

    // UI定数
    private static final int HEADER_HEIGHT = 60;
    private static final int MARGIN = 20;
    private static final int SECTION_PADDING = 20;
    private static final int FIELD_HEIGHT = 50;
    private static final int BUTTON_HEIGHT = 50;

    // 色定義
    private static final int COLOR_PRIMARY = 0xFF06C755;
    private static final int COLOR_BACKGROUND = 0xFFF5F5F5;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_PRIMARY = 0xFF333333;
    private static final int COLOR_TEXT_SECONDARY = 0xFF666666;
    private static final int COLOR_TEXT_TERTIARY = 0xFF999999;
    private static final int COLOR_BORDER = 0xFFDDDDDD;

    public ProfileScreen(Kernel kernel, VFSCacheManager cacheManager,
                        REINClient client, String userId) {
        this.kernel = kernel;
        this.cacheManager = cacheManager;
        this.client = client;
        this.userId = userId;
    }

    @Override
    public void setup(PGraphics pg) {
        System.out.println("[ProfileScreen] Setup");
        loadProfile();
        initialized = true;
    }

    /**
     * プロフィールを読み込みます
     */
    private void loadProfile() {
        profile = cacheManager.loadMyProfile();
        if (profile == null) {
            profile = new User(userId, "User");
        }

        displayName = profile.getDisplayName() != null ? profile.getDisplayName() : "";
        statusMessage = profile.getStatusMessage() != null ? profile.getStatusMessage() : "";
    }

    @Override
    public void draw(PGraphics pg) {
        if (!initialized) return;

        // 背景
        pg.background(COLOR_BACKGROUND);

        // ヘッダー
        drawHeader(pg);

        // プロフィールセクション
        int currentY = HEADER_HEIGHT + MARGIN;
        currentY = drawProfileIconSection(pg, currentY);
        currentY = drawFormSection(pg, currentY);
        currentY = drawButtonSection(pg, currentY);
        drawInfoSection(pg, currentY + MARGIN);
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
        pg.textSize(18);
        pg.text("プロフィール", MARGIN + 40, HEADER_HEIGHT / 2);
    }

    /**
     * プロフィールアイコンセクションを描画
     */
    private int drawProfileIconSection(PGraphics pg, int y) {
        int sectionHeight = 160;

        // セクション背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, sectionHeight);

        // アイコン（円）
        int iconSize = 100;
        int iconCenterX = pg.width / 2;
        int iconCenterY = y + 50 + iconSize / 2;

        pg.fill(0xFFDDDDDD);
        pg.ellipse(iconCenterX, iconCenterY, iconSize, iconSize);

        // アイコン（絵文字）
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(48);
        pg.text("👤", iconCenterX, iconCenterY);

        // 変更ボタン
        int btnY = iconCenterY + iconSize / 2 + 20;
        pg.fill(0xFFF0F0F0);
        pg.rect(pg.width / 2 - 80, btnY, 160, 30, 4);

        pg.fill(COLOR_TEXT_SECONDARY);
        pg.textSize(14);
        pg.text("プロフィール画像を変更", pg.width / 2, btnY + 15);

        return y + sectionHeight + MARGIN;
    }

    /**
     * フォームセクションを描画
     */
    private int drawFormSection(PGraphics pg, int y) {
        int sectionHeight = SECTION_PADDING * 2 + FIELD_HEIGHT * 2 + 60;

        // セクション背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, sectionHeight);

        int fieldY = y + SECTION_PADDING;

        // 表示名フィールド
        fieldY = drawInputField(pg, "表示名", displayName, 0, fieldY, 20);

        // ひとことフィールド
        fieldY = drawInputField(pg, "ひとこと", statusMessage, 1, fieldY + MARGIN, 50);

        return y + sectionHeight + MARGIN;
    }

    /**
     * 入力フィールドを描画
     */
    private int drawInputField(PGraphics pg, String label, String value, int fieldIndex, int y, int maxLength) {
        // ラベル
        pg.fill(COLOR_TEXT_SECONDARY);
        pg.textAlign(pg.LEFT, pg.TOP);
        pg.textSize(13);
        pg.text(label, MARGIN, y);

        // フィールド
        int fieldY = y + 20;
        boolean isFocused = (activeField == fieldIndex);

        pg.fill(COLOR_WHITE);
        pg.stroke(isFocused ? COLOR_PRIMARY : COLOR_BORDER);
        pg.strokeWeight(isFocused ? 2 : 1);
        pg.rect(MARGIN, fieldY, pg.width - MARGIN * 2, FIELD_HEIGHT, 8);

        // テキスト
        pg.fill(value.isEmpty() ? COLOR_TEXT_TERTIARY : COLOR_TEXT_PRIMARY);
        pg.noStroke();
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(15);
        String displayText = value.isEmpty() ? (label + "を入力") : value;
        pg.text(displayText, MARGIN + 12, fieldY + FIELD_HEIGHT / 2);

        // カーソル
        if (isFocused && System.currentTimeMillis() % 1000 < 500) {
            int cursorX = MARGIN + 12 + (int) pg.textWidth(value);
            pg.stroke(COLOR_TEXT_PRIMARY);
            pg.strokeWeight(2);
            pg.line(cursorX, fieldY + 12, cursorX, fieldY + FIELD_HEIGHT - 12);
        }

        // 文字数カウント
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.noStroke();
        pg.textAlign(pg.RIGHT, pg.TOP);
        pg.textSize(12);
        pg.text(value.length() + "/" + maxLength, pg.width - MARGIN, fieldY + FIELD_HEIGHT + 4);

        return fieldY + FIELD_HEIGHT;
    }

    /**
     * ボタンセクションを描画
     */
    private int drawButtonSection(PGraphics pg, int y) {
        int buttonWidth = (pg.width - MARGIN * 3) / 2;

        // キャンセルボタン
        pg.fill(0xFFF0F0F0);
        pg.noStroke();
        pg.rect(MARGIN, y, buttonWidth, BUTTON_HEIGHT, 8);

        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(15);
        pg.text("キャンセル", MARGIN + buttonWidth / 2, y + BUTTON_HEIGHT / 2);

        // 保存ボタン
        pg.fill(COLOR_PRIMARY);
        pg.rect(MARGIN * 2 + buttonWidth, y, buttonWidth, BUTTON_HEIGHT, 8);

        pg.fill(COLOR_WHITE);
        pg.text("保存", MARGIN * 2 + buttonWidth + buttonWidth / 2, y + BUTTON_HEIGHT / 2);

        return y + BUTTON_HEIGHT;
    }

    /**
     * 情報セクションを描画
     */
    private void drawInfoSection(PGraphics pg, int y) {
        int sectionHeight = 100;

        // セクション背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, y, pg.width, sectionHeight);

        // ユーザーID
        drawInfoItem(pg, "ユーザーID", userId, y + SECTION_PADDING);

        // バージョン
        drawInfoItem(pg, "REINバージョン", "1.0.0", y + SECTION_PADDING + 40);
    }

    /**
     * 情報アイテムを描画
     */
    private void drawInfoItem(PGraphics pg, String label, String value, int y) {
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(15);
        pg.text(label, MARGIN, y);

        pg.fill(COLOR_TEXT_SECONDARY);
        pg.textAlign(pg.RIGHT, pg.CENTER);
        pg.textSize(14);

        // 長いテキストは省略
        String displayValue = value;
        if (pg.textWidth(displayValue) > pg.width / 2) {
            while (pg.textWidth(displayValue + "...") > pg.width / 2 && displayValue.length() > 0) {
                displayValue = displayValue.substring(0, displayValue.length() - 1);
            }
            displayValue += "...";
        }
        pg.text(displayValue, pg.width - MARGIN, y);

        // ボーダー
        pg.stroke(0xFFF0F0F0);
        pg.strokeWeight(1);
        pg.line(MARGIN, y + 20, pg.width - MARGIN, y + 20);
    }

    @Override
    public void mousePressed(PGraphics pg, int mouseX, int mouseY) {
        // 戻るボタン
        if (mouseY < HEADER_HEIGHT && mouseX < MARGIN + 40) {
            goBack();
            return;
        }

        // フォームセクションのフィールド判定
        int formY = HEADER_HEIGHT + MARGIN + 160 + MARGIN + SECTION_PADDING;

        // 表示名フィールド
        int displayNameY = formY + 20;
        if (mouseX >= MARGIN && mouseX <= pg.width - MARGIN &&
            mouseY >= displayNameY && mouseY <= displayNameY + FIELD_HEIGHT) {
            activeField = 0;
            return;
        }

        // ひとことフィールド
        int statusMessageY = displayNameY + FIELD_HEIGHT + 20 + MARGIN + 20;
        if (mouseX >= MARGIN && mouseX <= pg.width - MARGIN &&
            mouseY >= statusMessageY && mouseY <= statusMessageY + FIELD_HEIGHT) {
            activeField = 1;
            return;
        }

        // ボタンセクション
        int buttonY = formY + FIELD_HEIGHT * 2 + 60 + SECTION_PADDING + MARGIN;
        int buttonWidth = (pg.width - MARGIN * 3) / 2;

        // キャンセルボタン
        if (mouseX >= MARGIN && mouseX <= MARGIN + buttonWidth &&
            mouseY >= buttonY && mouseY <= buttonY + BUTTON_HEIGHT) {
            cancel();
            return;
        }

        // 保存ボタン
        if (mouseX >= MARGIN * 2 + buttonWidth && mouseX <= pg.width - MARGIN &&
            mouseY >= buttonY && mouseY <= buttonY + BUTTON_HEIGHT) {
            saveProfile();
            return;
        }

        activeField = -1;
    }

    @Override
    public void keyPressed(PGraphics pg, char key, int keyCode) {
        if (activeField == -1) {
            if (key == 27) { // ESC
                goBack();
            }
            return;
        }

        // Backspace
        if (key == 8 || keyCode == 8) {
            if (activeField == 0 && displayName.length() > 0) {
                displayName = displayName.substring(0, displayName.length() - 1);
            } else if (activeField == 1 && statusMessage.length() > 0) {
                statusMessage = statusMessage.substring(0, statusMessage.length() - 1);
            }
            return;
        }

        // ESC: フォーカス解除
        if (key == 27) {
            activeField = -1;
            return;
        }

        // Tab: 次のフィールドへ
        if (key == '\t') {
            activeField = (activeField + 1) % 2;
            return;
        }

        // Enter: 保存
        if (key == '\n' || key == '\r') {
            saveProfile();
            return;
        }

        // 通常文字入力
        if (key >= 32 && key < 127) {
            if (activeField == 0 && displayName.length() < 20) {
                displayName += key;
            } else if (activeField == 1 && statusMessage.length() < 50) {
                statusMessage += key;
            }
        }
    }

    /**
     * プロフィールを保存
     */
    private void saveProfile() {
        if (displayName.trim().isEmpty()) {
            // 表示名が空の場合は警告（簡易版：コンソール出力）
            System.out.println("[ProfileScreen] Display name is required");
            return;
        }

        // プロフィールを更新
        profile.setDisplayName(displayName);
        profile.setStatusMessage(statusMessage);

        // VFSに保存
        cacheManager.saveMyProfile(profile);

        // サーバーに送信
        if (client != null) {
            client.updateProfile(displayName, statusMessage, null);
        }

        System.out.println("[ProfileScreen] Profile saved");

        // 画面を閉じる
        goBack();
    }

    /**
     * キャンセル
     */
    private void cancel() {
        goBack();
    }

    private void goBack() {
        if (kernel != null && kernel.getScreenManager() != null) {
            kernel.getScreenManager().popScreen();
        }
    }

    @Override
    public void tick() {
        // 定期処理なし
    }

    @Override
    public void mouseDragged(PGraphics pg, int mouseX, int mouseY) {
    }

    @Override
    public void mouseReleased(PGraphics pg, int mouseX, int mouseY) {
    }

    @Override
    public void cleanup(PGraphics pg) {
        System.out.println("[ProfileScreen] Cleanup");
    }

    @Override
    public String getScreenTitle() {
        return "REIN - プロフィール";
    }
}
