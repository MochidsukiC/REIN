package jp.houlab.mochidsuki.rein.ui;

import jp.houlab.mochidsuki.rein.model.Chat;
import jp.houlab.mochidsuki.rein.model.Message;
import jp.houlab.mochidsuki.rein.service.REINClient;
import jp.houlab.mochidsuki.rein.service.VFSCacheManager;
import jp.moyashi.phoneos.core.Kernel;
import jp.moyashi.phoneos.core.ui.Screen;
import processing.core.PGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * トーク画面（Processing ネイティブ実装）
 * LINE風の吹き出し型UIでチャットを表示
 */
public class ChatScreen implements Screen {
    private final Kernel kernel;
    private final String chatId;
    private final VFSCacheManager cacheManager;
    private final REINClient client;
    private final String myUserId;

    private Chat chat;
    private List<Message> messages;
    private String inputText = "";
    private int scrollOffset = 0;
    private boolean initialized = false;
    private boolean inputFocused = false;

    // UI定数
    private static final int HEADER_HEIGHT = 60;
    private static final int INPUT_HEIGHT = 70;
    private static final int MARGIN = 15;
    private static final int MESSAGE_MAX_WIDTH_PERCENT = 70;
    private static final int MESSAGE_PADDING = 12;
    private static final int MESSAGE_MARGIN = 8;

    // 色定義
    private static final int COLOR_PRIMARY = 0xFF06C755;
    private static final int COLOR_BACKGROUND = 0xFFE8F0F2;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_PRIMARY = 0xFF333333;
    private static final int COLOR_TEXT_SECONDARY = 0xFF666666;
    private static final int COLOR_TEXT_TERTIARY = 0xFF999999;
    private static final int COLOR_BORDER = 0xFFE0E0E0;
    private static final int COLOR_MY_MESSAGE = 0xFF06C755;
    private static final int COLOR_OTHER_MESSAGE = 0xFFFFFFFF;

    public ChatScreen(Kernel kernel, String chatId, VFSCacheManager cacheManager,
                      REINClient client, String myUserId) {
        this.kernel = kernel;
        this.chatId = chatId;
        this.cacheManager = cacheManager;
        this.client = client;
        this.myUserId = myUserId;
    }

    @Override
    public void setup(PGraphics pg) {
        System.out.println("[ChatScreen] Setup: " + chatId);
        loadChat();
        initialized = true;
    }

    /**
     * チャットを読み込みます
     */
    private void loadChat() {
        chat = cacheManager.loadChat(chatId);
        if (chat == null) {
            chat = new Chat(chatId, Chat.ChatType.DIRECT);
            chat.setMessages(new ArrayList<>());
        }
        messages = chat.getMessages();
    }

    @Override
    public void draw(PGraphics pg) {
        if (!initialized) return;

        // 背景
        pg.background(COLOR_BACKGROUND);

        // ヘッダー
        drawHeader(pg);

        // メッセージリスト
        drawMessages(pg);

        // 入力エリア
        drawInputArea(pg);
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

        // チャット名
        pg.textSize(18);
        String chatName = getChatName();
        pg.text(chatName, MARGIN + 40, HEADER_HEIGHT / 2);
    }

    /**
     * チャット名を取得
     */
    private String getChatName() {
        // TODO: 実際の友だち名を取得
        if (chat.getType() == Chat.ChatType.GROUP) {
            return "グループチャット";
        }
        return "Friend";
    }

    /**
     * メッセージリストを描画
     */
    private void drawMessages(PGraphics pg) {
        int messagesY = HEADER_HEIGHT;
        int messagesHeight = pg.height - HEADER_HEIGHT - INPUT_HEIGHT;

        if (messages.isEmpty()) {
            drawEmptyState(pg, messagesY, messagesHeight);
            return;
        }

        // クリッピング領域を設定
        pg.pushMatrix();
        pg.translate(0, messagesY - scrollOffset);

        int currentY = MARGIN;
        for (Message message : messages) {
            currentY += drawMessage(pg, message, currentY);
        }

        pg.popMatrix();
    }

    /**
     * 空の状態を描画
     */
    private void drawEmptyState(PGraphics pg, int y, int height) {
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(16);
        pg.text("メッセージがありません", pg.width / 2, y + height / 2 - 10);
        pg.textSize(12);
        pg.text("最初のメッセージを送信してみましょう", pg.width / 2, y + height / 2 + 20);
    }

