package view.kasir;

import java.awt.print.PrinterException;
import javax.swing.JTextArea;

public interface StrukPrintable {
    boolean print(JTextArea receiptArea) throws PrinterException;
}
