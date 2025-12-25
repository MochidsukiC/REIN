package jp.houlab.mochidsuki.rein.service;

import com.google.gson.Gson;
import jp.houlab.mochidsuki.rein.model.*;
import jp.moyashi.phoneos.core.service.network.IPvMAddress;
import jp.moyashi.phoneos.core.service.network.VirtualPacket;
import jp.moyashi.phoneos.core.service.network.VirtualRouter;

import java.util.*;

/**
 * REINアプリのサーバー機能を提供するクラス
 * VirtualRouterを使用してパケットハンドリングを行います
 */
public class REINServer {
    private static final String SERVER_SYSTEM_ID = "0000-0000-0000-REIN";

    private final VirtualRouter router;
    private final VFSCacheManager cacheManager;
    private final Gson gson;

    // サーバーが管理するデータ（メモリ上）
    private final Map<String, User> users;          // userId -> User
    private final Map<String, List<String>> friends; // userId -> [friendIds]
    private final Map<String, Group> groups;        // groupId -> Group
    private final Map<String, Chat> chats;          // chatId -> Chat
    private final Map<String, Queue<VirtualPacket>> messageQueues; // userId -> 未配信メッセージ

    public REINServer(VirtualRouter router, VFSCacheManager cacheManager) {
        this.router = router;
        this.cacheManager = cacheManager;
        this.gson = new Gson();

        this.users = new HashMap<>();
        this.friends = new HashMap<>();
        this.groups = new HashMap<>();
        this.chats = new HashMap<>();
        this.messageQueues = new HashMap<>();

        // サーバーハンドラーを登録
        router.registerSystemHandler(SERVER_SYSTEM_ID, this::handlePacket);

        System.out.println("[REINServer] Server initialized at: " + getServerAddress());
    }

    /**
     * サーバーアドレスを取得します
     */
    public static IPvMAddress getServerAddress() {
        return IPvMAddress.forSystem(SERVER_SYSTEM_ID);
    }

    /**
     * パケットを受信したときの処理
     */
    private void handlePacket(VirtualPacket packet) {
        VirtualPacket.PacketType type = packet.getType();

        System.out.println("[REINServer] Received packet: " + type + " from " + packet.getSource());

        switch (type) {
            case GENERIC_REQUEST:
                handleGenericRequest(packet);
                break;
            case MESSAGE:
                handleMessageSend(packet);
                break;
            default:
                System.out.println("[REINServer] Unknown packet type: " + type);
                break;
        }
    }

    /**
     * 汎用リクエストを処理します
     */
    private void handleGenericRequest(VirtualPacket packet) {
        String action = packet.getString("action");

        if (action == null) {
            sendErrorResponse(packet.getSource(), "No action specified");
            return;
        }

        switch (action) {
            case "register_user":
                handleUserRegistration(packet);
                break;
            case "update_profile":
                handleProfileUpdate(packet);
                break;
            case "get_profile":
                handleProfileRequest(packet);
                break;
            case "add_friend":
                handleAddFriend(packet);
                break;
            case "get_friends":
                handleGetFriends(packet);
                break;
            case "create_group":
                handleCreateGroup(packet);
                break;
            default:
                sendErrorResponse(packet.getSource(), "Unknown action: " + action);
                break;
        }
    }

    /**
     * ユーザー登録を処理します
     */
    private void handleUserRegistration(VirtualPacket packet) {
        String userId = packet.getString("user_id");
        String displayName = packet.getString("display_name");

        User user = new User(userId, displayName);
        users.put(userId, user);
        friends.put(userId, new ArrayList<>());

        // 成功応答を送信
        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("message", "User registered successfully")
                .put("user_data", gson.toJson(user))
                .build();

        router.sendPacket(response);
    }

    /**
     * プロフィール更新を処理します
     */
    private void handleProfileUpdate(VirtualPacket packet) {
        String userId = packet.getString("user_id");
        String displayName = packet.getString("display_name");
        String statusMessage = packet.getString("status_message");
        String iconUrl = packet.getString("icon_url");

        User user = users.get(userId);
        if (user == null) {
            sendErrorResponse(packet.getSource(), "User not found");
            return;
        }

        if (displayName != null) user.setDisplayName(displayName);
        if (statusMessage != null) user.setStatusMessage(statusMessage);
        if (iconUrl != null) user.setIconUrl(iconUrl);

        // 成功応答を送信
        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("message", "Profile updated successfully")
                .put("user_data", gson.toJson(user))
                .build();

        router.sendPacket(response);
    }

