package common.api;

import common.config.AppConfig;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

/**
 * Kerangka klien WebSocket (Java-WebSocket) untuk sinkronisasi real-time
 * antara Kasir, Barista, dan Manager pada arsitektur 3-Tier.
 */
public class WebSocketClientHandler {

    private static final WebSocketClientHandler INSTANCE = new WebSocketClientHandler();

    private final List<Consumer<String>> messageListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Boolean>> statusListeners = new CopyOnWriteArrayList<>();
    private WebSocketClient client;
    private volatile boolean connected = false;

    private WebSocketClientHandler() {
    }

    public static WebSocketClientHandler getInstance() {
        return INSTANCE;
    }

    public boolean isConnected() {
        return connected;
    }

    public void addMessageListener(Consumer<String> listener) {
        if (listener != null) {
            messageListeners.add(listener);
        }
    }

    public void addStatusListener(Consumer<Boolean> listener) {
        if (listener != null) {
            statusListeners.add(listener);
        }
    }

    public void removeStatusListener(Consumer<Boolean> listener) {
        statusListeners.remove(listener);
    }

    /**
     * Memulai koneksi WebSocket secara non-blocking apabila mode mock dinonaktifkan.
     */
    public synchronized void connectAsync() {
        if (AppConfig.USE_MOCK_DATA) {
            updateConnectionState(false);
            return;
        }
        if (connected && client != null && client.isOpen()) {
            return;
        }
        try {
            URI serverUri = URI.create(AppConfig.WS_SERVER_URL);
            client = new WebSocketClient(serverUri) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    updateConnectionState(true);
                }

                @Override
                public void onMessage(String message) {
                    for (Consumer<String> listener : messageListeners) {
                        listener.accept(message);
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    updateConnectionState(false);
                }

                @Override
                public void onError(Exception ex) {
                    updateConnectionState(false);
                }
            };
            client.connect();
        } catch (Exception ex) {
            updateConnectionState(false);
        }
    }

    /**
     * Mengirim event JSON terstruktur ke WebSocket server bila sedang terhubung.
     */
    public void sendJsonEvent(String eventType, Object data) {
        if (!connected || client == null || !client.isOpen()) {
            return;
        }
        Map<String, Object> envelope = new HashMap<>();
        envelope.put("event", eventType);
        envelope.put("payload", data);
        client.send(ApiClient.getGson().toJson(envelope));
    }

    public synchronized void disconnect() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
            client = null;
        }
        updateConnectionState(false);
    }

    private void updateConnectionState(boolean isNowConnected) {
        this.connected = isNowConnected;
        for (Consumer<Boolean> listener : statusListeners) {
            listener.accept(isNowConnected);
        }
    }
}
