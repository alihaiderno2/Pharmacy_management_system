import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class PharmacyGUI extends JFrame {
    private DatabaseHandler db;
    private CardLayout card = new CardLayout();
    private JPanel container = new JPanel(card);
    private JTable searchTable = new JTable();
    private JTable cartTable = new JTable();
    private DefaultTableModel cartModel = new DefaultTableModel(new String[]{"ID", "Item", "Qty", "Price"}, 0);
    private double grandTotal = 0;
    private JLabel totalLabel = new JLabel("Total Bill: 0.00");

    // Modern Color Palette
    Color primaryColor = new Color(37, 99, 235);   // Modern Blue
    Color successColor = new Color(22, 163, 74);   // Modern Green
    Color dangerColor = new Color(220, 38, 38);    // Modern Red
    Color bgColor = new Color(243, 244, 246);      // Light Grey Background

    public static void main(String[] args) {
        try {
            // FIX: Use the System Look and Feel (Built-in) instead of FlatLaf
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            // Optional: Tweaks for standard Swing to look cleaner
            UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        } catch (Exception e) {
            System.out.println("Could not set System Look and Feel.");
        }
        SwingUtilities.invokeLater(() -> new PharmacyGUI(new DatabaseHandler()));
    }

    public PharmacyGUI(DatabaseHandler dbHandler) {
        this.db = dbHandler;
        setTitle("Pharmacy Pro Management - Full Suite");
        setSize(1280, 850);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel loginP = createLoginPanel();
        JPanel salesP = createSalesPanel();
        JPanel adminP = createAdminDashboard();

        container.add(loginP, "login");
        container.add(salesP, "sales");
        container.add(adminP, "admin");

        add(container);
        setVisible(true);
    }

    private JPanel createLoginPanel() {
        // 1. USE THE CUSTOM BACKGROUND PANEL
        JPanel mainPanel = new BackgroundPanel("C://Users//User//Downloads//pharmacy//pharmacy//src//background.jpg", new GridBagLayout());

        // 2. The Card (White Box)
        JPanel cardPanel = new JPanel();
        cardPanel.setLayout(new BoxLayout(cardPanel, BoxLayout.Y_AXIS));
        // White color with alpha (230) for slight transparency
        cardPanel.setBackground(new Color(255, 255, 255, 150));
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0,0,0), 2),
                new EmptyBorder(40, 40, 40, 40)
        ));

        // 3. Components
        JLabel title = new JLabel("Pharmacy Pro");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(new Color(17, 24, 39));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subTitle = new JLabel("Sign in to your account");
        subTitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subTitle.setForeground(Color.GRAY);
        subTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField uF = new JTextField(20);
        JPasswordField pF = new JPasswordField(20);
        styleField(uF);
        styleField(pF);

        JButton lBtn = new JButton("Sign In");
        styleButton(lBtn, primaryColor);
        lBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        lBtn.setMaximumSize(new Dimension(300, 40));

        // 4. Assembly
        cardPanel.add(title);
        cardPanel.add(Box.createVerticalStrut(10));
        cardPanel.add(subTitle);
        cardPanel.add(Box.createVerticalStrut(30));
        cardPanel.add(createLabel("Username"));
        cardPanel.add(uF);
        cardPanel.add(Box.createVerticalStrut(15));
        cardPanel.add(createLabel("Password"));
        cardPanel.add(pF);
        cardPanel.add(Box.createVerticalStrut(25));
        cardPanel.add(lBtn);

        mainPanel.add(cardPanel);



        lBtn.addActionListener(e -> {
            String role = db.login(uF.getText(), new String(pF.getPassword()));
            if (role != null) {
                if (role.equals("ADMIN")) card.show(container, "admin");
                else {
                    searchTable.setModel(db.searchMedicine(""));
                    card.show(container, "sales");
                }
                uF.setText(""); pF.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Credentials", "Login Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return mainPanel;
    }
    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(55, 65, 81));
        l.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Wrapper for alignment
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.add(l, BorderLayout.WEST);
        p.setMaximumSize(new Dimension(300, 20));
        return l;
    }

    private void styleField(JTextField f) {
        f.setMaximumSize(new Dimension(300, 35));
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    }

    private JPanel createSalesPanel() {
        JPanel p = new JPanel(new BorderLayout());
        JTextField searchF = new JTextField();
        searchF.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        searchF.setBorder(BorderFactory.createTitledBorder("Search Medicine..."));

        searchF.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { searchTable.setModel(db.searchMedicine(searchF.getText())); }
            public void removeUpdate(DocumentEvent e) { searchTable.setModel(db.searchMedicine(searchF.getText())); }
            public void changedUpdate(DocumentEvent e) { }
        });

        cartTable.setModel(cartModel);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(searchTable), new JScrollPane(cartTable));
        split.setDividerLocation(800);

        JButton checkoutBtn = new JButton("FINALIZE & PRINT BILL");
        styleButton(checkoutBtn, successColor);

        checkoutBtn.addActionListener(e -> {
            if(cartModel.getRowCount() == 0) return;
            try {
                // Returns the filename of the receipt
                String receiptFile = db.finalizeSale(grandTotal, cartModel);
                JOptionPane.showMessageDialog(this, "Sale Completed!\nReceipt saved to: " + receiptFile);
                cartModel.setRowCount(0); grandTotal = 0; totalLabel.setText("Total Bill: 0.00");
                searchTable.setModel(db.searchMedicine(""));
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JPanel bot = new JPanel(new BorderLayout());
        bot.setBorder(new EmptyBorder(10,10,10,10));
        bot.add(totalLabel, BorderLayout.WEST); bot.add(checkoutBtn, BorderLayout.EAST);
        p.add(searchF, BorderLayout.NORTH); p.add(split, BorderLayout.CENTER); p.add(bot, BorderLayout.SOUTH);

        searchTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int r = searchTable.getSelectedRow();
                if (r == -1) return;
                int stock = (int) searchTable.getValueAt(r, 3);
                String qS = JOptionPane.showInputDialog("Qty (Stock: " + stock + "):");
                if (qS != null) {
                    try {
                        int q = Integer.parseInt(qS);
                        if (q <= stock && q > 0) {
                            double pr = (double) searchTable.getValueAt(r, 2);
                            cartModel.addRow(new Object[]{searchTable.getValueAt(r,0), searchTable.getValueAt(r,1), q, pr*q});
                            grandTotal += (pr*q);
                            totalLabel.setText("Total Bill: " + String.format("%.2f", grandTotal));
                        } else {
                            JOptionPane.showMessageDialog(null, "Invalid Quantity");
                        }
                    } catch (NumberFormatException ex) { /* Ignore */ }
                }
            }
        });
        return p;
    }

    private JPanel createAdminDashboard() {
        // USE THE CUSTOM BACKGROUND PANEL
        JPanel p = new BackgroundPanel("C://Users//User//Downloads//pharmacy//pharmacy//src//background.jpg", new GridLayout(2, 2, 40, 40));
        p.setBorder(BorderFactory.createEmptyBorder(100, 100, 100, 100));

        JButton m1 = new JButton("MANAGE MEDICINES"); styleButton(m1, primaryColor);
        JButton m2 = new JButton("MANAGE PHARMACISTS"); styleButton(m2, primaryColor);
        JButton m3 = new JButton("MANAGE SUPPLIERS"); styleButton(m3, primaryColor);
        JButton m4 = new JButton("MANAGE ADMINS"); styleButton(m4, new Color(102, 51, 153)); // Purple

        JButton logout = new JButton("LOGOUT"); styleButton(logout, dangerColor);

        m1.addActionListener(e -> openMedicineFrame());
        m2.addActionListener(e -> openPharmaFrame());
        m3.addActionListener(e -> openSupplierFrame());
        m4.addActionListener(e -> openAdminFrame());
        logout.addActionListener(e -> card.show(container, "login"));

        p.add(m1); p.add(m2); p.add(m3); p.add(m4); p.add(logout);
        return p;
    }

    // --- Sub-Frames ---
    private void openMedicineFrame() {
        JFrame f = new JFrame("Medicine Management"); f.setSize(850, 650); f.setLayout(new BorderLayout());
        String[] cols = {"ID", "Name", "Price", "Stock"};
        JTable tbl = new JTable(db.getTableData("SELECT MedID, MedName, Price, StockQty FROM MEDICINES", cols));
        f.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(3, 4, 10, 10));
        JTextField n = new JTextField(); JTextField p = new JTextField(); JTextField s = new JTextField();
        JComboBox<String> catBox = new JComboBox<>(db.getCategoryNames());
        JButton add = new JButton("ADD"); styleButton(add, successColor);
        JButton del = new JButton("DELETE"); styleButton(del, dangerColor);

        form.add(new JLabel("Name:")); form.add(n); form.add(new JLabel("Price:")); form.add(p);
        form.add(new JLabel("Stock:")); form.add(s); form.add(new JLabel("Category:")); form.add(catBox);
        form.add(add); form.add(del);
        f.add(form, BorderLayout.SOUTH);

        add.addActionListener(e -> {
            try {
                int catId = db.getCategoryIdByName(catBox.getSelectedItem().toString());
                db.addMedicine(n.getText(), Double.parseDouble(p.getText()), Integer.parseInt(s.getText()), catId);
                tbl.setModel(db.getTableData("SELECT MedID, MedName, Price, StockQty FROM MEDICINES", cols));
            } catch (Exception ex) { JOptionPane.showMessageDialog(f, "Input Error!"); }
        });
        del.addActionListener(e -> {
            try { db.deleteRecord("MEDICINES", "MedID", (int)tbl.getValueAt(tbl.getSelectedRow(),0));
                tbl.setModel(db.getTableData("SELECT MedID, MedName, Price, StockQty FROM MEDICINES", cols)); } catch (Exception ex) {}
        });
        f.setVisible(true);
    }

    private void openPharmaFrame() {
        JFrame f = new JFrame("Pharmacist Management");
        f.setSize(750, 550);
        f.setLayout(new BorderLayout());
        f.setLocationRelativeTo(null); // Center the window

        // 1. Setup Table
        String[] cols = {"ID", "Name", "Shift"};
        // Load data from PHARMACIST table
        JTable tbl = new JTable(db.getTableData("SELECT PharmacistID, P_Name, ShiftTime FROM PHARMACIST", cols));
        f.add(new JScrollPane(tbl), BorderLayout.CENTER);

        // 2. Setup Form
        JPanel form = new JPanel(new GridLayout(2, 4, 10, 10));
        JTextField n = new JTextField();
        JTextField pass = new JTextField();
        String[] shifts = {"Morning", "Evening", "Night"};
        JComboBox<String> shiftBox = new JComboBox<>(shifts);

        JButton add = new JButton("ADD"); styleButton(add, successColor);
        JButton del = new JButton("DELETE"); styleButton(del, dangerColor);

        form.add(new JLabel("Name:")); form.add(n);
        form.add(new JLabel("Pass:")); form.add(pass);
        form.add(new JLabel("Shift:")); form.add(shiftBox);
        form.add(add); form.add(del);
        f.add(form, BorderLayout.SOUTH);

        // 3. Add Logic
        add.addActionListener(e -> {
            try {
                db.addPharmacist(n.getText(), pass.getText(), shiftBox.getSelectedItem().toString());
                // Refresh Table
                tbl.setModel(db.getTableData("SELECT PharmacistID, P_Name, ShiftTime FROM PHARMACIST", cols));
                JOptionPane.showMessageDialog(f, "Pharmacist Added!");
                n.setText(""); pass.setText(""); // Clear fields
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(f, "Error adding: " + ex.getMessage());
            }
        });

        // --- FIX STARTS HERE ---
        del.addActionListener(e -> {
            // Step 1: Check if a row is actually selected
            int row = tbl.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(f, "Please select a Pharmacist to delete first!");
                return;
            }

            // Step 2: Get the ID from the selected row (Column 0)
            // We cast to Integer because the ID in the database is a number
            int id = Integer.parseInt(tbl.getValueAt(row, 0).toString());

            // Step 3: Delete from Database
            try {
                // Table Name: "PHARMACIST", ID Column: "PharmacistID"
                db.deleteRecord("PHARMACIST", "PharmacistID", id);

                // Step 4: Refresh the table data
                tbl.setModel(db.getTableData("SELECT PharmacistID, P_Name, ShiftTime FROM PHARMACIST", cols));
                JOptionPane.showMessageDialog(f, "Pharmacist Deleted Successfully.");
            } catch (Exception ex) {
                // If it fails (e.g., Pharmacist has sold items and cannot be deleted), show why
                JOptionPane.showMessageDialog(f, "Error Deleting: " + ex.getMessage());
            }
        });
        // --- FIX ENDS HERE ---

        f.setVisible(true);
    }

    private void openSupplierFrame() {
        JFrame f = new JFrame("Supplier Management"); f.setSize(750, 550); f.setLayout(new BorderLayout());
        String[] cols = {"ID", "Company", "Phone", "City"};
        JTable tbl = new JTable(db.getTableData("SELECT * FROM SUPPLIERS", cols));
        f.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(2, 4, 10, 10));
        JTextField n = new JTextField(); JTextField ph = new JTextField(); JTextField city = new JTextField();
        JButton add = new JButton("ADD"); styleButton(add, successColor);
        JButton del = new JButton("DELETE"); styleButton(del, dangerColor);

        form.add(new JLabel("Company:")); form.add(n); form.add(new JLabel("Phone:")); form.add(ph);
        form.add(new JLabel("City:")); form.add(city); form.add(add); form.add(del);
        f.add(form, BorderLayout.SOUTH);

        add.addActionListener(e -> {
            try { db.addSupplier(n.getText(), ph.getText(), city.getText());
                tbl.setModel(db.getTableData("SELECT * FROM SUPPLIERS", cols)); } catch (Exception ex) {}
        });
        f.setVisible(true);
    }
    private void openAdminFrame() {
        JFrame f = new JFrame("Admin Management");
        f.setSize(750, 550);
        f.setLayout(new BorderLayout());
        f.setLocationRelativeTo(null);

        // 1. Setup Table
        String[] cols = {"ID", "Name", "Last Login"};
        // Load data from ADMIN table
        JTable tbl = new JTable(db.getTableData("SELECT AdminID, A_Name, LastLogin FROM ADMIN", cols));
        f.add(new JScrollPane(tbl), BorderLayout.CENTER);

        // 2. Setup Form
        JPanel form = new JPanel(new GridLayout(2, 3, 10, 10));
        JTextField n = new JTextField();
        JTextField pass = new JTextField();

        JButton add = new JButton("ADD ADMIN"); styleButton(add, successColor);
        JButton del = new JButton("DELETE SELECTED"); styleButton(del, dangerColor);

        form.add(new JLabel("Username:")); form.add(n);
        form.add(new JLabel("Password:")); form.add(pass);
        form.add(add); form.add(del);
        f.add(form, BorderLayout.SOUTH);

        // 3. Add Logic
        add.addActionListener(e -> {
            try {
                // Ensure you have addAdmin in DatabaseHandler (I will provide it below if missing)
                db.addAdmin(n.getText(), pass.getText());
                tbl.setModel(db.getTableData("SELECT AdminID, A_Name, LastLogin FROM ADMIN", cols));
                JOptionPane.showMessageDialog(f, "Admin Added!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(f, "Error: " + ex.getMessage());
            }
        });

        del.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(f, "Please select an admin to delete.");
                return;
            }

            int id = Integer.parseInt(tbl.getValueAt(row, 0).toString());

            // Prevent deleting the main Admin (ID 1)
            if (id == 1) {
                JOptionPane.showMessageDialog(f, "You cannot delete the Super Admin (ID 1)!");
                return;
            }

            try {
                db.deleteRecord("ADMIN", "AdminID", id);
                tbl.setModel(db.getTableData("SELECT AdminID, A_Name, LastLogin FROM ADMIN", cols));
                JOptionPane.showMessageDialog(f, "Admin Deleted.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(f, "Delete Failed: " + ex.getMessage());
            }
        });

        f.setVisible(true);
    }


    private void styleButton(JButton b, Color color) {
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setFocusPainted(false);
    }

    // PASTE THIS AT THE VERY BOTTOM OF PharmacyGUI.java
    class BackgroundPanel extends JPanel {
        private Image img;

        public BackgroundPanel(String imagePath, LayoutManager layout) {
            super(layout);
            // Load the image
            this.img = new ImageIcon(imagePath).getImage();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            // Draw the image to fill the entire panel
            if (img != null) {
                g.drawImage(img, 0, 0, getWidth(), getHeight(), this);
            }
        }
    }
}