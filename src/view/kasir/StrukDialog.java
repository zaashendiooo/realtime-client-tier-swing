package view.kasir;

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
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

public class StrukDialog extends BaseKasirDialog {
    private static final int DEFAULT_RECEIPT_CHAR_WIDTH = 42;

    private final Transaksi transaksi;
    private final StrukFormatter formatter;
    private final StrukPrintable printer;
    private final StrukExportable exporter;
    private RoundedPanel paperCard;
    private JTextArea txtReceipt;

    public StrukDialog(Window owner, Transaksi transaksi) {
        this(owner, transaksi, new StrukFormatter(DEFAULT_RECEIPT_CHAR_WIDTH), new StrukPrinterService(),
                new StrukFileExporter());
    }

    public StrukDialog(
            Window owner,
            Transaksi transaksi,
            StrukPrintable printer,
            StrukExportable exporter) {
        this(owner, transaksi, new StrukFormatter(DEFAULT_RECEIPT_CHAR_WIDTH), printer, exporter);
    }

    public StrukDialog(
            Window owner,
            Transaksi transaksi,
            StrukFormatter formatter,
            StrukPrintable printer,
            StrukExportable exporter) {
        super(owner, "Struk Pembelian • " + Objects.requireNonNull(transaksi, "transaksi tidak boleh null").getNoNota(),
                ThemeConfig.BG_CANVAS);
        this.transaksi = transaksi;
        this.formatter = Objects.requireNonNull(formatter, "formatter tidak boleh null");
        this.printer = Objects.requireNonNull(printer, "printer tidak boleh null");
        this.exporter = Objects.requireNonNull(exporter, "exporter tidak boleh null");

        configureDialogLayout(new MigLayout("wrap 1, insets 20, gapy 14, fill", "[grow, fill]"));
        buildDialogUI(owner);
    }

    public static int getReceiptCharWidth() {
        return DEFAULT_RECEIPT_CHAR_WIDTH;
    }

    @Override
    protected void initDialogContent() {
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

        txtReceipt = new JTextArea(formatter.format(transaksi));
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
                fm.charWidth('=') * formatter.getReceiptWidth() + 8,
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
                boolean printed = printer.print(txtReceipt);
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
                    exporter.exportToFile(chooser.getSelectedFile(), txtReceipt.getText());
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

    public JTextArea getTxtReceipt() {
        return txtReceipt;
    }

    public RoundedPanel getPaperCard() {
        return paperCard;
    }
}
