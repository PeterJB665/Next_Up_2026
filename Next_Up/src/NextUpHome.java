import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.net.URI;
import java.util.List;
import javax.swing.*;

public class NextUpHome {
    JFrame profile_border;
    private JPanel buttonspanel;
    private List<String> selectedCategories = new ArrayList<>();
    private String currentUserEmail;
    private JPanel feed_panel;
    private JButton refresh_button;

    public NextUpHome() {
        this(null);
    }

    public NextUpHome(String userEmail) {
        this.currentUserEmail = userEmail;

        profile_border = new JFrame("NextUp - Homepage");
        profile_border.setSize(800, 800);
        profile_border.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        profile_border.setLocationRelativeTo(null);

        // Set up JPanel to hold the homepage textbox and the feed area
        JPanel textandfeedholderpanel = new JPanel(new BorderLayout());
        textandfeedholderpanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Set up JPanel for textboxes
        JPanel textboxespanel = new JPanel();
        textboxespanel.setLayout(new BoxLayout(textboxespanel, BoxLayout.Y_AXIS));
        textboxespanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Set up JPanel belonging to category buttons
        buttonspanel = new JPanel(new FlowLayout(FlowLayout.CENTER));

        // Set up homepage textbox
        JLabel homepage_message_textbox = new JLabel("<html><p> Welcome to your homepage - Select a category to view its corresponding products! <p><html>");
        textboxespanel.add(homepage_message_textbox);
        homepage_message_textbox.setForeground(Color.BLUE);
        homepage_message_textbox.setFont(new Font("Tahoma", Font.BOLD, 18));

        // Add homepage message to the text and feed holder panel
        textandfeedholderpanel.add(textboxespanel, BorderLayout.NORTH);

        // Log-out button
        JButton logout_button = new JButton("Log out");
        logout_button.setForeground(Color.RED);
        logout_button.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout_button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(logout_button, "You have been logged out successfully!");
                new NextUp();
                profile_border.dispose();
            }
        });

        // Set up settings and logout holder panel (Left side of header)
        JPanel settingsandlogout_panel = new JPanel();
        settingsandlogout_panel.setLayout(new BoxLayout(settingsandlogout_panel, BoxLayout.Y_AXIS));

        // Add search button to homepage
        JButton search_button = new JButton("Search");
        search_button.setAlignmentX(Component.LEFT_ALIGNMENT);
        search_button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new Search_Page_NU(currentUserEmail);
                profile_border.dispose();
            }
        });

        // Add elements to the left side of the top panel
        settingsandlogout_panel.add(search_button);
        settingsandlogout_panel.add(logout_button);

        // Profile Button in Top-Right Corner
        JButton profile_button = new JButton("Profile");
        profile_button.setForeground(Color.BLUE);
        profile_button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                profile_border.setVisible(false);
                new NextUp_Profile_Page(NextUpHome.this);
            }
        });

        // Refresh Button in Top-Right Corner
        refresh_button = new JButton("Refresh");
        refresh_button.addActionListener(e -> loadHomepageFeed(true));
        JPanel topRightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topRightPanel.add(refresh_button);
        topRightPanel.add(profile_button);

        // Combine left controls and top-right Profile button into a single header panel
        JPanel topHeaderPanel = new JPanel(new BorderLayout());
        topHeaderPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        topHeaderPanel.add(settingsandlogout_panel, BorderLayout.WEST);
        topHeaderPanel.add(topRightPanel, BorderLayout.EAST);

        // Set up feed panel (2 rows x 3 columns for the 6 verticals)
        feed_panel = new JPanel(new GridLayout(2, 3, 12, 12));
        feed_panel.setBackground(new Color(235, 238, 242));
        feed_panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        textandfeedholderpanel.add(feed_panel, BorderLayout.CENTER);

        // Set up positions for panels on the frame
        profile_border.add(topHeaderPanel, BorderLayout.NORTH);
        profile_border.add(textandfeedholderpanel, BorderLayout.CENTER);
        profile_border.add(buttonspanel, BorderLayout.SOUTH);

        // Load saved categories for the logged-in user
        if (currentUserEmail != null && !currentUserEmail.trim().isEmpty()) {
            List<String> saved = NextUpUsersDatabaseManager.getUserSelectedCategories(currentUserEmail);
            renderCategoryButtons(saved);
        }

        profile_border.setVisible(true);
        loadHomepageFeed(false);
    }

    public String getCurrentUserEmail() {
        return currentUserEmail;
    }

    // Returns a copy of currently selected categories so the Profile page can sync checkboxes
    public List<String> getSelectedCategories() {
        return new ArrayList<>(selectedCategories);
    }

    // Updates bottom category buttons and persists selections to the current user's account
    public void updateSelectedCategories(List<String> newSelections) {
        renderCategoryButtons(newSelections);

        if (currentUserEmail != null && !currentUserEmail.trim().isEmpty()) {
            NextUpUsersDatabaseManager.saveUserSelectedCategories(currentUserEmail, this.selectedCategories);
        }
    }

    private void renderCategoryButtons(List<String> selections) {
        this.selectedCategories = (selections != null)
                ? new ArrayList<>(selections)
                : new ArrayList<>();

        buttonspanel.removeAll();
        for (String item : this.selectedCategories) {
            JButton categoryButton = new JButton(item);
            buttonspanel.add(categoryButton);
        }

        buttonspanel.revalidate();
        buttonspanel.repaint();
    }

    // Loads 6 vertical cards off the UI thread (crawls feeds first if forceRefresh is true)
    private void loadHomepageFeed(boolean forceRefresh) {
        refresh_button.setEnabled(false);
        feed_panel.removeAll();
        feed_panel.setLayout(new BorderLayout());
        JLabel loadingLabel = new JLabel(
                forceRefresh ? "Refreshing RSS/Atom feeds... Please wait." : "Loading homepage feed...",
                SwingConstants.CENTER
        );
        loadingLabel.setFont(new Font("Tahoma", Font.BOLD, 14));
        feed_panel.add(loadingLabel, BorderLayout.CENTER);
        feed_panel.revalidate();
        feed_panel.repaint();

        new SwingWorker<List<NextUpSearchReturnsDatabaseManager.SearchResult>, Void>() {
            @Override
            protected List<NextUpSearchReturnsDatabaseManager.SearchResult> doInBackground() {
                return NextUpSearchFunction.getHomepageFeed(currentUserEmail, forceRefresh);
            }

            @Override
            protected void done() {
                try {
                    List<NextUpSearchReturnsDatabaseManager.SearchResult> results = get();
                    feed_panel.removeAll();

                    if (results.isEmpty()) {
                        feed_panel.setLayout(new BorderLayout());
                        feed_panel.add(new JLabel("No articles available. Click Refresh to pull feeds.", SwingConstants.CENTER), BorderLayout.CENTER);
                    } else {
                        feed_panel.setLayout(new GridLayout(2, 3, 12, 12));
                        for (NextUpSearchReturnsDatabaseManager.SearchResult r : results) {
                            feed_panel.add(createArticleCard(r));
                        }
                    }
                } catch (Exception ex) {
                    feed_panel.removeAll();
                    feed_panel.setLayout(new BorderLayout());
                    feed_panel.add(new JLabel("Error loading feed: " + ex.getMessage(), SwingConstants.CENTER), BorderLayout.CENTER);
                } finally {
                    feed_panel.revalidate();
                    feed_panel.repaint();
                    refresh_button.setEnabled(true);
                }
            }
        }.execute();
    }

    // Builds a single styled visual card with category badge, title, date, and clickable link
    private JPanel createArticleCard(NextUpSearchReturnsDatabaseManager.SearchResult result) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 212), 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        // Top color-coded vertical badge
        JLabel topicLabel = new JLabel(result.topic.toUpperCase());
        topicLabel.setOpaque(true);
        topicLabel.setBackground(getColorForTopic(result.topic));
        topicLabel.setForeground(Color.WHITE);
        topicLabel.setFont(new Font("Tahoma", Font.BOLD, 11));
        topicLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        card.add(topicLabel, BorderLayout.NORTH);

        // Center wrapped title
        JLabel titleLabel = new JLabel("<html><body style='width: 170px;'>" + result.title + "</body></html>");
        titleLabel.setFont(new Font("Tahoma", Font.BOLD, 13));
        titleLabel.setVerticalAlignment(SwingConstants.TOP);
        card.add(titleLabel, BorderLayout.CENTER);

        // Bottom date + clickable link
        JPanel footer = new JPanel(new BorderLayout(0, 4));
        footer.setBackground(Color.WHITE);

        JLabel dateLabel = new JLabel(result.datePublished);
        dateLabel.setFont(new Font("Tahoma", Font.PLAIN, 10));
        dateLabel.setForeground(Color.GRAY);

        JLabel linkLabel = new JLabel("<html><a href=''>Read Article &rarr;</a></html>");
        linkLabel.setFont(new Font("Tahoma", Font.BOLD, 12));
        linkLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        linkLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        Desktop.getDesktop().browse(new URI(result.url));
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(profile_border, "Could not open link:\n" + result.url);
                }
            }
        });

        footer.add(dateLabel, BorderLayout.NORTH);
        footer.add(linkLabel, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private Color getColorForTopic(String topic) {
        switch (topic) {
            case "TV Shows":        return new Color(41, 128, 185);
            case "Movies":          return new Color(192, 57, 43);
            case "Video Games":     return new Color(39, 174, 96);
            case "Music":           return new Color(142, 68, 173);
            case "eSports":         return new Color(211, 84, 0);
            case "Tabletop Gaming": return new Color(44, 62, 80);
            default:                return Color.DARK_GRAY;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new NextUpHome());
    }
}
