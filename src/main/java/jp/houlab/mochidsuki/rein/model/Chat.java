package jp.houlab.mochidsuki.rein.model;

import java.util.ArrayList;
import java.util.List;

/**
 * トークルーム（1対1またはグループ）を表すモデルクラス
 */
public class Chat {
    private String chatId;           // チャットID
    private ChatType type;           // チャットタイプ（1対1 or グループ）
    private List<String> memberIds;  // メンバーIDリスト
    private List<Message> messages;  // メッセージ履歴
    private String lastMessageText;  // 最後のメッセージ内容（プレビュー用）
    private long lastMessageTime;    // 最後のメッセージタイムスタンプ

    public enum ChatType {
        DIRECT,  // 1対1チャット
        GROUP    // グループチャット
    }

    public Chat() {
        this.memberIds = new ArrayList<>();
        this.messages = new ArrayList<>();
    }

    public Chat(String chatId, ChatType type) {
        this.chatId = chatId;
        this.type = type;
        this.memberIds = new ArrayList<>();
        this.messages = new ArrayList<>();
    }

    // Getters and Setters
    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public ChatType getType() {
        return type;
    }

    public void setType(ChatType type) {
        this.type = type;
    }

    public List<String> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<String> memberIds) {
        this.memberIds = memberIds;
    }

    public void addMember(String userId) {
        if (!memberIds.contains(userId)) {
            memberIds.add(userId);
        }
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void setMessages(List<Message> messages) {
        this.messages = messages;
    }

    public void addMessage(Message message) {
        messages.add(message);
        this.lastMessageText = message.getContent();
        this.lastMessageTime = message.getTimestamp();
    }

    public String getLastMessageText() {
        return lastMessageText;
    }

    public void setLastMessageText(String lastMessageText) {
        this.lastMessageText = lastMessageText;
    }

    public long getLastMessageTime() {
        return lastMessageTime;
    }

    public void setLastMessageTime(long lastMessageTime) {
        this.lastMessageTime = lastMessageTime;
    }
}