    /**
     * 単一のメッセージを描画
     * @return メッセージの高さ
     */
    private int drawMessage(PGraphics pg, Message message, int y) {
        boolean isMine = message.getSenderId().equals(myUserId);
        int maxWidth = (pg.width * MESSAGE_MAX_WIDTH_PERCENT) / 100;

        // メッセージテキストを整形して高さを計算
        String content = message.getContent();
        pg.textSize(15);

        // 簡易的な行数計算（実際はもっと正確に計算すべき）
        int estimatedLines = (int) Math.ceil(pg.textWidth(content) / (maxWidth - MESSAGE_PADDING * 2));
        if (estimatedLines == 0) estimatedLines = 1;
        int messageHeight = estimatedLines * 20 + MESSAGE_PADDING * 2;

        // 送信者名（自分以外の場合）
        int nameHeight = 0;
        if (!isMine) {
            nameHeight = 18;
            pg.fill(COLOR_TEXT_SECONDARY);
            pg.textAlign(pg.LEFT, pg.TOP);
            pg.textSize(12);
            pg.text(getSenderName(message), MARGIN, y);
        }

        // 吹き出しの位置計算
        int bubbleY = y + nameHeight;
        int bubbleX;
        int bubbleWidth = Math.min(maxWidth, (int) pg.textWidth(content) + MESSAGE_PADDING * 2 + 20);

        if (isMine) {
            // 右寄せ
            bubbleX = pg.width - MARGIN - bubbleWidth;
        } else {
            // 左寄せ
            bubbleX = MARGIN;
        }

        // 吹き出しの背景
        pg.fill(isMine ? COLOR_MY_MESSAGE : COLOR_OTHER_MESSAGE);
        pg.noStroke();
        if (!isMine) {
            // 他人のメッセージには影をつける
            pg.fill(0, 0, 0, 20);
            pg.rect(bubbleX + 2, bubbleY + 2, bubbleWidth, messageHeight, 18);
            pg.fill(COLOR_OTHER_MESSAGE);
        }

        // 角丸の吹き出し
        pg.rect(bubbleX, bubbleY, bubbleWidth, messageHeight, 18);

        // メッセージテキスト
        pg.fill(isMine ? COLOR_WHITE : COLOR_TEXT_PRIMARY);
        pg.textAlign(pg.LEFT, pg.TOP);
        pg.textSize(15);

        // テキストを描画（簡易版、折り返しなし）
        drawWrappedText(pg, content, bubbleX + MESSAGE_PADDING, bubbleY + MESSAGE_PADDING,
                       bubbleWidth - MESSAGE_PADDING * 2);

        // 時刻表示
        int timeY = bubbleY + messageHeight + 4;
        pg.fill(COLOR_TEXT_TERTIARY);
        pg.textSize(11);
        String timeStr = formatTime(message.getTimestamp());
        if (isMine) {
            pg.textAlign(pg.RIGHT, pg.TOP);
            pg.text(timeStr, bubbleX + bubbleWidth - 5, timeY);
        } else {
            pg.textAlign(pg.LEFT, pg.TOP);
            pg.text(timeStr, bubbleX + 5, timeY);
        }

        return nameHeight + messageHeight + 20 + MESSAGE_MARGIN;
    }

    /**
     * 折り返しテキストを描画（簡易版）
     */
    private void drawWrappedText(PGraphics pg, String text, int x, int y, int maxWidth) {
        // 簡易実装：長すぎる場合は省略
        if (pg.textWidth(text) > maxWidth) {
            while (pg.textWidth(text + "...") > maxWidth && text.length() > 0) {
                text = text.substring(0, text.length() - 1);
            }
            text += "...";
        }
        pg.text(text, x, y);
    }

    /**
     * 送信者名を取得
     */
    private String getSenderName(Message message) {
        // TODO: 実際の送信者名を取得
        return "Friend";
    }

    /**
     * 時刻をフォーマット
     */
    private String formatTime(long timestamp) {
        if (timestamp == 0) return "";
        java.util.Date date = new java.util.Date(timestamp);
        return String.format("%02d:%02d", date.getHours(), date.getMinutes());
    }

