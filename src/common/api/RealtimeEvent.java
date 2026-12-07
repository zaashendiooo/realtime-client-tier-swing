package common.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * DTO standar payload broadcast WebSocket 3-Tier:
 * {@code { "event": "TRANSAKSI_BARU", "timestamp": "2026-12-07T21:30:00+07:00", "data": { ... } }}.
 */
public class RealtimeEvent {

    private String event;
    private String timestamp;
    private JsonElement data;

    public RealtimeEvent() {
    }

    public RealtimeEvent(String event, String timestamp, JsonElement data) {
        this.event = event;
        this.timestamp = timestamp;
        this.data = data;
    }

    public String getEvent() {
        return event != null ? event : "";
    }

    public String getTimestamp() {
        return timestamp != null ? timestamp : "";
    }

    public JsonElement getData() {
        return data;
    }

    public JsonObject getDataObject() {
        return (data != null && data.isJsonObject()) ? data.getAsJsonObject() : null;
    }

    public <T> T getDataAs(Class<T> type) {
        if (type == null || data == null || data.isJsonNull()) {
            return null;
        }
        return ApiClient.getGson().fromJson(data, type);
    }
}
