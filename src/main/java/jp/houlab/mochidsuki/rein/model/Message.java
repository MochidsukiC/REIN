package jp.houlab.mochidsuki.rein.model;

/**
 * メッセージを表すモデルクラス
 */
public class Message {
    private String messageId;    // メッセージID（UUID）
    private String chatId;       // 所属するチャットID
    private String senderId;     // 送信者ID
    private String content;      // メッセージ内容
    private long timestamp;      // タイムスタンプ（ミリ秒）
    private boolean sent;        // 送信完了フラグ（オフライン対応用）

    public Message() {
    }

    public Message(String messageId, String chatId, String senderId, String content, long timestamp) {
        this.messageId = messageId;
        this.chatId = chatId;
        this.senderId = senderId;
        this.content = content;
        this.timestamp = timestamp;
        this.sent = false;
    }

    // Getters and Setters
    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isSent() {
        return sent;
    }

    public void setSent(boolean sent) {
        this.sent = sent;
    }
}