    /**
     * プロフィール取得リクエストを処理します
     */
    private void handleProfileRequest(VirtualPacket packet) {
        String userId = packet.getString("user_id");

        User user = users.get(userId);
        if (user == null) {
            sendErrorResponse(packet.getSource(), "User not found");
            return;
        }

        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("user_data", gson.toJson(user))
                .build();

        router.sendPacket(response);
    }

    /**
     * 友だち追加を処理します
     */
    private void handleAddFriend(VirtualPacket packet) {
        String userId = packet.getString("user_id");
        String friendId = packet.getString("friend_id");

        List<String> userFriends = friends.get(userId);
        if (userFriends == null) {
            sendErrorResponse(packet.getSource(), "User not found");
            return;
        }

        if (!userFriends.contains(friendId)) {
            userFriends.add(friendId);
        }

        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("message", "Friend added successfully")
                .build();

        router.sendPacket(response);
    }

    /**
     * 友だちリスト取得を処理します
     */
    private void handleGetFriends(VirtualPacket packet) {
        String userId = packet.getString("user_id");

        List<String> friendIds = friends.get(userId);
        if (friendIds == null) {
            sendErrorResponse(packet.getSource(), "User not found");
            return;
        }

        List<User> friendList = new ArrayList<>();
        for (String friendId : friendIds) {
            User friend = users.get(friendId);
            if (friend != null) {
                friendList.add(friend);
            }
        }

        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("friends_data", gson.toJson(friendList))
                .build();

        router.sendPacket(response);
    }

    /**
     * グループ作成を処理します
     */
    private void handleCreateGroup(VirtualPacket packet) {
        String groupId = UUID.randomUUID().toString();
        String groupName = packet.getString("group_name");
        String ownerId = packet.getString("owner_id");

        Group group = new Group(groupId, groupName);
        group.setOwnerId(ownerId);
        group.addMember(ownerId);

        groups.put(groupId, group);

        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("message", "Group created successfully")
                .put("group_data", gson.toJson(group))
                .build();

        router.sendPacket(response);
    }

    /**
     * メッセージ送信を処理します
     */
    private void handleMessageSend(VirtualPacket packet) {
        String chatId = packet.getString("chat_id");
        String senderId = packet.getString("sender_id");
        String content = packet.getString("content");
        long timestamp = ((Number) packet.get("timestamp")).longValue();

        // メッセージを作成
        String messageId = UUID.randomUUID().toString();
        Message message = new Message(messageId, chatId, senderId, content, timestamp);
        message.setSent(true);

        // チャット履歴に追加
        Chat chat = chats.get(chatId);
        if (chat == null) {
            chat = new Chat(chatId, Chat.ChatType.DIRECT);
            chats.put(chatId, chat);
        }
        chat.addMessage(message);

        // 送信者に成功応答
        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(packet.getSource())
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", true)
                .put("message_id", messageId)
                .build();

        router.sendPacket(response);

        // 受信者にメッセージを配信
        deliverMessageToRecipients(chat, message, senderId);
    }

    /**
     * メッセージを受信者に配信します
     */
    private void deliverMessageToRecipients(Chat chat, Message message, String senderId) {
        for (String memberId : chat.getMemberIds()) {
            if (memberId.equals(senderId)) {
                continue; // 送信者自身には配信しない
            }

            IPvMAddress recipientAddress = IPvMAddress.forPlayer(memberId);

            VirtualPacket notification = VirtualPacket.builder()
                    .source(getServerAddress())
                    .destination(recipientAddress)
                    .type(VirtualPacket.PacketType.MESSAGE)
                    .put("message_data", gson.toJson(message))
                    .build();

            // TODO: オンライン/オフライン判定
            // 現在は即座に送信
            router.sendPacket(notification);
        }
    }

    /**
     * エラー応答を送信します
     */
    private void sendErrorResponse(IPvMAddress destination, String errorMessage) {
        VirtualPacket response = VirtualPacket.builder()
                .source(getServerAddress())
                .destination(destination)
                .type(VirtualPacket.PacketType.GENERIC_RESPONSE)
                .put("success", false)
                .put("error", errorMessage)
                .build();

        router.sendPacket(response);
    }
}
