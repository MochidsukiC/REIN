package jp.houlab.mochidsuki.rein.model;

/**
 * ユーザー情報を表すモデルクラス
 */
public class User {
    private String userId;       // UUIDベースのユーザーID
    private String displayName;  // 表示名
    private String statusMessage; // ひとこと
    private String iconUrl;      // アイコン画像URL（VFSパス）

    public User() {
    }

    public User(String userId, String displayName) {
        this.userId = userId;
        this.displayName = displayName;
        this.statusMessage = "";
        this.iconUrl = "";
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public String getIconUrl() {
        return iconUrl;
    }

    public void setIconUrl(String iconUrl) {
        this.iconUrl = iconUrl;
    }
}
