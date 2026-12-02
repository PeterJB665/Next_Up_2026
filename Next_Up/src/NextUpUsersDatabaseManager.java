import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import at.favre.lib.crypto.bcrypt.BCrypt;

public class NextUpUsersDatabaseManager {
    private static final String URL = "jdbc:sqlite:nextup2026users.db";

    public static void initializeDatabase() {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS Users ("
                + "UserID INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "EmailAddress TEXT UNIQUE NOT NULL, "
                + "Username TEXT UNIQUE NOT NULL, "
                + "Password TEXT NOT NULL"
                + ");";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);
            System.out.println("Database and Users table initialized successfully.");
        } catch (SQLException e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
    }

    // Looks up the UserID in nextup2026users.db so NextUpProfilesDatabaseManager can link by UserID
    public static int getUserIdByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return -1;
        }
        initializeDatabase();
        String querySQL = "SELECT UserID FROM Users WHERE EmailAddress = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {
            pstmt.setString(1, email.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("UserID");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error retrieving UserID: " + e.getMessage());
        }
        return -1;
    }

    public static boolean registerUser(String email, String username, String plainTextPassword) {
        initializeDatabase();
        String insertSQL = "INSERT INTO Users(EmailAddress, Username, Password) VALUES(?,?,?)";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSQL, Statement.RETURN_GENERATED_KEYS)) {

            String hashedPassword = BCrypt.withDefaults().hashToString(12, plainTextPassword.toCharArray());

            pstmt.setString(1, email.trim());
            pstmt.setString(2, username.trim());
            pstmt.setString(3, hashedPassword);

            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                int newUserId = -1;
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        newUserId = keys.getInt(1);
                    }
                }
                if (newUserId <= 0) {
                    newUserId = getUserIdByEmail(email);
                }
                // Create corresponding profile entry with the exact same UserID
                NextUpProfilesDatabaseManager.createProfileIfNotExists(newUserId);
                return true;
            }
            return false;

        } catch (SQLException e) {
            System.out.println("Registration error (User may already exist): " + e.getMessage());
            return false;
        }
    }

    public static boolean authenticateUser(String email, String plainTextPassword) {
        initializeDatabase();
        String querySQL = "SELECT Password FROM Users WHERE EmailAddress = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {

            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String storedHashedPassword = rs.getString("Password");
                BCrypt.Result result = BCrypt.verifyer().verify(plainTextPassword.toCharArray(), storedHashedPassword);
                return result.verified;
            }
            return false;

        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
            return false;
        }
    }

    public static boolean verify_user_email_username(String email, String username) {
        initializeDatabase();
        String querySQL = "SELECT 1 FROM Users WHERE EmailAddress = ? AND Username = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {

            pstmt.setString(1, email);
            pstmt.setString(2, username);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.out.println("Verification error: " + e.getMessage());
            return false;
        }
    }

    public static boolean resetPasswordWithUsername(String email, String username, String newPlainTextPassword) {
        initializeDatabase();
        String updateSQL = "UPDATE Users SET Password = ? WHERE EmailAddress = ? AND Username = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(updateSQL)) {

            String newHashedPassword = BCrypt.withDefaults().hashToString(12, newPlainTextPassword.toCharArray());

            pstmt.setString(1, newHashedPassword);
            pstmt.setString(2, email);
            pstmt.setString(3, username);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Password reset error: " + e.getMessage());
            return false;
        }
    }

    public static void main(String[] args) {
        initializeDatabase();
    }
}