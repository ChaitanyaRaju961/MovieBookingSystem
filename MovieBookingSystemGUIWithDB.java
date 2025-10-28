import java.awt.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

public class MovieBookingSystemGUIWithDB {
    private static Connection con;
    private static int userId;
    private static String userPhone;

    public static void main(String[] args) {
        try {
            // Load MySQL Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Connect to DB
            con = DriverManager.getConnection("jdbc:mysql://localhost:3306/MovieBookingDB", "root", "chaitu1234"); // Replace with your DB username/password
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Database connection failed!");
            System.exit(0);
        }

        SwingUtilities.invokeLater(() -> showLoginScreen());
    }

    private static void showLoginScreen() {
        JFrame frame = new JFrame("Movie Booking System");
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH); // Full screen
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel phoneLabel = new JLabel("Enter Phone Number:");
        JTextField phoneField = new JTextField(20);
        JButton submitBtn = new JButton("Submit");

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(phoneLabel, gbc);
        gbc.gridx = 1;
        panel.add(phoneField, gbc);
        gbc.gridx = 1;
        gbc.gridy = 1;
        panel.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String phone = phoneField.getText().trim();
            if(phone.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Please enter phone number.");
                return;
            }
            try {
                PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE phone=?");
                ps.setString(1, phone);
                ResultSet rs = ps.executeQuery();
                if(rs.next()) {
                    userId = rs.getInt("id");
                    userPhone = phone;
                    JOptionPane.showMessageDialog(frame, "Login Successful!");
                    frame.dispose();
                    showMainMenu();
                } else {
                    String name = JOptionPane.showInputDialog(frame, "Phone not found! Enter your name to register:");
                    if(name != null && !name.isEmpty()) {
                        PreparedStatement insert = con.prepareStatement("INSERT INTO users (phone, name) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
                        insert.setString(1, phone);
                        insert.setString(2, name);
                        insert.executeUpdate();
                        ResultSet keys = insert.getGeneratedKeys();
                        if(keys.next()) userId = keys.getInt(1);
                        userPhone = phone;
                        JOptionPane.showMessageDialog(frame, "Registration Successful!");
                        frame.dispose();
                        showMainMenu();
                    }
                }
            } catch(Exception ex) {
                ex.printStackTrace();
            }
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    private static void showMainMenu() {
        JFrame frame = new JFrame("Movie Booking - Main Menu");
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(3,1,10,10));
        JButton bookTicketBtn = new JButton("Book New Ticket");
        JButton viewTicketsBtn = new JButton("View My Tickets");
        JButton logoutBtn = new JButton("Logout");

        bookTicketBtn.setFont(new Font("Arial", Font.BOLD, 30));
        viewTicketsBtn.setFont(new Font("Arial", Font.BOLD, 30));
        logoutBtn.setFont(new Font("Arial", Font.BOLD, 30));

        panel.add(bookTicketBtn);
        panel.add(viewTicketsBtn);
        panel.add(logoutBtn);

        bookTicketBtn.addActionListener(e -> {
            frame.dispose();
            showMovieBookingScreen();
        });

        viewTicketsBtn.addActionListener(e -> {
            showBookingHistory();
        });

        logoutBtn.addActionListener(e -> {
            userId = 0;
            userPhone = null;
            frame.dispose();
            showLoginScreen();
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    private static void showMovieBookingScreen() {
        JFrame frame = new JFrame("Book Ticket");
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10,10,10,10);

        JLabel movieLabel = new JLabel("Select Movie:");
        JComboBox<String> movieBox = new JComboBox<>();
        JButton bookBtn = new JButton("Book Ticket");
        JButton backBtn = new JButton("Back to Menu");

        try {
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT name FROM movies");
            while(rs.next()) {
                movieBox.addItem(rs.getString("name"));
            }
        } catch(Exception e) {
            e.printStackTrace();
        }

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(movieLabel, gbc);
        gbc.gridx = 1;
        panel.add(movieBox, gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        panel.add(bookBtn, gbc);
        gbc.gridy = 2;
        panel.add(backBtn, gbc);

        bookBtn.addActionListener(e -> {
            String selectedMovie = (String) movieBox.getSelectedItem();
            if(selectedMovie != null) {
                try {
                    PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO bookings (user_id, movie_name, booking_time) VALUES (?, ?, ?)"
                    );
                    ps.setInt(1, userId);
                    ps.setString(2, selectedMovie);
                    ps.setString(3, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(frame, "Ticket booked for: " + selectedMovie);
                } catch(Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        backBtn.addActionListener(e -> {
            frame.dispose();
            showMainMenu();
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    private static void showBookingHistory() {
        JFrame frame = new JFrame("My Bookings");
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTextArea textArea = new JTextArea();
        textArea.setFont(new Font("Arial", Font.PLAIN, 20));

        try {
            PreparedStatement ps = con.prepareStatement("SELECT movie_name, booking_time FROM bookings WHERE user_id=?");
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder("Your Bookings:\n\n");
            while(rs.next()) {
                sb.append("Movie: ").append(rs.getString("movie_name"))
                  .append(" | Time: ").append(rs.getString("booking_time")).append("\n");
            }
            textArea.setText(sb.toString());
        } catch(Exception e) {
            e.printStackTrace();
        }

        JScrollPane scrollPane = new JScrollPane(textArea);
        frame.add(scrollPane);
        frame.setVisible(true);
    }
}