    /**
     * 入力エリアを描画
     */
    private void drawInputArea(PGraphics pg) {
        int inputY = pg.height - INPUT_HEIGHT;

        // 背景
        pg.fill(COLOR_WHITE);
        pg.noStroke();
        pg.rect(0, inputY, pg.width, INPUT_HEIGHT);

        // ボーダー
        pg.stroke(COLOR_BORDER);
        pg.strokeWeight(1);
        pg.line(0, inputY, pg.width, inputY);

        // 入力フィールド
        int fieldX = MARGIN;
        int fieldY = inputY + MARGIN;
        int fieldWidth = pg.width - MARGIN * 2 - 50;
        int fieldHeight = 40;

        pg.fill(inputFocused ? COLOR_WHITE : 0xFFF5F5F5);
        pg.stroke(inputFocused ? COLOR_PRIMARY : COLOR_BORDER);
        pg.strokeWeight(inputFocused ? 2 : 1);
        pg.rect(fieldX, fieldY, fieldWidth, fieldHeight, 20);

        // 入力テキスト
        pg.fill(COLOR_TEXT_PRIMARY);
        pg.noStroke();
        pg.textAlign(pg.LEFT, pg.CENTER);
        pg.textSize(15);
        String displayText = inputText.isEmpty() ? "メッセージを入力" : inputText;
        pg.fill(inputText.isEmpty() ? COLOR_TEXT_TERTIARY : COLOR_TEXT_PRIMARY);
        pg.text(displayText, fieldX + 14, fieldY + fieldHeight / 2);

        // カーソル（入力中の場合）
        if (inputFocused && System.currentTimeMillis() % 1000 < 500) {
            int cursorX = fieldX + 14 + (int) pg.textWidth(inputText);
            pg.stroke(COLOR_TEXT_PRIMARY);
            pg.strokeWeight(2);
            pg.line(cursorX, fieldY + 10, cursorX, fieldY + fieldHeight - 10);
        }

        // 送信ボタン
        int btnSize = 40;
        int btnX = pg.width - MARGIN - btnSize / 2;
        int btnY = fieldY + fieldHeight / 2;

        pg.fill(inputText.isEmpty() ? 0xFFCCCCCC : COLOR_PRIMARY);
        pg.noStroke();
        pg.ellipse(btnX, btnY, btnSize, btnSize);

        pg.fill(COLOR_WHITE);
        pg.textAlign(pg.CENTER, pg.CENTER);
        pg.textSize(18);
        pg.text("📤", btnX, btnY);
    }

    @Override
    public void mousePressed(PGraphics pg, int mouseX, int mouseY) {
        // 戻るボタン
        if (mouseY < HEADER_HEIGHT && mouseX < MARGIN + 40) {
            goBack();
            return;
        }

        // 入力フィールド
        int inputY = pg.height - INPUT_HEIGHT;
        int fieldX = MARGIN;
        int fieldY = inputY + MARGIN;
        int fieldWidth = pg.width - MARGIN * 2 - 50;
        int fieldHeight = 40;

        if (mouseX >= fieldX && mouseX <= fieldX + fieldWidth &&
            mouseY >= fieldY && mouseY <= fieldY + fieldHeight) {
            inputFocused = true;
            return;
        }

        // 送信ボタン
        int btnSize = 40;
        int btnX = pg.width - MARGIN - btnSize / 2;
        int btnY = fieldY + fieldHeight / 2;
        float dist = (float) Math.sqrt(Math.pow(mouseX - btnX, 2) + Math.pow(mouseY - btnY, 2));

        if (dist < btnSize / 2 && !inputText.isEmpty()) {
            sendMessage();
            return;
        }

        // メッセージ長押しでコピー（TODO）
        inputFocused = false;
    }

    /**
     * メッセージを送信
     */
    private void sendMessage() {
        if (inputText.trim().isEmpty()) return;

        String messageId = UUID.randomUUID().toString();
        long timestamp = System.currentTimeMillis();

        Message message = new Message(messageId, chatId, myUserId, inputText, timestamp);
        message.setSent(true);

        // ローカルに追加
        messages.add(message);
        cacheManager.addMessageToChat(chatId, message);

        // サーバーに送信
        if (client != null) {
            try {
                client.sendMessage(chatId, inputText);
            } catch (Exception e) {
                // オフラインの場合は送信キューに追加
                message.setSent(false);
                cacheManager.addToOutbox(message);
                System.out.println("[ChatScreen] Message added to outbox");
            }
        }

        // 入力をクリア
        inputText = "";
        inputFocused = false;

        // スクロールを最下部へ
        scrollOffset = Math.max(0, messages.size() * 100 - (kernel.getScreenManager().getCurrentScreen() != null ? 400 : 0));
    }

    @Override
    public void keyPressed(PGraphics pg, char key, int keyCode) {
        if (!inputFocused) {
            if (key == 27) { // ESC
                goBack();
            }
            return;
        }

        // 入力処理
        if (key == '\n' || key == '\r') {
            // Enter: 送信
            sendMessage();
        } else if (key == 8 || keyCode == 8) {
            // Backspace
            if (inputText.length() > 0) {
                inputText = inputText.substring(0, inputText.length() - 1);
            }
        } else if (key == 27) {
            // ESC: フォーカス解除
            inputFocused = false;
        } else if (key >= 32 && key < 127) {
            // 通常文字
            if (inputText.length() < 200) {
                inputText += key;
            }
        }
    }

    private void goBack() {
        if (kernel != null && kernel.getScreenManager() != null) {
            kernel.getScreenManager().popScreen();
        }
    }

    @Override
    public void tick() {
        // 定期的にメッセージを更新
    }

    @Override
    public void mouseDragged(PGraphics pg, int mouseX, int mouseY) {
        // スクロール処理（簡易版）
    }

    @Override
    public void mouseReleased(PGraphics pg, int mouseX, int mouseY) {
    }

    @Override
    public void cleanup(PGraphics pg) {
        System.out.println("[ChatScreen] Cleanup");
    }

    @Override
    public String getScreenTitle() {
        return "REIN - " + getChatName();
    }
}
