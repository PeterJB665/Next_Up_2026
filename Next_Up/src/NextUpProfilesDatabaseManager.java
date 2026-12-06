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

    // Data carrier class to cleanly pass custom feed records between the database, crawler, and UI
    public static class CustomFeed {
        public final int feedId;
        public final String category;
        public final String sourceType;
        public final String feedUrl;

        public CustomFeed(int feedId, String category, String sourceType, String feedUrl) {
            this.feedId = feedId;
            this.category = category;
            this.sourceType = sourceType;
            this.feedUrl = feedUrl;
        }

        @Override
        public String toString() {
            return String.format("[%s | %s] %s", category, sourceType, feedUrl);
        }
    }

    // Initializes the database and creates the necessary tables if they do not already exist
    public static void initializeDatabase() {
        String createProfilesTableSQL = "CREATE TABLE IF NOT EXISTS Profiles ("
                + "UserID INTEGER PRIMARY KEY, "
                + "SelectedCategories TEXT DEFAULT '', "
                + "BlacklistedSites TEXT DEFAULT ''"
                + ");";

        // Stores user-added RSS/Atom and social media feeds linked by UserID
        String createCustomFeedsTableSQL = "CREATE TABLE IF NOT EXISTS UserCustomFeeds ("
                + "FeedID INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "UserID INTEGER NOT NULL, "
                + "Category TEXT NOT NULL, "
                + "SourceType TEXT NOT NULL DEFAULT 'RSS/Atom', "
                + "FeedURL TEXT NOT NULL, "
                + "UNIQUE(UserID, FeedURL)"
                + ");";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(createProfilesTableSQL);
            stmt.execute(createCustomFeedsTableSQL);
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
    // --- Custom Feeds (by UserID) ---

    // Adds a custom RSS/Atom or social media feed to a user's profile; ignores duplicate URLs for the same user
    public static boolean addCustomFeed(int userId, String category, String sourceType, String feedUrl) {
        if (userId <= 0 || category == null || category.trim().isEmpty()
                || feedUrl == null || feedUrl.trim().isEmpty()) {
            return false;
        }
        createProfileIfNotExists(userId);

        String type = (sourceType == null || sourceType.trim().isEmpty()) ? "RSS/Atom" : sourceType.trim();
        String insertSQL = "INSERT OR IGNORE INTO UserCustomFeeds(UserID, Category, SourceType, FeedURL) VALUES(?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, category.trim());
            pstmt.setString(3, type);
            pstmt.setString(4, feedUrl.trim());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error adding custom feed: " + e.getMessage());
            return false;
        }
    }

    // Retrieves all custom feeds saved to a specific user's profile
    public static List<CustomFeed> getUserCustomFeeds(int userId) {
        List<CustomFeed> feeds = new ArrayList<>();
        if (userId <= 0) {
            return feeds;
        }
        initializeDatabase();

        String querySQL = "SELECT FeedID, Category, SourceType, FeedURL FROM UserCustomFeeds WHERE UserID = ? ORDER BY FeedID ASC";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(querySQL)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    feeds.add(new CustomFeed(
                            rs.getInt("FeedID"),
                            rs.getString("Category"),
                            rs.getString("SourceType"),
                            rs.getString("FeedURL")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("Error loading custom feeds: " + e.getMessage());
        }
        return feeds;
    }

    // Removes a single custom feed from a user's profile by its URL
    public static boolean removeCustomFeed(int userId, String feedUrl) {
        if (userId <= 0 || feedUrl == null || feedUrl.trim().isEmpty()) {
            return false;
        }
        initializeDatabase();

        String deleteSQL = "DELETE FROM UserCustomFeeds WHERE UserID = ? AND FeedURL = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(deleteSQL)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, feedUrl.trim());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error removing custom feed: " + e.getMessage());
            return false;
        }
    }

    // Convenience overloads that resolve Email -> UserID automatically
    public static boolean addCustomFeed(String email, String category, String sourceType, String feedUrl) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return addCustomFeed(userId, category, sourceType, feedUrl);
    }

    public static List<CustomFeed> getUserCustomFeeds(String email) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return getUserCustomFeeds(userId);
    }

    public static boolean removeCustomFeed(String email, String feedUrl) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return removeCustomFeed(userId, feedUrl);
    }

    public static List<String> getUserBlacklistedSites(String email) {
        int userId = NextUpUsersDatabaseManager.getUserIdByEmail(email);
        return getUserBlacklistedSites(userId);
    }

    // Standalone test harness to verify UserCustomFeeds table creation, insertion, and retrieval
    public static void main(String[] args) {
        initializeDatabase();

        int testUserId = 1; // Matches the first registered user in nextup2026users.db
        String category = "Tabletop Gaming";
        String sourceType = "BlueSky";
        String feedUrl = "https://bsky.app/profile/dndbeyond.com/rss";

        // Attempt to insert the custom feed into nextup2026profiles.db
        boolean added = addCustomFeed(testUserId, category, sourceType, feedUrl);
        System.out.println("Feed added (false if it already existed): " + added);

        // Query the database back and print all saved custom feeds for this user
        List<CustomFeed> savedFeeds = getUserCustomFeeds(testUserId);
        System.out.println("Total custom feeds for UserID " + testUserId + ": " + savedFeeds.size());
        for (CustomFeed feed : savedFeeds) {
            System.out.println(" -> " + feed);
        }
    }
}