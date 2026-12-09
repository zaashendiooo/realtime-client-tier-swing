package common.theme;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

/**
 * Utility cache-aware untuk memuat dan merender foto menu Kopi Kenangan dari
 * {@code assets/menus/<kodeMenu>.jpg} (atau {@code .png} / classpath fallback).
 */
public final class MenuImageLoader {

    private static final ConcurrentHashMap<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> MISSING_KEYS = ConcurrentHashMap.newKeySet();
    private static final String[] EXTENSIONS = {".jpg", ".jpeg", ".png"};
    private static final String[] RELATIVE_DIRS = {"assets/menus", "realtime-client-tier/assets/menus"};

    private MenuImageLoader() {
    }

    /**
     * Memuat {@link BufferedImage} berdasarkan kode menu dengan caching thread-safe.
     * Mengembalikan {@code null} bila aset foto tidak tersedia.
     */
    public static BufferedImage getMenuImage(String kodeMenu) {
        if (kodeMenu == null || kodeMenu.isBlank()) {
            return null;
        }
        String key = kodeMenu.trim().toUpperCase();
        BufferedImage cached = IMAGE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (MISSING_KEYS.contains(key)) {
            return null;
        }

        BufferedImage loaded = loadFromDiskOrClasspath(key);
        if (loaded != null) {
            IMAGE_CACHE.put(key, loaded);
            return loaded;
        }

        MISSING_KEYS.add(key);
        return null;
    }

    private static BufferedImage loadFromDiskOrClasspath(String key) {
        for (String dir : RELATIVE_DIRS) {
            for (String ext : EXTENSIONS) {
                File f = new File(dir, key + ext);
                if (f.isFile() && f.length() > 0) {
                    try {
                        BufferedImage img = ImageIO.read(f);
                        if (img != null) {
                            return img;
                        }
                    } catch (Exception ignored) {
                        // Lanjut ke kandidat ekstensi/classpath berikutnya
                    }
                }
            }
        }

        for (String ext : EXTENSIONS) {
            String resPath = "/assets/menus/" + key + ext;
            try (InputStream in = MenuImageLoader.class.getResourceAsStream(resPath)) {
                if (in != null) {
                    BufferedImage img = ImageIO.read(in);
                    if (img != null) {
                        return img;
                    }
                }
            } catch (Exception ignored) {
                // Lanjut ke kandidat berikutnya
            }
        }

        return null;
    }

    /**
     * Merender gambar dengan mode center-crop (cover-fit) di dalam kotak rounded radius {@code arc},
     * disertai gradient atas tipis agar badge mengambang tetap kontras terbaca dan efek redup bila habis.
     */
    public static void paintCoverImage(
            Graphics2D g2,
            BufferedImage img,
            int width,
            int height,
            int arc,
            boolean dimmed) {
        if (g2 == null || img == null || width <= 0 || height <= 0) {
            return;
        }

        Graphics2D gImg = (Graphics2D) g2.create();
        try {
            gImg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gImg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            gImg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            Shape oldClip = gImg.getClip();
            double safeArc = Math.max(0, Math.min(arc, Math.min(width, height)));
            gImg.clip(new RoundRectangle2D.Double(0, 0, width, height, safeArc, safeArc));

            int imgW = img.getWidth();
            int imgH = img.getHeight();
            double srcRatio = (double) imgW / imgH;
            double dstRatio = (double) width / height;

            int sx1;
            int sy1;
            int sx2;
            int sy2;
            if (srcRatio > dstRatio) {
                int cropW = (int) Math.round(imgH * dstRatio);
                sx1 = Math.max(0, (imgW - cropW) / 2);
                sx2 = Math.min(imgW, sx1 + cropW);
                sy1 = 0;
                sy2 = imgH;
            } else {
                int cropH = (int) Math.round(imgW / dstRatio);
                sx1 = 0;
                sx2 = imgW;
                sy1 = Math.max(0, (imgH - cropH) / 2);
                sy2 = Math.min(imgH, sy1 + cropH);
            }

            gImg.drawImage(img, 0, 0, width, height, sx1, sy1, sx2, sy2, null);

            // Gradient atas halus untuk menjaga kontras badge Tersedia/Habis & kategori
            int scrimH = Math.min(height, 44);
            GradientPaint topScrim = new GradientPaint(
                    0f, 0f, new Color(0, 0, 0, 48),
                    0f, scrimH, new Color(0, 0, 0, 0));
            gImg.setPaint(topScrim);
            gImg.fillRect(0, 0, width, scrimH);

            if (dimmed) {
                gImg.setColor(new Color(250, 248, 245, 130));
                gImg.fillRect(0, 0, width, height);
            }

            gImg.setClip(oldClip);
        } finally {
            gImg.dispose();
        }
    }
}
