package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import model.kasir.CartItem;
import model.kasir.MenuItem;
import net.miginfocom.swing.MigLayout;
public class KustomisasiMenuDialog extends JDialog {

    private static final Color AVAILABLE_BG = new Color(0xDC, 0xFC, 0xE7);
    private static final Color AVAILABLE_BORDER = new Color(0xBB, 0xF7, 0xD0);

    private final MenuItem menuItem;
    private final int maxStock;
    private final Consumer<CartItem> onConfirm;

    private String selectedUkuran;
    private String selectedSuhu;
    private int qty = 1;

    private final List<OptionChip> ukuranChips = new ArrayList<>();
    private final List<OptionChip> suhuChips = new ArrayList<>();

    private JPanel headerPanel;
    private RoundedPanel stockBadge;
    private JLabel lblStock;
    private JTextField txtCatatan;
    private JLabel lblQty;
    private JButton btnMinus;
    private JButton btnPlus;
    private JLabel lblDynamicSubtotal;

    public KustomisasiMenuDialog(Window owner, MenuItem menuItem, int maxStock, Consumer<CartItem> onConfirm) {
        super(owner, "Kustomisasi Menu", ModalityType.APPLICATION_MODAL);
        this.menuItem = menuItem;
        this.maxStock = Math.max(1, maxStock);
        this.onConfirm = onConfirm;

        if (menuItem.isMinuman() && menuItem.hasLargeOption()) {
            this.selectedUkuran = "Regular";
            this.selectedSuhu = "Ice";
        } else {
            this.selectedUkuran = "Standard";
            this.selectedSuhu = "-";
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(ThemeConfig.SURFACE);
        setLayout(new MigLayout("wrap 1, insets 22, gapy 14, fillx", "[470!, grow, fill]"));

        initHeader();
        initOptions();
        initNotesAndQty();
        initFooter();
        refreshDynamicPrice();

        pack();
        setLocationRelativeTo(owner);
    }

    private void initHeader() {
        headerPanel = new JPanel(new MigLayout("insets 0, fillx", "[0:0, grow, fill]12[]", "[top]"));
        headerPanel.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, fillx", "[0:0, grow, fill]"));
        left.setOpaque(false);

        JLabel lblMeta = new JLabel(menuItem.getKategori() + " • " + menuItem.getKodeMenu());
        lblMeta.setFont(ThemeConfig.FONT_META_BOLD);
        lblMeta.setForeground(ThemeConfig.SECONDARY_TERRA);

        JLabel lblName = new JLabel(menuItem.getNamaMenu());
        lblName.setFont(ThemeConfig.fontBold(19));
        lblName.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblDesc = new JLabel("<html><div style='width:295px;'>" + menuItem.getDeskripsi() + "</div></html>");
        lblDesc.setFont(ThemeConfig.FONT_META);
        lblDesc.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblMeta, "growx");
        left.add(lblName, "growx");
        left.add(lblDesc, "growx");

        stockBadge = new RoundedPanel(8, AVAILABLE_BG, AVAILABLE_BORDER, 1f);
        stockBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 4));
        lblStock = new JLabel("Tersedia");
        lblStock.setFont(ThemeConfig.FONT_META_BOLD);
        lblStock.setForeground(ThemeConfig.SUCCESS);
        stockBadge.add(lblStock);
        stockBadge.setMinimumSize(stockBadge.getPreferredSize());

        headerPanel.add(left, "growx");
        headerPanel.add(stockBadge, "aligny top");
        add(headerPanel, "growx");
    }

    private void initOptions() {
        if (menuItem.isMinuman() && menuItem.hasLargeOption()) {
            // 1. Ukuran (menggunakan harga_regular dan harga_large eksak per menu)
            add(createSectionLabel("Ukuran Gelas"));
            JPanel ukuranRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            ukuranRow.setOpaque(false);

            OptionChip reg = new OptionChip(
                    "Regular (" + ThemeConfig.formatRupiah(menuItem.getHargaRegular()) + ")",
                    "Regular",
                    ukuranChips,
                    val -> {
                        selectedUkuran = val;
                        refreshDynamicPrice();
                    });
            OptionChip lrg = new OptionChip(
                    "Large (" + ThemeConfig.formatRupiah(menuItem.getHargaLarge()) + ")",
                    "Large",
                    ukuranChips,
                    val -> {
                        selectedUkuran = val;
                        refreshDynamicPrice();
                    });
            ukuranChips.add(reg);
            ukuranChips.add(lrg);
            ukuranRow.add(reg);
            ukuranRow.add(lrg);
            reg.setSelectedState(true);
            add(ukuranRow);

            // 2. Suhu (untuk Freezy, default Ice dan Hot dinonaktifkan)
            add(createSectionLabel(menuItem.isFreezy() ? "Suhu Penyajian (Freezy khusus Ice)" : "Suhu Penyajian"));
            JPanel suhuRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            suhuRow.setOpaque(false);
            OptionChip ice = new OptionChip("Ice", "Ice", suhuChips, val -> selectedSuhu = val);
            OptionChip hot = new OptionChip("Hot", "Hot", suhuChips, val -> selectedSuhu = val);
            if (menuItem.isFreezy()) {
                hot.setEnabled(false);
            }
            suhuChips.add(ice);
            suhuChips.add(hot);
            suhuRow.add(ice);
            suhuRow.add(hot);
            ice.setSelectedState(true);
            add(suhuRow);
        } else {
            // Menu Makanan / Food: ukuran terkunci Standard, tanpa pilihan suhu
            add(createSectionLabel("Ukuran & Penyajian"));
            RoundedPanel foodInfo = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
            foodInfo.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 8));
            JLabel lblFood = new JLabel("Standard (" + ThemeConfig.formatRupiah(menuItem.getHargaRegular()) + ") • Tanpa pilihan suhu");
            lblFood.setFont(ThemeConfig.FONT_BODY_BOLD);
            lblFood.setForeground(ThemeConfig.TEXT_PRIMARY);
            foodInfo.add(lblFood);
            add(foodInfo);
        }
    }

    private void initNotesAndQty() {
        add(createSectionLabel("Catatan Tambahan (Opsional)"));
        txtCatatan = new JTextField();
        txtCatatan.setFont(ThemeConfig.FONT_BODY);
        txtCatatan.setPreferredSize(new Dimension(200, 38));
        txtCatatan.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Less sugar, Pisah es, Hangatkan...");
        add(txtCatatan);

        JPanel qtyRow = new JPanel(new BorderLayout());
        qtyRow.setOpaque(false);

        JLabel lblTitleQty = createSectionLabel("Jumlah Pesanan");
        JPanel stepper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        stepper.setOpaque(false);

        btnMinus = ThemeConfig.createOutlineButton("-", 8);
        btnMinus.setPreferredSize(new Dimension(36, 34));
        btnMinus.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnMinus.addActionListener(e -> updateQty(qty - 1));

        lblQty = new JLabel("1", JLabel.CENTER);
        lblQty.setFont(ThemeConfig.FONT_SECTION);
        lblQty.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblQty.setPreferredSize(new Dimension(34, 34));

        btnPlus = ThemeConfig.createOutlineButton("+", 8);
        btnPlus.setPreferredSize(new Dimension(36, 34));
        btnPlus.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnPlus.addActionListener(e -> updateQty(qty + 1));

        stepper.add(btnMinus);
        stepper.add(lblQty);
        stepper.add(btnPlus);

        qtyRow.add(lblTitleQty, BorderLayout.WEST);
        qtyRow.add(stepper, BorderLayout.EAST);
        add(qtyRow);
        updateQty(1);
    }

    private void initFooter() {
        RoundedPanel priceBox = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        priceBox.setLayout(new BorderLayout());
        priceBox.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel lblSubTitle = new JLabel("Subtotal Item");
        lblSubTitle.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblSubTitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        lblDynamicSubtotal = new JLabel(ThemeConfig.formatRupiah(menuItem.getHargaRegular()));
        lblDynamicSubtotal.setFont(ThemeConfig.FONT_TOTAL);
        lblDynamicSubtotal.setForeground(ThemeConfig.SECONDARY_TERRA);

        priceBox.add(lblSubTitle, BorderLayout.WEST);
        priceBox.add(lblDynamicSubtotal, BorderLayout.EAST);
        add(priceBox);

        JPanel actions = new JPanel(new MigLayout("insets 2 0 0 0, gap 10, fillx", "[110!][grow, fill]"));
        actions.setOpaque(false);

        JButton btnBatal = ThemeConfig.createOutlineButton("Batal", 10);
        btnBatal.setPreferredSize(new Dimension(110, 42));
        btnBatal.addActionListener(e -> dispose());

        JButton btnAdd = ThemeConfig.createPrimaryCobaltButton("Tambah ke Keranjang", 10);
        btnAdd.setPreferredSize(new Dimension(200, 42));
        btnAdd.addActionListener(e -> {
            CartItem result = new CartItem(
                    menuItem,
                    selectedUkuran,
                    selectedSuhu,
                    txtCatatan.getText(),
                    qty);
            if (onConfirm != null) {
                onConfirm.accept(result);
            }
            dispose();
        });

        actions.add(btnBatal);
        actions.add(btnAdd);
        add(actions);
    }

    private void updateQty(int newQty) {
        qty = Math.max(1, Math.min(maxStock, newQty));
        lblQty.setText(String.valueOf(qty));
        btnMinus.setEnabled(qty > 1);
        btnPlus.setEnabled(qty < maxStock);
        refreshDynamicPrice();
    }

    private void refreshDynamicPrice() {
        long unitPrice = ("Large".equalsIgnoreCase(selectedUkuran) && menuItem.hasLargeOption())
                ? menuItem.getHargaLarge()
                : menuItem.getHargaRegular();
        long total = unitPrice * qty;
        if (lblDynamicSubtotal != null) {
            lblDynamicSubtotal.setText(ThemeConfig.formatRupiah(total));
        }
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ThemeConfig.FONT_META_BOLD);
        label.setForeground(ThemeConfig.TEXT_SECONDARY);
        return label;
    }

    public JPanel getHeaderPanel() {
        return headerPanel;
    }

    public RoundedPanel getStockBadge() {
        return stockBadge;
    }

    public String getStockBadgeText() {
        return lblStock != null ? lblStock.getText() : "";
    }

    private static final class OptionChip extends ThemeConfig.RoundedButton {
        private final String value;
        private boolean selected;

        private OptionChip(String label, String value, List<OptionChip> group, Consumer<String> onSelect) {
            super(label, ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT, 8);
            this.value = value;
            setFont(ThemeConfig.FONT_META_BOLD);
            setBorder(new EmptyBorder(6, 12, 6, 12));
            addActionListener(e -> {
                for (OptionChip c : group) {
                    c.setSelectedState(c == this);
                }
                if (onSelect != null) {
                    onSelect.accept(this.value);
                }
            });
        }

        private void setSelectedState(boolean selected) {
            this.selected = selected;
            if (selected) {
                setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            } else {
                setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, 34);
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            if (b) {
                setSelectedState(selected);
            }
        }
    }
}
