package view.kasir;

import common.config.AppConfig;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import model.kasir.DetailTransaksi;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

/**
 * Dialog modal preview, cetak, dan simpan struk belanja ComPOS — Kopi Kenangan.
 */
public class StrukDialog extends JDialog {

    public static final int RECEIPT_CHAR_WIDTH = 42;

    private final Transaksi transaksi;
    private RoundedPanel paperCard;
    private JTextArea txtReceipt;

    public StrukDialog(Window owner, Transaksi transaksi) {
        super(owner, "Struk Pembelian • " + transaksi.getNoNota(), ModalityType.APPLICATION_MODAL);
        this.transaksi = transaksi;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20, gapy 14, fill", "[grow, fill]"));

        initComponents();
        pack();
        setLocationRelativeTo(owner);
    }

    private void initComponents() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JLabel lblTitle = new JLabel("Preview Struk Belanja");
        lblTitle.setFont(ThemeConfig.FONT_SECTION);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblBadge = new JLabel(transaksi.getMetodePembayaran() + " • " + transaksi.getStatus());
        lblBadge.setFont(ThemeConfig.FONT_META_BOLD);
        lblBadge.setForeground(ThemeConfig.SUCCESS);

        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblBadge, BorderLayout.EAST);
        add(header);

        paperCard = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1f);
        paperCard.setLayout(new BorderLayout());
        paperCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        txtReceipt = new JTextArea(buildReceiptText());
        txtReceipt.setEditable(false);
        txtReceipt.setFocusable(false);
        if (txtReceipt.getCaret() != null) {
            txtReceipt.getCaret().setVisible(false);
        }
        txtReceipt.setFont(ThemeConfig.FONT_MONO);
        txtReceipt.setForeground(ThemeConfig.TEXT_PRIMARY);
        txtReceipt.setBackground(ThemeConfig.SURFACE);
        txtReceipt.setBorder(null);
        txtReceipt.setCaretPosition(0);

        FontMetrics fm = txtReceipt.getFontMetrics(ThemeConfig.FONT_MONO);
        int receiptPixelWidth = Math.max(
                fm.charWidth('=') * RECEIPT_CHAR_WIDTH + 8,
                txtReceipt.getPreferredSize().width + 4);
        int prefHeight = txtReceipt.getPreferredSize().height;
        int receiptHeight = Math.min(480, Math.max(250, prefHeight + 12));
        int scrollBarReserve = prefHeight + 12 > 480 ? 14 : 4;

        JPanel receiptHolder = new JPanel(new GridBagLayout());
        receiptHolder.setBackground(ThemeConfig.SURFACE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.NORTH;
        receiptHolder.add(txtReceipt, gbc);

        JScrollPane scroll = new JScrollPane(receiptHolder);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(ThemeConfig.SURFACE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        scroll.setPreferredSize(new Dimension(receiptPixelWidth + scrollBarReserve + 8, receiptHeight));

        paperCard.add(scroll, BorderLayout.CENTER);
        add(paperCard, "grow");

        JPanel actions = new JPanel(new MigLayout("insets 0, gap 10, fillx", "[grow, fill][100!]"));
        actions.setOpaque(false);

        JButton btnPrintOrSave = ThemeConfig.createPrimaryCobaltButton("Cetak / Simpan", 10);
        btnPrintOrSave.setPreferredSize(new Dimension(150, 42));
        btnPrintOrSave.addActionListener(e -> printOrSaveReceipt());

        JButton btnClose = ThemeConfig.createOutlineButton("Tutup", 10);
        btnClose.setPreferredSize(new Dimension(100, 42));
        btnClose.addActionListener(e -> dispose());

        actions.add(btnPrintOrSave);
        actions.add(btnClose);
        add(actions);
    }

    private void printOrSaveReceipt() {
        Object[] options = {"Cetak ke Printer", "Simpan sebagai .TXT", "Batal"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Pilih tindakan untuk struk " + transaksi.getNoNota() + ":",
                "Cetak / Simpan Struk",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (choice == 0) {
            try {
                boolean printed = txtReceipt.print();
                if (printed) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Struk berhasil dikirim ke printer.",
                            "Cetak Struk",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Printer tidak tersedia: " + ex.getMessage(),
                        "Cetak Struk",
                        JOptionPane.WARNING_MESSAGE);
            }
        } else if (choice == 1) {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(transaksi.getNoNota() + ".txt"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.writeString(chooser.getSelectedFile().toPath(), txtReceipt.getText(), StandardCharsets.UTF_8);
                    JOptionPane.showMessageDialog(
                            this,
                            "Struk berhasil disimpan ke:\n" + chooser.getSelectedFile().getAbsolutePath(),
                            "Simpan Struk",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Gagal menyimpan file struk: " + ex.getMessage(),
                            "Simpan Struk",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private String buildReceiptText() {
        String line = "=".repeat(RECEIPT_CHAR_WIDTH);
        String dash = "-".repeat(RECEIPT_CHAR_WIDTH);
        StringBuilder sb = new StringBuilder();

        sb.append(centerText("ComPOS - KOPI KENANGAN", RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(centerText(AppConfig.OUTLET_INFO, RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(centerText(AppConfig.OUTLET_ADDRESS, RECEIPT_CHAR_WIDTH)).append('\n');
        if (AppConfig.OUTLET_PHONE != null && !AppConfig.OUTLET_PHONE.isBlank()) {
            sb.append(centerText(AppConfig.OUTLET_PHONE, RECEIPT_CHAR_WIDTH)).append('\n');
        }
        sb.append(line).append('\n');
        sb.append(String.format("%-11s: %s%n", "No. Nota", transaksi.getNoNota()));
        sb.append(String.format("%-11s: %s WIB%n", "Waktu", transaksi.getWaktuFormatted()));
        sb.append(String.format("%-11s: %s%n", "Kasir", transaksi.getNamaKasir()));
        sb.append(String.format("%-11s: %s%n", "Customer", transaksi.getNamaPelanggan()));
        sb.append(String.format("%-11s: %s%n", "Metode", transaksi.getMetodePembayaran()));
        sb.append(dash).append('\n');

        for (DetailTransaksi d : transaksi.getDetailItems()) {
            sb.append(d.getNamaMenu()).append('\n');
            if (d.getRingkasanVarian() != null && !d.getRingkasanVarian().isBlank()) {
                sb.append("  ").append(d.getRingkasanVarian()).append('\n');
            }
            if (d.getCatatan() != null && !d.getCatatan().isBlank()) {
                sb.append("  Catatan: ").append(d.getCatatan()).append('\n');
            }
            String leftQty = String.format("  %dx @ %s", d.getQty(), ThemeConfig.formatRupiah(d.getHargaSatuan()));
            String rightSub = ThemeConfig.formatRupiah(d.getSubtotal());
            sb.append(padColumns(leftQty, rightSub, RECEIPT_CHAR_WIDTH)).append('\n');
        }

        sb.append(dash).append('\n');
        sb.append(padColumns("TOTAL BAYAR", ThemeConfig.formatRupiah(transaksi.getTotalBayar()), RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(padColumns("Bayar (" + transaksi.getMetodePembayaran() + ")",
                ThemeConfig.formatRupiah(transaksi.getUangDiterima()), RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(padColumns("Kembalian", ThemeConfig.formatRupiah(transaksi.getKembalian()), RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(line).append('\n');
        sb.append(centerText("Status: " + transaksi.getStatus(), RECEIPT_CHAR_WIDTH)).append('\n');
        sb.append(centerText("Terima kasih & selamat menikmati!", RECEIPT_CHAR_WIDTH)).append('\n');
        return sb.toString();
    }

    private String padColumns(String left, String right, int width) {
        int spaces = Math.max(1, width - left.length() - right.length());
        return left + " ".repeat(spaces) + right;
    }

    private String centerText(String text, int width) {
        if (text == null) {
            return "";
        }
        if (text.length() >= width) {
            return text;
        }
        int leftPad = (width - text.length()) / 2;
        return " ".repeat(leftPad) + text;
    }

    public JTextArea getTxtReceipt() {
        return txtReceipt;
    }

    public RoundedPanel getPaperCard() {
        return paperCard;
    }
}
