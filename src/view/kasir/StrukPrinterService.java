package view.kasir;

import java.awt.print.PrinterException;
import java.util.Objects;
import javax.swing.JTextArea;

public class StrukPrinterService implements StrukPrintable {
    @Override
    public boolean print(JTextArea receiptArea) throws PrinterException {
        return Objects.requireNonNull(receiptArea, "receiptArea tidak boleh null").print();
    }
}
