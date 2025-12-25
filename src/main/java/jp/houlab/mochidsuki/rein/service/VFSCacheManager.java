package jp.houlab.mochidsuki.rein.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jp.houlab.mochidsuki.rein.model.*;
import jp.moyashi.phoneos.core.service.VFS;

import java.util.ArrayList;
import java.util.List;

/**
 * VFS（仮想ファイルシステム）へのキャッシュ管理を行うクラス
 * DEV.mdで定義されたVFSデータ構造に従ってデータを永続化します
 */
public class VFSCacheManager {
    private static final String BASE_DIR = "appdata/rein/";
    private static final String MY_PROFILE_PATH = BASE_DIR + "my_profile.json";
    private static final String OUTBOX_PATH = BASE_DIR + "outbox.json";
    private static final String FRIENDS_DIR = BASE_DIR + "friends/";
    private static final String GROUPS_DIR = BASE_DIR + "groups/";
    private static final String CHATS_DIR = BASE_DIR + "chats/";

    private final VFS vfs;
    private final Gson gson;

    public VFSCacheManager(VFS vfs) {
        this.vfs = vfs;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    /**
     * VFSディレクトリ構造を初期化します
     */
    public void initializeDirectories() {
        vfs.createDirectory(BASE_DIR);
        vfs.createDirectory(FRIENDS_DIR);
        vfs.createDirectory(GROUPS_DIR);
        vfs.createDirectory(CHATS_DIR);
    }

    // ========== 自分のプロフィール ==========

    /**
     * 自分のプロフィールを保存します
     */
    public void saveMyProfile(User profile) {
        String json = gson.toJson(profile);
        vfs.writeFile(MY_PROFILE_PATH, json);
    }

    /**
     * 自分のプロフィールを読み込みます
     */
    public User loadMyProfile() {
        if (!vfs.fileExists(MY_PROFILE_PATH)) {
            return null;
        }
        String json = vfs.readFile(MY_PROFILE_PATH);
        return gson.fromJson(json, User.class);
    }

    // ========== 友だちのプロフィール ==========

    /**
     * 友だちのプロフィールを保存します
     */
    public void saveFriendProfile(User friend) {
        String path = FRIENDS_DIR + friend.getUserId() + ".json";
        String json = gson.toJson(friend);
        vfs.writeFile(path, json);
    }

    /**
     * 友だちのプロフィールを読み込みます
     */
    public User loadFriendProfile(String userId) {
        String path = FRIENDS_DIR + userId + ".json";
        if (!vfs.fileExists(path)) {
            return null;
        }
        String json = vfs.readFile(path);
        return gson.fromJson(json, User.class);
    }

    /**
     * 全ての友だちのプロフィールを読み込みます
     */
    public List<User> loadAllFriends() {
        List<User> friends = new ArrayList<>();
        List<String> files = vfs.listFiles(FRIENDS_DIR);

        if (files != null) {
            for (String file : files) {
                if (file.endsWith(".json")) {
                    String userId = file.replace(".json", "");
                    User friend = loadFriendProfile(userId);
                    if (friend != null) {
                        friends.add(friend);
                    }
                }
            }
        }

        return friends;
    }

    // ========== グループ情報 ==========

    /**
     * グループ情報を保存します
     */
    public void saveGroup(Group group) {
        String path = GROUPS_DIR + group.getGroupId() + ".json";
        String json = gson.toJson(group);
        vfs.writeFile(path, json);
    }

    /**
     * グループ情報を読み込みます
     */
    public Group loadGroup(String groupId) {
        String path = GROUPS_DIR + groupId + ".json";
        if (!vfs.fileExists(path)) {
            return null;
        }
        String json = vfs.readFile(path);
        return gson.fromJson(json, Group.class);
    }

    // ========== チャット履歴 ==========

    /**
     * チャット履歴を保存します
     */
    public void saveChat(Chat chat) {
        String path = CHATS_DIR + chat.getChatId() + ".json";
        String json = gson.toJson(chat);
        vfs.writeFile(path, json);
    }

    /**
     * チャット履歴を読み込みます
     */
    public Chat loadChat(String chatId) {
        String path = CHATS_DIR + chatId + ".json";
        if (!vfs.fileExists(path)) {
            return null;
        }
        String json = vfs.readFile(path);
        return gson.fromJson(json, Chat.class);
    }

    /**
     * 全てのチャットを読み込みます
     */
    public List<Chat> loadAllChats() {
        List<Chat> chats = new ArrayList<>();
        List<String> files = vfs.listFiles(CHATS_DIR);

        if (files != null) {
            for (String file : files) {
                if (file.endsWith(".json")) {
                    String chatId = file.replace(".json", "");
                    Chat chat = loadChat(chatId);
                    if (chat != null) {
                        chats.add(chat);
                    }
                }
            }
        }

        return chats;
    }

    /**
     * チャットにメッセージを追加します
     */
    public void addMessageToChat(String chatId, Message message) {
        Chat chat = loadChat(chatId);
        if (chat == null) {
            // チャットが存在しない場合は新規作成
            chat = new Chat(chatId, Chat.ChatType.DIRECT);
        }

        chat.addMessage(message);
        saveChat(chat);
    }

    // ========== 送信キュー（オフライン対応） ==========

    /**
     * 送信キューを保存します
     */
    public void saveOutbox(List<Message> messages) {
        String json = gson.toJson(messages);
        vfs.writeFile(OUTBOX_PATH, json);
    }

    /**
     * 送信キューを読み込みます
     */
    @SuppressWarnings("unchecked")
    public List<Message> loadOutbox() {
        if (!vfs.fileExists(OUTBOX_PATH)) {
            return new ArrayList<>();
        }
        String json = vfs.readFile(OUTBOX_PATH);
        Message[] messagesArray = gson.fromJson(json, Message[].class);
        List<Message> messages = new ArrayList<>();
        if (messagesArray != null) {
            for (Message msg : messagesArray) {
                messages.add(msg);
            }
        }
        return messages;
    }

    /**
     * 送信キューにメッセージを追加します
     */
    public void addToOutbox(Message message) {
        List<Message> outbox = loadOutbox();
        outbox.add(message);
        saveOutbox(outbox);
    }

    /**
     * 送信キューからメッセージを削除します
     */
    public void removeFromOutbox(String messageId) {
        List<Message> outbox = loadOutbox();
        outbox.removeIf(msg -> msg.getMessageId().equals(messageId));
        saveOutbox(outbox);
    }

    /**
     * 送信キューをクリアします
     */
    public void clearOutbox() {
        saveOutbox(new ArrayList<>());
    }
}
