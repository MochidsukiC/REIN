package jp.houlab.mochidsuki.rein.service;

import com.google.gson.Gson;
import jp.houlab.mochidsuki.rein.model.*;
import jp.moyashi.phoneos.core.service.network.IPvMAddress;
import jp.moyashi.phoneos.core.service.network.VirtualPacket;
import jp.moyashi.phoneos.core.service.network.VirtualRouter;

import java.util.*;
import java.util.function.Consumer;

/**
 * REINアプリのクライアント機能を提供するクラス
 * サーバーへのリクエスト送信と応答受信を管理します
 */
public class REINClient {
    private final VirtualRouter router;
    private final String userId;
    private final Gson gson;

    // レスポンスコールバックを管理
    private final Map<String, Consumer<VirtualPacket>> responseCallbacks;

    public REINClient(VirtualRouter router, String userId) {
        this.router = router;
        this.userId = userId;
        this.gson = new Gson();
        this.responseCallbacks = new HashMap<>();

        // レスポンスハンドラーを登録
        router.registerTypeHandler(VirtualPacket.PacketType.GENERIC_RESPONSE, this::handleResponse);
        router.registerTypeHandler(VirtualPacket.PacketType.MESSAGE, this::handleIncomingMessage);
    }

    /**
     * サーバーからのレスポンスを処理します
     */
    private void handleResponse(VirtualPacket packet) {
        // TODO: リクエストIDベースのコールバック呼び出し
        // 現在は簡易実装
        System.out.println("[REINClient] Received response: " + packet.getBoolean("success"));
    }

    /**
     * 受信メッセージを処理します
     */
    private void handleIncomingMessage(VirtualPacket packet) {
        String messageData = packet.getString("message_data");
        Message message = gson.fromJson(messageData, Message.class);

        System.out.println("[REINClient] Received message: " + message.getContent());

        // TODO: VFSキャッシュに保存
        // TODO: 通知を表示
    }

    /**
     * ユーザー登録リクエストを送信します
     */
    public void registerUser(String displayName) {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "register_user")
                .put("user_id", userId)
                .put("display_name", displayName)
                .build();

        router.sendPacket(request);
    }

    /**
     * プロフィール更新リクエストを送信します
     */
    public void updateProfile(String displayName, String statusMessage, String iconUrl) {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "update_profile")
                .put("user_id", userId)
                .put("display_name", displayName)
                .put("status_message", statusMessage)
                .put("icon_url", iconUrl)
                .build();

        router.sendPacket(request);
    }

    /**
     * プロフィール取得リクエストを送信します
     */
    public void getProfile(String targetUserId) {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "get_profile")
                .put("user_id", targetUserId)
                .build();

        router.sendPacket(request);
    }

    /**
     * 友だち追加リクエストを送信します
     */
    public void addFriend(String friendId) {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "add_friend")
                .put("user_id", userId)
                .put("friend_id", friendId)
                .build();

        router.sendPacket(request);
    }

    /**
     * 友だちリスト取得リクエストを送信します
     */
    public void getFriends() {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "get_friends")
                .put("user_id", userId)
                .build();

        router.sendPacket(request);
    }

    /**
     * グループ作成リクエストを送信します
     */
    public void createGroup(String groupName) {
        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.GENERIC_REQUEST)
                .put("action", "create_group")
                .put("group_name", groupName)
                .put("owner_id", userId)
                .build();

        router.sendPacket(request);
    }

    /**
     * メッセージを送信します
     */
    public void sendMessage(String chatId, String content) {
        long timestamp = System.currentTimeMillis();

        VirtualPacket request = VirtualPacket.builder()
                .source(IPvMAddress.forPlayer(userId))
                .destination(REINServer.getServerAddress())
                .type(VirtualPacket.PacketType.MESSAGE)
                .put("chat_id", chatId)
                .put("sender_id", userId)
                .put("content", content)
                .put("timestamp", timestamp)
                .build();

        router.sendPacket(request);
    }

    /**
     * メッセージをオフライン送信キューに追加します
     */
    public Message createOfflineMessage(String chatId, String content) {
        String messageId = UUID.randomUUID().toString();
        long timestamp = System.currentTimeMillis();

        Message message = new Message(messageId, chatId, userId, content, timestamp);
        message.setSent(false); // 送信未完了

        return message;
    }
}
