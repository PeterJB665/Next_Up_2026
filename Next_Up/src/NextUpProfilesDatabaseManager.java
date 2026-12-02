import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NextUpProfilesDatabaseManager {
    private static final String URL = "jdbc:sqlite:nextup2026profiles.db";

    public static final List<String> DEFAULT_CATEGORIES = Arrays.asList(
            "Video Games",
            "TV Shows",
            "Movies",
            "Music",
            "eSports",
            "Tabletop Gaming"
    );

    public static void initializeDatabase() {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS Profiles ("
                + "UserID INTEGER PRIMARY KEY, "
                + "SelectedCategories TEXT DEFAULT '', "
                + "BlacklistedSites TEXT DEFAULT ''"
                + ");";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);
        } catch (SQLException e) {
            System.out.println("Error initializing Profiles database: " + e.getMessage());
        }
    }

    // Ensures a profile record exists with all 6 default categories selected
    public static boolean createProfileIfNotExists(int userId) {
        if (userId <= 0) {
            return false;
        }
        initializeDatabase();
        String defaultSerialized = String.join("|", DEFAULT_CATEGORIES);
        String insertSQL = "INSERT OR IGNORE INTO Profiles(UserID, SelectedCategories, BlacklistedSites) VALUES(?, ?, '')";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, defaultSerialized);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Error creating profile row: " + e.getMessage());
            return false;
        }
    }

    // --- Selected Categories (by UserID) ---

    public static boolean saveUserSelectedCategories(int userId, List<String> categories) {
        if (userId <= 0) {
            return false;
        }
        createProfileIfNotExists(userId);

        String serialized = (categories == null || categories.isEmpty())
                ? ""
                : String.join("|", categories);

        String updateSQL = "UPDATE Profiles SET SelectedCategories = ? WHERE UserID = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(updateSQL)) {
            pstmt.setString(1, serialized);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error saving profile categories: " + e.getMessage());
            return false;
        }
    }

    public static List<String> getUserSelectedCategories(int userId) {
        List<String> resultCategories = new ArrayList<>();
        if (userId <= 0) {
            return new ArrayList<>(DEFAULT_CATEGORIES);
        }
        createProfileIfNotExists(userId);

        String querySQL = "SELECT SelectedCategories FROM Profiles WHERE UserID = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String raw = rs.getString("SelectedCategories");
                    if (raw != null && !raw.trim().isEmpty()) {
                        for (String part : raw.split("\\|")) {
                            String trimmed = part.trim();
                            if (!trimmed.isEmpty()) {
                                resultCategories.add(trimmed);
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Error loading profile categories: " + e.getMessage());
        }
        return resultCategories;
    }

    // --- Blacklisted Sites (by UserID) ---

    public static boolean saveUserBlacklistedSites(int userId, List<String> domains) {
        if (userId <= 0) {
            return false;
        }
        createProfileIfNotExists(userId);

        String serialized = (domains == null || domains.isEmpty())
                ? ""
                : String.join("|", domains);

        String updateSQL = "UPDATE Profiles SET BlacklistedSites = ? WHERE UserID = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(updateSQL)) {
            pstmt.setString(1, serialized);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error saving profile blacklisted sites: " + e.getMessage());
            return false;
        }
    }

    public static List<String> getUserBlacklistedSites(int userId) {
        List<String> resultDomains = new ArrayList<>();
        if (userId <= 0) {
            return resultDomains;
        }
        createProfileIfNotExists(userId);

        String querySQL = "SELECT BlacklistedSites FROM Profiles WHERE UserID = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String raw = rs.getString("BlacklistedSites");
                    if (raw != null && !raw.trim().isEmpty()) {
                        for (String part : raw.split("\\|")) {
                            String trimmed = part.trim();
                            if (!trimmed.isEmpty()) {
                                resultDomains.add(trimmed);
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Error loading profile blacklisted sites: " + e.getMessage());
        }
        return resultDomains;
    }

    // --- Convenience Overloads (resolve Email -> UserID via NextUpUsersDatabaseManager) ---

    public static boolean saveUserSelectedCategories(String email, List<String> categories) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return saveUserSelectedCategories(userId, categories);
    }

    public static List<String> getUserSelectedCategories(String email) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return getUserSelectedCategories(userId);
    }

    public static boolean saveUserBlacklistedSites(String email, List<String> domains) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return saveUserBlacklistedSites(userId, domains);
    }

    public static List<String> getUserBlacklistedSites(String email) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return getUserBlacklistedSites(userId);
    }

    public static void main(String[] args) {
        initializeDatabase();
    }
}