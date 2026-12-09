package view.kasir;

import common.theme.MenuImageLoader;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import model.kasir.MenuItem;

/**
 * Komponen kartu menu Kopi Kenangan pada grid katalog Terminal Kasir.
 * Dibangun dengan BorderLayout murni agar seluruh elemen (area visual #F4ECE4,
 * badge stok, badge kategori NON-COFFEE, nama menu multi-baris, harga, dan tombol '+')
 * selalu berada di dalam batas kartu tanpa overflow/clipping pada skala DPI Windows.
 */
public class MenuCardPanel extends RoundedPanel {

    private static final Color AVAILABLE_BG = new Color(0xDC, 0xFC, 0xE7);

    private final MenuItem menuItem;
    private final int availableStock;
    private final Consumer<MenuItem> onSelect;

    private RoundedPanel artPanel;
    private RoundedPanel catBadge;
    private JLabel lblStock;
    private PlusButton btnAdd;

    public MenuCardPanel(MenuItem menuItem, int availableStock, Consumer<MenuItem> onSelect) {
        this(menuItem, availableStock, 196, onSelect);
    }

    public MenuCardPanel(MenuItem menuItem, int availableStock, int preferredWidth, Consumer<MenuItem> onSelect) {
        super(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        this.menuItem = menuItem;
        this.availableStock = Math.max(0, availableStock);
        this.onSelect = onSelect;

        int safeW = Math.max(170, preferredWidth);
        setPreferredSize(new Dimension(safeW, 250));
        setMinimumSize(new Dimension(170, 242));
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        initComponents();
        bindInteractions();
    }

    private void initComponents() {
        boolean inStock = menuItem.isActive() && availableStock > 0;
        BufferedImage menuPhoto = MenuImageLoader.getMenuImage(menuItem.getKodeMenu());

        // 1. Bagian Atas — Area Visual Foto Menu / Fallback Ikon (#F4ECE4, rounded 10px, tinggi 108px)
        artPanel = new RoundedPanel(10, ThemeConfig.PRIMARY_SAND_TINT, null, 0f) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (menuPhoto != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    try {
                        MenuImageLoader.paintCoverImage(g2, menuPhoto, getWidth(), getHeight(), 10, !inStock);
                    } finally {
                        g2.dispose();
                    }
                }
            }
        };
        artPanel.setLayout(new BorderLayout(0, 4));
        artPanel.setPreferredSize(new Dimension(0, 108));
        artPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel badgeBar = new JPanel(new BorderLayout(6, 0));
        badgeBar.setOpaque(false);

        Color stockBg = inStock ? AVAILABLE_BG : ThemeConfig.DANGER;
        Color stockFg = inStock ? ThemeConfig.SUCCESS : Color.WHITE;
        String stockText = inStock ? "Tersedia" : "Habis";

        RoundedPanel stockBadge = new RoundedPanel(8, stockBg, null, 0f);
        stockBadge.setLayout(new BorderLayout());
        stockBadge.setBorder(new EmptyBorder(3, 8, 3, 8));
        lblStock = new JLabel(stockText);
        lblStock.setFont(ThemeConfig.fontBold(10));
        lblStock.setForeground(stockFg);
        stockBadge.add(lblStock, BorderLayout.CENTER);

        catBadge = new RoundedPanel(8, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1f);
        catBadge.setLayout(new BorderLayout());
        catBadge.setBorder(new EmptyBorder(3, 7, 3, 7));
        JLabel lblCat = new JLabel(menuItem.getKategori().toUpperCase());
        lblCat.setFont(ThemeConfig.fontBold(10).deriveFont(Font.BOLD, 9.5f));
        lblCat.setForeground(ThemeConfig.TEXT_SECONDARY);
        catBadge.add(lblCat, BorderLayout.CENTER);

        badgeBar.add(stockBadge, BorderLayout.WEST);
        badgeBar.add(catBadge, BorderLayout.EAST);

        artPanel.add(badgeBar, BorderLayout.NORTH);
        if (menuPhoto == null) {
            JLabel iconLabel = new JLabel(ThemeConfig.createCategoryArtIcon(menuItem.getKategori(), 38));
            iconLabel.setHorizontalAlignment(JLabel.CENTER);
            artPanel.add(iconLabel, BorderLayout.CENTER);
        }
        add(artPanel, BorderLayout.NORTH);

        // 2. Bagian Tengah — Identitas Menu (Kode + Nama wrapped 2 baris DPI-safe)
        JPanel identityPanel = new JPanel(new BorderLayout(0, 3));
        identityPanel.setOpaque(false);

        JLabel lblKode = new JLabel(menuItem.getKodeMenu());
        lblKode.setFont(ThemeConfig.fontPlain(11));
        lblKode.setForeground(ThemeConfig.TEXT_SECONDARY);
        identityPanel.add(lblKode, BorderLayout.NORTH);

        WrappedTitleLabel lblNama = new WrappedTitleLabel(
                menuItem.getNamaMenu(),
                inStock ? ThemeConfig.TEXT_PRIMARY : ThemeConfig.TEXT_SECONDARY);
        identityPanel.add(lblNama, BorderLayout.CENTER);
        add(identityPanel, BorderLayout.CENTER);

        // 3. Bagian Bawah — Harga Regular/Large & Tombol '+'
        JPanel bottomRow = new JPanel(new BorderLayout(8, 0));
        bottomRow.setOpaque(false);

        JPanel pricePanel = new JPanel();
        pricePanel.setLayout(new BoxLayout(pricePanel, BoxLayout.Y_AXIS));
        pricePanel.setOpaque(false);

