package common.api;

import common.config.AppConfig;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

/**
 * Klien WebSocket (Java-WebSocket) untuk sinkronisasi real-time
 * antara Kasir, Barista, dan Manager pada arsitektur 3-Tier.
 * Mendukung auto-reconnect di latar belakang dan fallback loopback localhost/IPv4/IPv6 di Windows.
 */
public class WebSocketClientHandler {

    private static final WebSocketClientHandler INSTANCE = new WebSocketClientHandler();
    private static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");

    private final List<Consumer<String>> messageListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<RealtimeEvent>> eventListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Boolean>> statusListeners = new CopyOnWriteArrayList<>();

    private ScheduledExecutorService reconnectExecutor;
    private WebSocketClient client;
    private volatile boolean connected = false;
    private volatile boolean connecting = false;
    private volatile boolean autoReconnectEnabled = false;
    private volatile URI preferredUri = null;
    private int candidateIndex = 0;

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

    public void removeMessageListener(Consumer<String> listener) {
        messageListeners.remove(listener);
    }

    public void addEventListener(Consumer<RealtimeEvent> listener) {
        if (listener != null) {
            eventListeners.add(listener);
        }
    }

    public void removeEventListener(Consumer<RealtimeEvent> listener) {
        eventListeners.remove(listener);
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
     * Memulai koneksi WebSocket secara non-blocking dengan auto-reconnect bila mode mock nonaktif.
     */
    public synchronized void connectAsync() {
        if (AppConfig.USE_MOCK_DATA) {
            autoReconnectEnabled = false;
            updateConnectionState(false);
            return;
        }
        autoReconnectEnabled = true;
        ensureReconnectScheduler();
        if ((connected && client != null && client.isOpen()) || connecting) {
            return;
        }
        startSingleConnectAttempt();
    }

    /**
     * Memicu percobaan koneksi ulang secepatnya bila sedang terputus.
     */
    public synchronized void reconnectNow() {
        if (AppConfig.USE_MOCK_DATA) {
            return;
        }
        autoReconnectEnabled = true;
        ensureReconnectScheduler();
        if (!connected && !connecting) {
            startSingleConnectAttempt();
        }
    }

    private synchronized void ensureReconnectScheduler() {
        if (reconnectExecutor == null || reconnectExecutor.isShutdown()) {
            reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "ComPOS-WS-Reconnect");
                t.setDaemon(true);
                return t;
            });
            reconnectExecutor.scheduleWithFixedDelay(this::reconnectTick, 4, 4, TimeUnit.SECONDS);
        }
    }

    private void reconnectTick() {
        synchronized (this) {
            if (!autoReconnectEnabled || AppConfig.USE_MOCK_DATA || connected || connecting) {
                return;
            }
            startSingleConnectAttempt();
        }
    }

    private void startSingleConnectAttempt() {
        if (client != null) {
            try {
                if (!client.isClosed()) {
                    client.close();
                }
            } catch (Exception ignored) {
            }
            client = null;
        }

        URI targetUri = nextCandidateUri();
        connecting = true;

        try {
            final WebSocketClient attemptClient = new WebSocketClient(targetUri) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    if (client != this) {
                        return;
                    }
                    preferredUri = targetUri;
                    connecting = false;
                    updateConnectionState(true);
                }

                @Override
                public void onMessage(String message) {
                    dispatchIncomingMessage(message);
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    if (client != this) {
                        return;
                    }
                    connecting = false;
                    if (!connected) {
                        preferredUri = null;
                    }
                    updateConnectionState(false);
                }

                @Override
                public void onError(Exception ex) {
                    if (client != this) {
                        return;
                    }
                    connecting = false;
                    if (!connected) {
                        preferredUri = null;
                    }
                    updateConnectionState(false);
                }
            };
            attemptClient.setConnectionLostTimeout(30);
            this.client = attemptClient;
            attemptClient.connect();
        } catch (Exception ex) {
            connecting = false;
            preferredUri = null;
            updateConnectionState(false);
        }
    }

    private void dispatchIncomingMessage(String message) {
        for (Consumer<String> listener : messageListeners) {
            try {
                listener.accept(message);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        if (message == null || message.isBlank()) {
            return;
        }
        try {
            RealtimeEvent parsed = ApiClient.getGson().fromJson(message, RealtimeEvent.class);
            if (parsed != null && !parsed.getEvent().isBlank()) {
                for (Consumer<RealtimeEvent> listener : eventListeners) {
                    try {
                        listener.accept(parsed);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("Gagal mem-parsing pesan WebSocket: " + ex.getMessage());
        }
    }

    private URI nextCandidateUri() {
        URI cached = preferredUri;
        if (cached != null) {
            return cached;
        }
        URI base = URI.create(AppConfig.WS_SERVER_URL);
        if (!"localhost".equalsIgnoreCase(base.getHost())) {
            return base;
        }
        List<URI> candidates = buildLocalhostCandidates(base);
        URI chosen = candidates.get(candidateIndex % candidates.size());
        candidateIndex = (candidateIndex + 1) % candidates.size();
        return chosen;
    }

    private static List<URI> buildLocalhostCandidates(URI base) {
        List<URI> uris = new ArrayList<>(3);
        uris.add(base);
        uris.add(replaceHost(base, "127.0.0.1"));
        uris.add(replaceHost(base, "[::1]"));
        return uris;
    }

    private static URI replaceHost(URI uri, String host) {
        String authority = uri.getPort() > 0 ? host + ":" + uri.getPort() : host;
        String path = (uri.getRawPath() == null || uri.getRawPath().isEmpty()) ? "/" : uri.getRawPath();
        String query = uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "";
        return URI.create(uri.getScheme() + "://" + authority + path + query);
    }

    /**
     * Mengirim event JSON terstruktur sesuai kontrak 3-Tier ke WebSocket server bila sedang terhubung.
     */
    public void sendJsonEvent(String eventType, Object data) {
        if (!connected || client == null || !client.isOpen()) {
            return;
        }
        Map<String, Object> envelope = new HashMap<>();
        envelope.put("event", eventType);
        envelope.put("timestamp", OffsetDateTime.now(JAKARTA_ZONE)
                .truncatedTo(ChronoUnit.SECONDS)
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        envelope.put("data", data);
        client.send(ApiClient.getGson().toJson(envelope));
    }

    public synchronized void disconnect() {
        autoReconnectEnabled = false;
        connecting = false;
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
            client = null;
        }
        updateConnectionState(false);
    }

    /**
     * Menutup koneksi WebSocket beserta scheduler reconnect secara bersih saat aplikasi / tes berakhir.
     */
    public synchronized void shutdown() {
        autoReconnectEnabled = false;
        connecting = false;
        if (reconnectExecutor != null) {
            reconnectExecutor.shutdownNow();
            reconnectExecutor = null;
        }
        if (client != null) {
            try {
                client.closeBlocking();
            } catch (Exception ignored) {
                try {
                    client.close();
                } catch (Exception ignored2) {
                }
            }
            client = null;
        }
        updateConnectionState(false);
    }

    private void updateConnectionState(boolean isNowConnected) {
        boolean changed = this.connected != isNowConnected;
        this.connected = isNowConnected;
        if (changed) {
            for (Consumer<Boolean> listener : statusListeners) {
                try {
                    listener.accept(isNowConnected);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }
}
