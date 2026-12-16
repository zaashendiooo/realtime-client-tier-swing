package model.kasir;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class PembayaranRegistry {
    private final Map<String, PembayaranStrategy> strategies = new LinkedHashMap<>();

    public PembayaranRegistry() {
    }

    public static PembayaranRegistry createDefault() {
        PembayaranRegistry registry = new PembayaranRegistry();
        registry.register(new PembayaranTunai());
        registry.register(new PembayaranQris());
        return registry;
    }

    public void register(PembayaranStrategy strategy) {
        Objects.requireNonNull(strategy, "strategy tidak boleh null");
        String nama = strategy.getNamaMetode();
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama metode pembayaran tidak boleh kosong.");
        }
        strategies.put(normalizeKey(nama), strategy);
    }

    public boolean isRegistered(String namaMetode) {
        if (namaMetode == null || namaMetode.trim().isEmpty()) {
            return false;
        }
        return strategies.containsKey(normalizeKey(namaMetode));
    }

    public List<String> getRegisteredMethodNames() {
        List<String> names = new ArrayList<>(strategies.size());
        for (PembayaranStrategy strategy : strategies.values()) {
            names.add(strategy.getNamaMetode());
        }
        return Collections.unmodifiableList(names);
    }

    public PembayaranStrategy resolve(String namaMetode) {
        if (namaMetode == null || namaMetode.trim().isEmpty()) {
            PembayaranStrategy defaultTunai = strategies.get("TUNAI");
            if (defaultTunai != null) {
                return defaultTunai;
            }
            if (!strategies.isEmpty()) {
                return strategies.values().iterator().next();
            }
            throw new IllegalStateException("Belum ada metode pembayaran yang terdaftar.");
        }
        PembayaranStrategy resolved = strategies.get(normalizeKey(namaMetode));
        if (resolved == null) {
            throw new IllegalArgumentException("Metode pembayaran tidak didukung: " + namaMetode.trim());
        }
        return resolved;
    }

    private static String normalizeKey(String namaMetode) {
        return namaMetode.trim().toUpperCase(Locale.ROOT);
    }
}