        JLabel lblHarga = new JLabel(ThemeConfig.formatRupiah(menuItem.getHargaRegular()));
        lblHarga.setFont(ThemeConfig.fontBold(14));
        lblHarga.setForeground(inStock ? ThemeConfig.SECONDARY_TERRA : ThemeConfig.TEXT_SECONDARY);
        pricePanel.add(lblHarga);

        if (menuItem.hasLargeOption()) {
            JLabel lblLargeHint = new JLabel("Large " + ThemeConfig.formatRupiah(menuItem.getHargaLarge()));
            lblLargeHint.setFont(ThemeConfig.fontPlain(11));
            lblLargeHint.setForeground(ThemeConfig.TEXT_SECONDARY);
            pricePanel.add(lblLargeHint);
        }

        btnAdd = new PlusButton(inStock);
        btnAdd.setToolTipText(inStock ? "Kustomisasi & tambah ke keranjang" : "Menu sedang habis");
        btnAdd.addActionListener(e -> triggerSelect());

        JPanel btnWrapper = new JPanel(new BorderLayout());
        btnWrapper.setOpaque(false);
        btnWrapper.add(btnAdd, BorderLayout.SOUTH);

        bottomRow.add(pricePanel, BorderLayout.CENTER);
        bottomRow.add(btnWrapper, BorderLayout.EAST);
        add(bottomRow, BorderLayout.SOUTH);
    }

    private void bindInteractions() {
        if (!menuItem.isActive() || availableStock <= 0) {
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                setBorderColor(ThemeConfig.SECONDARY_TERRA);
                setFillColor(ThemeConfig.PRIMARY_SAND_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setBorderColor(ThemeConfig.BORDER_SOFT);
                setFillColor(ThemeConfig.SURFACE);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                triggerSelect();
            }
        });
    }

    private void triggerSelect() {
        if (menuItem.isActive() && availableStock > 0 && onSelect != null) {
            onSelect.accept(menuItem);
        }
    }

    public RoundedPanel getArtPanel() {
        return artPanel;
    }

    public RoundedPanel getCategoryBadge() {
        return catBadge;
    }

    public JButton getAddButton() {
        return btnAdd;
    }

    public String getStockBadgeText() {
        return lblStock != null ? lblStock.getText() : "";
    }

    /**
     * Komponen judul menu 2 baris berbasis FontMetrics agar teks panjang tidak mendorong lebar kartu.
     */
    private static final class WrappedTitleLabel extends JComponent {
        private final String text;
        private final Color color;

        private WrappedTitleLabel(String text, Color color) {
            this.text = text != null ? text : "";
            this.color = color;
            setFont(ThemeConfig.fontBold(14).deriveFont(Font.BOLD, 13.5f));
            setPreferredSize(new Dimension(0, 38));
            setMinimumSize(new Dimension(0, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            int maxW = getWidth();
            if (maxW <= 4 || text.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(color);
                FontMetrics fm = g2.getFontMetrics();

                List<String> lines = wrapTwoLines(text, fm, maxW);
                int y = fm.getAscent();
                int lineHeight = fm.getHeight();
                for (int i = 0; i < lines.size(); i++) {
                    g2.drawString(lines.get(i), 0, y + i * lineHeight);
                }
            } finally {
                g2.dispose();
            }
        }

        private List<String> wrapTwoLines(String input, FontMetrics fm, int maxWidth) {
            List<String> lines = new ArrayList<>(2);
            String[] words = input.split("\\s+");
            StringBuilder current = new StringBuilder();
            int idx = 0;

            while (idx < words.length) {
                String word = words[idx];
                String candidate = current.length() == 0 ? word : current + " " + word;
                if (fm.stringWidth(candidate) <= maxWidth || current.length() == 0) {
                    current = new StringBuilder(candidate);
                    idx++;
                } else {
                    lines.add(current.toString());
                    current = new StringBuilder();
                    if (lines.size() == 1) {
                        // Sisa kata masuk ke baris kedua (dipotong elipsis bila melebihi lebar)
                        String rest = String.join(" ", java.util.Arrays.copyOfRange(words, idx, words.length));
                        lines.add(ellipsize(rest, fm, maxWidth));
                        return lines;
                    }
                }
            }
            if (current.length() > 0) {
                lines.add(ellipsize(current.toString(), fm, maxWidth));
            }
            return lines;
        }

        private String ellipsize(String s, FontMetrics fm, int maxWidth) {
            if (fm.stringWidth(s) <= maxWidth) {
                return s;
            }
            String ellipsis = "...";
            int len = s.length();
            while (len > 0 && fm.stringWidth(s.substring(0, len) + ellipsis) > maxWidth) {
                len--;
            }
            return len > 0 ? s.substring(0, len) + ellipsis : ellipsis;
        }
    }

    /**
     * Tombol '+' 34x34px rounded 8px (#7A3E26) dengan ikon '+' tepat di tengah menggunakan FontMetrics.
     */
    private static final class PlusButton extends JButton {
        private boolean hovered = false;

        private PlusButton(boolean enabled) {
            super("+");
            setEnabled(enabled);
            setFont(ThemeConfig.fontBold(16));
            setMargin(new Insets(0, 0, 0, 0));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            if (enabled) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                Color bg = !isEnabled()
                        ? ThemeConfig.DISABLED_BG
                        : (hovered || getModel().isPressed()
                                ? ThemeConfig.SECONDARY_TERRA_DARK
                                : ThemeConfig.SECONDARY_TERRA);
                Color fg = isEnabled() ? Color.WHITE : ThemeConfig.DISABLED_TEXT;

                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0f, 0f, w - 1f, h - 1f, 10f, 10f));

                g2.setFont(getFont());
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                String plus = "+";
                int x = (w - fm.stringWidth(plus)) / 2;
                int y = (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(plus, x, y);
            } finally {
                g2.dispose();
            }
        }
    }
}
