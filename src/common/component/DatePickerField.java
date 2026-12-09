package common.component;

import com.formdev.flatlaf.FlatClientProperties;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Komponen input tanggal bergaya HTML <input type="date"> khusus Java Swing.
 */
public class DatePickerField extends JPanel {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter API_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Locale LOCALE_ID = new Locale("id", "ID");

    private final JTextField txtDate;
    private final JButton btnCalendar;
    private final JPopupMenu popup;
    private final List<Runnable> changeListeners = new ArrayList<>();
    private LocalDate selectedDate;
    private YearMonth currentMonth;

    public DatePickerField(LocalDate initialDate) {
        setLayout(new BorderLayout());
        setOpaque(false);

        this.selectedDate = initialDate != null ? initialDate : LocalDate.now();
        this.currentMonth = YearMonth.from(this.selectedDate);

        txtDate = new JTextField(10);
        txtDate.setFont(ThemeConfig.FONT_BODY);
        txtDate.setPreferredSize(new Dimension(145, 36));
        txtDate.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd/MM/yyyy");
        txtDate.setText(this.selectedDate.format(DISPLAY_FMT));

        btnCalendar = new JButton(createCalendarIcon());
        btnCalendar.setToolTipText("Pilih tanggal");
        btnCalendar.setFocusable(false);
        btnCalendar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCalendar.setMargin(new Insets(4, 8, 4, 8));
        btnCalendar.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        txtDate.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, btnCalendar);

        popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER_SOFT, 1));

        btnCalendar.addActionListener(e -> togglePopup());
        txtDate.addActionListener(e -> {
            LocalDate before = selectedDate;
            parseManualInput();
            if (!selectedDate.equals(before)) {
                fireDateChanged();
            }
        });
        
        txtDate.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                LocalDate before = selectedDate;
                parseManualInput();
                if (!selectedDate.equals(before)) {
                    fireDateChanged();
                }
            }
        });

        add(txtDate, BorderLayout.CENTER);
    }

    private Icon createCalendarIcon() {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemeConfig.TEXT_SECONDARY);
                g2.setStroke(new BasicStroke(1.4f));

                // Kotak luar kalender
                g2.drawRoundRect(x + 1, y + 3, 13, 11, 3, 3);
                // Garis header atas
                g2.drawLine(x + 1, y + 6, x + 14, y + 6);
                // Dua pengait atas
                g2.drawLine(x + 4, y + 1, x + 4, y + 4);
                g2.drawLine(x + 11, y + 1, x + 11, y + 4);
                // Titik tanggal
                g2.fillRect(x + 4, y + 8, 2, 2);
                g2.fillRect(x + 7, y + 8, 2, 2);
                g2.fillRect(x + 10, y + 8, 2, 2);
                g2.fillRect(x + 4, y + 11, 2, 2);
                g2.fillRect(x + 7, y + 11, 2, 2);

                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };
    }

    public void addDateChangeListener(Runnable listener) {
        if (listener != null) {
            changeListeners.add(listener);
        }
    }

    private void fireDateChanged() {
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }

    private void togglePopup() {
        if (popup.isVisible()) {
            popup.setVisible(false);
            return;
        }
        parseManualInput();
        currentMonth = YearMonth.from(selectedDate);
        rebuildCalendarPopup();
        popup.show(txtDate, 0, txtDate.getHeight() + 4);
    }

    private void rebuildCalendarPopup() {
        popup.removeAll();

        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBackground(ThemeConfig.SURFACE);
        container.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        container.setPreferredSize(new Dimension(265, 255));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JButton btnPrev = createNavButton("<");
        btnPrev.addActionListener(e -> {
            currentMonth = currentMonth.minusMonths(1);
            rebuildCalendarPopup();
            popup.pack();
        });

        JButton btnNext = createNavButton(">");
        btnNext.addActionListener(e -> {
            currentMonth = currentMonth.plusMonths(1);
            rebuildCalendarPopup();
            popup.pack();
        });

        String monthTitle = currentMonth.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ID)
                + " " + currentMonth.getYear();
        JLabel lblMonth = new JLabel(monthTitle, SwingConstants.CENTER);
        lblMonth.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblMonth.setForeground(ThemeConfig.TEXT_PRIMARY);

        header.add(btnPrev, BorderLayout.WEST);
        header.add(lblMonth, BorderLayout.CENTER);
        header.add(btnNext, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 7, 3, 3));
        grid.setOpaque(false);

        String[] dayNames = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        for (String d : dayNames) {
            JLabel lblDay = new JLabel(d, SwingConstants.CENTER);
            lblDay.setFont(ThemeConfig.FONT_META_BOLD);
            lblDay.setForeground(ThemeConfig.TEXT_SECONDARY);
            grid.add(lblDay);
        }

        LocalDate firstOfMonth = currentMonth.atDay(1);
        int startOffset = firstOfMonth.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        for (int i = 0; i < startOffset; i++) {
            grid.add(new JLabel(""));
        }

        int daysInMonth = currentMonth.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentMonth.atDay(day);
            JButton btnDay = new JButton(String.valueOf(day));
            btnDay.setFont(ThemeConfig.FONT_META);
            btnDay.setMargin(new Insets(2, 2, 2, 2));
            btnDay.setFocusable(false);
            btnDay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            if (date.equals(selectedDate)) {
                btnDay.setBackground(ThemeConfig.SECONDARY_TERRA);
                btnDay.setForeground(Color.WHITE);
                btnDay.setOpaque(true);
            } else if (date.equals(LocalDate.now())) {
                btnDay.setBackground(ThemeConfig.PRIMARY_SAND_TINT);
                btnDay.setForeground(ThemeConfig.SECONDARY_TERRA);
                btnDay.setOpaque(true);
            } else {
                btnDay.setBackground(ThemeConfig.SURFACE);
                btnDay.setForeground(ThemeConfig.TEXT_PRIMARY);
            }

            btnDay.addActionListener(e -> {
                setDate(date);
                popup.setVisible(false);
                fireDateChanged();
            });
            grid.add(btnDay);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        JButton btnToday = new JButton("Hari Ini");
        btnToday.setFont(ThemeConfig.FONT_META_BOLD);
        btnToday.setForeground(ThemeConfig.SECONDARY_TERRA);
        btnToday.setBorderPainted(false);
        btnToday.setContentAreaFilled(false);
        btnToday.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnToday.addActionListener(e -> {
            setDate(LocalDate.now());
            popup.setVisible(false);
            fireDateChanged();
        });
        footer.add(btnToday);

        container.add(header, BorderLayout.NORTH);
        container.add(grid, BorderLayout.CENTER);
        container.add(footer, BorderLayout.SOUTH);

        popup.add(container);
    }

    private JButton createNavButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeConfig.FONT_META_BOLD);
        btn.setMargin(new Insets(2, 8, 2, 8));
        btn.setFocusable(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void parseManualInput() {
        String raw = txtDate.getText().trim();
        if (raw.isEmpty()) {
            return;
        }
        try {
            selectedDate = LocalDate.parse(raw, DISPLAY_FMT);
            txtDate.setText(selectedDate.format(DISPLAY_FMT));
        } catch (DateTimeParseException ex1) {
            try {
                selectedDate = LocalDate.parse(raw, API_FMT);
                txtDate.setText(selectedDate.format(DISPLAY_FMT));
            } catch (DateTimeParseException ex2) {
                txtDate.setText(selectedDate.format(DISPLAY_FMT));
            }
        }
    }

    public LocalDate getDate() {
        parseManualInput();
        return selectedDate;
    }

    public void setDate(LocalDate date) {
        if (date != null) {
            this.selectedDate = date;
            this.currentMonth = YearMonth.from(date);
            this.txtDate.setText(date.format(DISPLAY_FMT));
        }
    }

    public String getApiDateString() {
        return getDate().format(API_FMT);
    }
}