package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.kasir.KasirController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.kasir.CartItem;
import model.kasir.PembayaranStrategy;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

public class KeranjangPanel extends RoundedPanel implements RefreshableKasirView {
    private static final String CARD_EMPTY = "EMPTY";
    private static final String CARD_ITEMS = "ITEMS";

    private final KasirController controller;
    private final Runnable onCartChanged;
    private final Consumer<Transaksi> onCheckoutSuccess;

    private JPanel headerSection;
    private JLabel lblCountBadge;
    private JButton btnKosongkan;
    private JLabel lblInvoiceNo;
    private JTextField txtNamaPelanggan;

    private CardLayout centerCards;
    private JPanel centerContainer;
    private JPanel itemsListPanel;

    private JPanel bottomSection;
    private JLabel lblItemCountVal;
    private JLabel lblTotalVal;

    private ThemeConfig.RoundedButton btnTunai;
    private ThemeConfig.RoundedButton btnQris;
    private String selectedMethod = "Tunai";

    private CardLayout paymentDetailCards;
    private JPanel paymentDetailContainer;
    private JTextField txtUangDiterima;
    private JLabel lblKembalianVal;

    private ThemeConfig.RoundedButton btnBayar;
    private boolean processingCheckout = false;

    public KeranjangPanel(
            KasirController controller,
            Runnable onCartChanged,
            Consumer<Transaksi> onCheckoutSuccess) {
        super(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        this.controller = controller;
        this.onCartChanged = onCartChanged;
        this.onCheckoutSuccess = onCheckoutSuccess;

        setLayout(new MigLayout(
                "wrap 1, insets 16, gapy 10, fill",
                "[0:0, grow, fill]",
                "[][85:140:, grow, fill][]"));

        initHeader();
        initCenter();
        initBottomSummary();
        refreshCart();
    }

    private void initHeader() {
        headerSection = new JPanel(new MigLayout("wrap 1, insets 0, gapy 4, fillx", "[0:0, grow, fill]"));
        headerSection.setOpaque(false);

        JPanel topRow = new JPanel(new BorderLayout(6, 0));
        topRow.setOpaque(false);

        JPanel titleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleGroup.setOpaque(false);

        JLabel lblIcon = new JLabel(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.CART, 18, ThemeConfig.SECONDARY_TERRA));
        JLabel lblTitle = new JLabel("Keranjang");
        lblTitle.setFont(ThemeConfig.FONT_SECTION);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        RoundedPanel badgeWrap = new RoundedPanel(999, ThemeConfig.PRIMARY_SAND, null, 0f);
        badgeWrap.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 2));
        lblCountBadge = new JLabel("0");
        lblCountBadge.setFont(ThemeConfig.FONT_META_BOLD);
        lblCountBadge.setForeground(ThemeConfig.TEXT_PRIMARY);
        badgeWrap.add(lblCountBadge);

        titleGroup.add(lblIcon);
        titleGroup.add(lblTitle);
        titleGroup.add(badgeWrap);

        btnKosongkan = new JButton("Kosongkan");
        btnKosongkan.setFont(ThemeConfig.FONT_META_BOLD);
        btnKosongkan.setForeground(ThemeConfig.DANGER);
        btnKosongkan.setContentAreaFilled(false);
        btnKosongkan.setBorderPainted(false);
        btnKosongkan.setFocusPainted(false);
        btnKosongkan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnKosongkan.addActionListener(e -> {
            controller.clearCart();
            txtNamaPelanggan.setText("");
            txtUangDiterima.setText("");
            refreshCart();
            if (onCartChanged != null) {
                onCartChanged.run();
            }
        });

        topRow.add(titleGroup, BorderLayout.WEST);
        topRow.add(btnKosongkan, BorderLayout.EAST);

        lblInvoiceNo = new JLabel("#" + controller.getNextPreviewInvoiceNumber());
        lblInvoiceNo.setFont(ThemeConfig.FONT_META);
        lblInvoiceNo.setForeground(ThemeConfig.TEXT_SECONDARY);

        JLabel lblCustomer = new JLabel("Nama Customer");
        lblCustomer.setFont(ThemeConfig.FONT_META_BOLD);
        lblCustomer.setForeground(ThemeConfig.TEXT_SECONDARY);

        txtNamaPelanggan = new JTextField();
        txtNamaPelanggan.setFont(ThemeConfig.FONT_BODY);
        txtNamaPelanggan.setPreferredSize(new Dimension(0, 36));
        txtNamaPelanggan.setMinimumSize(new Dimension(0, 36));
        txtNamaPelanggan.setBorder(new FlatLineBorder(new Insets(6, 10, 6, 10), ThemeConfig.BORDER_SOFT, 1.0f, 8));
        txtNamaPelanggan.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Pelanggan Umum (opsional)...");
        txtNamaPelanggan.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                txtNamaPelanggan.setBorder(new FlatLineBorder(new Insets(6, 10, 6, 10), ThemeConfig.ACCENT_COBALT, 1.4f, 8));
            }

            @Override
            public void focusLost(FocusEvent e) {
                txtNamaPelanggan.setBorder(new FlatLineBorder(new Insets(6, 10, 6, 10), ThemeConfig.BORDER_SOFT, 1.0f, 8));
            }
        });

        headerSection.add(topRow, "growx");
        headerSection.add(lblInvoiceNo, "growx");
        headerSection.add(lblCustomer, "gapy 4, growx");
        headerSection.add(txtNamaPelanggan, "height 36!, growx");
        add(headerSection, "growx");
    }

    private void initCenter() {
        centerCards = new CardLayout();
        centerContainer = new JPanel(centerCards);
        centerContainer.setOpaque(false);

        JPanel emptyState = new JPanel(new MigLayout("wrap 1, insets 8, align center center", "[center]"));
        emptyState.setOpaque(false);
        JLabel emptyIcon = new JLabel(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.CART, 32, ThemeConfig.PRIMARY_SAND));
        JLabel emptyTitle = new JLabel("Keranjang masih kosong");
        emptyTitle.setFont(ThemeConfig.FONT_MENU_NAME);
        emptyTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        JLabel emptySub = new JLabel("<html><center>Pilih menu dari katalog untuk memulai.</center></html>");
        emptySub.setFont(ThemeConfig.FONT_META);
        emptySub.setForeground(ThemeConfig.TEXT_SECONDARY);
        emptyState.add(emptyIcon);
        emptyState.add(emptyTitle, "gapy 4");
        emptyState.add(emptySub, "gapy 2");

        itemsListPanel = new JPanel();
        itemsListPanel.setLayout(new BoxLayout(itemsListPanel, BoxLayout.Y_AXIS));
        itemsListPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(itemsListPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        centerContainer.add(emptyState, CARD_EMPTY);
        centerContainer.add(scroll, CARD_ITEMS);
        add(centerContainer, "grow");
    }

    private void initBottomSummary() {
        bottomSection = new JPanel(new MigLayout("wrap 1, insets 0, gapy 7, fillx", "[0:0, grow, fill]"));
        bottomSection.setOpaque(false);

        JPanel divider = new JPanel();
        divider.setPreferredSize(new Dimension(10, 1));
        divider.setBackground(ThemeConfig.BORDER_SOFT);
        bottomSection.add(divider, "growx, height 1!");

        lblItemCountVal = new JLabel("0 item");
        lblTotalVal = new JLabel("Rp 0");

        bottomSection.add(createSummaryRow("Total Item", lblItemCountVal, false), "growx");
        bottomSection.add(createSummaryRow("Total Bayar", lblTotalVal, true), "growx");

        JPanel methodRow = new JPanel(new MigLayout("insets 4 0 0 0, gap 8, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
        methodRow.setOpaque(false);

        btnTunai = new ThemeConfig.RoundedButton("Tunai", ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null, 10);
        btnQris = new ThemeConfig.RoundedButton("QRIS", ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT, 10);
        btnTunai.setMinimumSize(new Dimension(0, 34));
        btnQris.setMinimumSize(new Dimension(0, 34));
        btnTunai.setPreferredSize(new Dimension(80, 34));
        btnQris.setPreferredSize(new Dimension(80, 34));

        btnTunai.addActionListener(e -> setPaymentMethod("Tunai"));
        btnQris.addActionListener(e -> setPaymentMethod("QRIS"));

        methodRow.add(btnTunai, "growx, height 34!");
        methodRow.add(btnQris, "growx, height 34!");
        bottomSection.add(methodRow, "growx");

        paymentDetailCards = new CardLayout();
        paymentDetailContainer = new JPanel(paymentDetailCards);
        paymentDetailContainer.setOpaque(false);

        JPanel tunaiBox = new JPanel(new MigLayout("wrap 1, insets 4 0 2 0, gapy 6, fillx", "[0:0, grow, fill]"));
        tunaiBox.setOpaque(false);

        JPanel cashInputRow = new JPanel(new BorderLayout(8, 0));
        cashInputRow.setOpaque(false);
        JLabel lblCash = new JLabel("Uang Bayar (Rp)");
        lblCash.setFont(ThemeConfig.FONT_META_BOLD);
        lblCash.setForeground(ThemeConfig.TEXT_SECONDARY);

        txtUangDiterima = new JTextField();
        txtUangDiterima.setFont(ThemeConfig.FONT_BODY_BOLD);
        txtUangDiterima.setHorizontalAlignment(JTextField.RIGHT);
        txtUangDiterima.setPreferredSize(new Dimension(110, 34));
        txtUangDiterima.setMinimumSize(new Dimension(60, 34));
        txtUangDiterima.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nominal tunai");
        txtUangDiterima.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePaymentState();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePaymentState();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePaymentState();
            }
        });
        cashInputRow.add(lblCash, BorderLayout.WEST);
        cashInputRow.add(txtUangDiterima, BorderLayout.CENTER);

        JPanel quickRow = new JPanel(new MigLayout("insets 0, gap 6, fillx", "[0:0, grow, fill][0:0, grow, fill][0:0, grow, fill]"));
        quickRow.setOpaque(false);
        JButton chipExact = createQuickCashChip("Uang Pas");
        chipExact.addActionListener(e -> txtUangDiterima.setText(String.valueOf(controller.getTotalBayar())));
        JButton chip50 = createQuickCashChip("50.000");
        chip50.addActionListener(e -> txtUangDiterima.setText("50000"));
        JButton chip100 = createQuickCashChip("100.000");
        chip100.addActionListener(e -> txtUangDiterima.setText("100000"));
        quickRow.add(chipExact, "growx, height 28!");
        quickRow.add(chip50, "growx, height 28!");
        quickRow.add(chip100, "growx, height 28!");

        JPanel changeRow = new JPanel(new BorderLayout());
        changeRow.setOpaque(false);
        JLabel lblChangeTitle = new JLabel("Kembalian");
        lblChangeTitle.setFont(ThemeConfig.FONT_META_BOLD);
        lblChangeTitle.setForeground(ThemeConfig.TEXT_SECONDARY);
        lblKembalianVal = new JLabel("Rp 0");
        lblKembalianVal.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblKembalianVal.setForeground(ThemeConfig.SUCCESS);
        changeRow.add(lblChangeTitle, BorderLayout.WEST);
        changeRow.add(lblKembalianVal, BorderLayout.EAST);

        tunaiBox.add(cashInputRow, "growx");
        tunaiBox.add(quickRow, "growx");
        tunaiBox.add(changeRow, "growx");

        RoundedPanel qrisBox = new RoundedPanel(10, ThemeConfig.ACCENT_COBALT_SOFT, ThemeConfig.BORDER_SOFT, 1f);
        qrisBox.setLayout(new BorderLayout());
        qrisBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        JLabel lblQrisInfo = new JLabel("<html><b>QRIS:</b> Pencatatan transaksi non-tunai nominal pas (Kembalian Rp 0).</html>");
        lblQrisInfo.setFont(ThemeConfig.FONT_META);
        lblQrisInfo.setForeground(ThemeConfig.ACCENT_COBALT);
        qrisBox.add(lblQrisInfo, BorderLayout.CENTER);

        paymentDetailContainer.add(tunaiBox, "Tunai");
        paymentDetailContainer.add(qrisBox, "QRIS");
        bottomSection.add(paymentDetailContainer, "growx");

        btnBayar = new ThemeConfig.RoundedButton("", ThemeConfig.ACCENT_COBALT, ThemeConfig.ACCENT_COBALT_DARK, Color.WHITE, null, 12);
        btnBayar.setLayout(new BorderLayout());
        btnBayar.setMinimumSize(new Dimension(0, 44));
        btnBayar.setPreferredSize(new Dimension(180, 44));
        btnBayar.setBorder(new EmptyBorder(0, 14, 0, 12));

        JLabel lblPayText = new JLabel("Bayar & Kirim ke Barista");
        lblPayText.setFont(ThemeConfig.FONT_BUTTON);
        lblPayText.setForeground(Color.WHITE);

        RoundedPanel f9Pill = new RoundedPanel(6, new Color(255, 255, 255, 45), null, 0f);
        f9Pill.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 2));
        JLabel lblPayBadge = new JLabel("F9");
        lblPayBadge.setFont(ThemeConfig.FONT_META_BOLD);
        lblPayBadge.setForeground(Color.WHITE);
        f9Pill.add(lblPayBadge);

        JPanel f9Wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 10));
        f9Wrap.setOpaque(false);
        f9Wrap.add(f9Pill);

        btnBayar.add(lblPayText, BorderLayout.CENTER);
        btnBayar.add(f9Wrap, BorderLayout.EAST);
        btnBayar.addActionListener(e -> triggerCheckout());

        bottomSection.add(btnBayar, "gapy 4, growx, height 44!");
        add(bottomSection, "growx");
    }

    private JButton createQuickCashChip(String text) {
        ThemeConfig.RoundedButton btn = new ThemeConfig.RoundedButton(
                text,
                ThemeConfig.BG_CANVAS,
                ThemeConfig.PRIMARY_SAND_HOVER,
                ThemeConfig.TEXT_PRIMARY,
                ThemeConfig.BORDER_SOFT,
                8);
        btn.setFont(ThemeConfig.FONT_META_BOLD);
        btn.setBorder(new EmptyBorder(4, 6, 4, 6));
        btn.setMinimumSize(new Dimension(0, 28));
        btn.setPreferredSize(new Dimension(60, 28));
        return btn;
    }

    private JPanel createSummaryRow(String label, JLabel valueLabel, boolean isTotal) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(isTotal ? ThemeConfig.FONT_SECTION : ThemeConfig.FONT_BODY);
        lbl.setForeground(isTotal ? ThemeConfig.TEXT_PRIMARY : ThemeConfig.TEXT_SECONDARY);

        valueLabel.setFont(isTotal ? ThemeConfig.FONT_TOTAL : ThemeConfig.FONT_BODY_BOLD);
        valueLabel.setForeground(isTotal ? ThemeConfig.SECONDARY_TERRA : ThemeConfig.TEXT_PRIMARY);

        row.add(lbl, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    private void setPaymentMethod(String method) {
        this.selectedMethod = method;
        boolean isTunai = "Tunai".equalsIgnoreCase(method);
        if (isTunai) {
            btnTunai.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            btnQris.setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
        } else {
            btnQris.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            btnTunai.setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
        }
        paymentDetailCards.show(paymentDetailContainer, isTunai ? "Tunai" : "QRIS");
        updatePaymentState();
    }

    @Override
    public void refreshView() {
        refreshCart();
    }

    public void refreshCart() {
        List<CartItem> items = controller.getCartItems();
        int totalQty = controller.getTotalCartQty();
        lblCountBadge.setText(String.valueOf(totalQty));
        btnKosongkan.setVisible(!items.isEmpty());
        lblInvoiceNo.setText("#" + controller.getNextPreviewInvoiceNumber());

        itemsListPanel.removeAll();
        if (items.isEmpty()) {
            centerCards.show(centerContainer, CARD_EMPTY);
        } else {
            for (int i = 0; i < items.size(); i++) {
                itemsListPanel.add(createCartItemRow(items.get(i), i));
                itemsListPanel.add(Box.createVerticalStrut(8));
            }
            centerCards.show(centerContainer, CARD_ITEMS);
        }
        itemsListPanel.revalidate();
        itemsListPanel.repaint();

        lblItemCountVal.setText(totalQty + " item");
        lblTotalVal.setText(ThemeConfig.formatRupiah(controller.getTotalBayar()));
        updatePaymentState();
    }

    private JPanel createCartItemRow(CartItem item, int index) {
        RoundedPanel row = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        row.setLayout(new MigLayout("wrap 1, insets 10, gap 4, fillx", "[0:0, grow, fill]"));

        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setOpaque(false);

        JLabel lblName = new JLabel(item.getMenuItem().getNamaMenu());
        lblName.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblName.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblName.setToolTipText(item.getMenuItem().getNamaMenu());
        lblName.setMinimumSize(new Dimension(0, 18));

        JButton btnRemove = new JButton("×");
        btnRemove.setFont(ThemeConfig.fontBold(15));
        btnRemove.setForeground(ThemeConfig.TEXT_SECONDARY);
        btnRemove.setContentAreaFilled(false);
        btnRemove.setBorderPainted(false);
        btnRemove.setFocusPainted(false);
        btnRemove.setBorder(new EmptyBorder(0, 4, 0, 4));
        btnRemove.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRemove.addActionListener(e -> {
            controller.removeItem(index);
            refreshCart();
            if (onCartChanged != null) {
                onCartChanged.run();
            }
        });

        top.add(lblName, BorderLayout.CENTER);
        top.add(btnRemove, BorderLayout.EAST);
        row.add(top, "growx");

        JLabel lblVariant = new JLabel(item.getRingkasanKustomisasi());
        lblVariant.setFont(ThemeConfig.FONT_META);
        lblVariant.setForeground(ThemeConfig.TEXT_SECONDARY);
        row.add(lblVariant, "growx");

        if (item.getCatatan() != null && !item.getCatatan().isBlank()) {
            JLabel lblNote = new JLabel("Catatan: " + item.getCatatan());
            lblNote.setFont(ThemeConfig.FONT_META);
            lblNote.setForeground(ThemeConfig.SECONDARY_TERRA);
            lblNote.setToolTipText(item.getCatatan());
            row.add(lblNote, "growx");
        }

        JPanel bottomRow = new JPanel(new BorderLayout());
        bottomRow.setOpaque(false);

        JPanel stepper = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        stepper.setOpaque(false);

        JButton btnMin = ThemeConfig.createOutlineButton("-", 6);
        btnMin.setPreferredSize(new Dimension(28, 26));
        btnMin.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnMin.addActionListener(e -> {
            controller.decrementOrRemoveItem(index);
            refreshCart();
            if (onCartChanged != null) {
                onCartChanged.run();
            }
        });

        JLabel lblQty = new JLabel(String.valueOf(item.getQty()), JLabel.CENTER);
        lblQty.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblQty.setPreferredSize(new Dimension(24, 26));

        JButton btnAdd = ThemeConfig.createOutlineButton("+", 6);
        btnAdd.setPreferredSize(new Dimension(28, 26));
        btnAdd.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnAdd.setEnabled(controller.getRemainingAvailableStock(item.getMenuItem()) > 0);
        btnAdd.addActionListener(e -> {
            controller.incrementItemQty(index);
            refreshCart();
            if (onCartChanged != null) {
                onCartChanged.run();
            }
        });

        stepper.add(btnMin);
        stepper.add(lblQty);
        stepper.add(btnAdd);

        JLabel lblSub = new JLabel(ThemeConfig.formatRupiah(item.getSubtotal()));
        lblSub.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblSub.setForeground(ThemeConfig.SECONDARY_TERRA);

        bottomRow.add(stepper, BorderLayout.WEST);
        bottomRow.add(lblSub, BorderLayout.EAST);
        row.add(bottomRow, "gapy 4, growx");

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 8));
        return row;
    }

    private long parseCashInput() {
        String raw = txtUangDiterima.getText().replaceAll("[^0-9]", "");
        if (raw.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private void updatePaymentState() {
        boolean hasItems = !controller.getCartItems().isEmpty();
        long total = controller.getTotalBayar();
        PembayaranStrategy strategy = controller.resolvePembayaranStrategy(selectedMethod);
        boolean requiresCash = strategy.requiresCashInput();

        if (!hasItems) {
            lblKembalianVal.setText("Rp 0");
            lblKembalianVal.setForeground(ThemeConfig.TEXT_SECONDARY);
            btnBayar.setEnabled(false);
            return;
        }

        if (!requiresCash) {
            lblKembalianVal.setText(ThemeConfig.formatRupiah(strategy.hitungKembalian(total, 0L)));
            lblKembalianVal.setForeground(ThemeConfig.SUCCESS);
            btnBayar.setEnabled(!processingCheckout);
            return;
        }

        long paid = parseCashInput();
        if (paid == 0) {
            lblKembalianVal.setText("Masukkan uang bayar");
            lblKembalianVal.setForeground(ThemeConfig.TEXT_SECONDARY);
            btnBayar.setEnabled(false);
            return;
        }

        if (strategy.isNominalValid(total, paid)) {
            long diff = strategy.hitungKembalian(total, paid);
            lblKembalianVal.setText(ThemeConfig.formatRupiah(diff));
            lblKembalianVal.setForeground(ThemeConfig.SUCCESS);
            btnBayar.setEnabled(!processingCheckout);
        } else {
            long diff = total - paid;
            lblKembalianVal.setText("Kurang " + ThemeConfig.formatRupiah(Math.abs(diff)));
            lblKembalianVal.setForeground(ThemeConfig.DANGER);
            btnBayar.setEnabled(false);
        }
    }

    public void triggerCheckout() {
        if (processingCheckout || controller.getCartItems().isEmpty()) {
            return;
        }

        long total = controller.getTotalBayar();
        PembayaranStrategy strategy = controller.resolvePembayaranStrategy(selectedMethod);
        long rawCash = strategy.requiresCashInput() ? parseCashInput() : total;

        try {
            strategy.validasi(total, rawCash);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Uang bayar harus minimal sebesar Total Bayar (" + ThemeConfig.formatRupiah(total) + ").",
                    "Pembayaran " + strategy.getNamaMetode(),
                    JOptionPane.WARNING_MESSAGE);
            if (strategy.requiresCashInput()) {
                txtUangDiterima.requestFocusInWindow();
            }
            return;
        }

        long paid = strategy.hitungUangDiterima(total, rawCash);

        String rawCustomer = txtNamaPelanggan != null && txtNamaPelanggan.getText() != null
                ? txtNamaPelanggan.getText().trim()
                : "";
        String namaPelanggan = rawCustomer.isEmpty() ? "Pelanggan Umum" : rawCustomer;

        processingCheckout = true;
        btnBayar.setEnabled(false);

        controller.checkout(
                strategy.getNamaMetode(),
                paid,
                namaPelanggan,
                savedTrx -> {
                    processingCheckout = false;
                    txtUangDiterima.setText("");
                    txtNamaPelanggan.setText("");
                    refreshCart();
                    if (onCartChanged != null) {
                        onCartChanged.run();
                    }
                    if (onCheckoutSuccess != null) {
                        onCheckoutSuccess.accept(savedTrx);
                    }
                    new StrukDialog(SwingUtilities.getWindowAncestor(this), savedTrx).setVisible(true);
                },
                err -> {
                    processingCheckout = false;
                    refreshCart();
                    JOptionPane.showMessageDialog(
                            SwingUtilities.getWindowAncestor(this),
                            err,
                            "Gagal Memproses Transaksi",
                            JOptionPane.ERROR_MESSAGE);
                });
    }

    public JTextField getTxtNamaPelanggan() {
        return txtNamaPelanggan;
    }

    public JPanel getHeaderSectionPanel() {
        return headerSection;
    }

    public JPanel getCenterSectionPanel() {
        return centerContainer;
    }

    public JPanel getBottomSectionPanel() {
        return bottomSection;
    }
}
