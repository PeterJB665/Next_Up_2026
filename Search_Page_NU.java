import java.awt.*;
import java.awt.event.*;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class Search_Page_NU {
    private String currentUserEmail;

    public Search_Page_NU() {
        this(null);
    }

    public Search_Page_NU(String userEmail) {
        this.currentUserEmail = userEmail;

        // Create the main frame
        JFrame searchFrame = new JFrame("Next Up - Search sources");
        searchFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Set up GridBagLayout
        searchFrame.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        // 1. Create Title Label
        JLabel titleLabel = new JLabel("Search Next Up");
        titleLabel.setForeground(Color.BLUE);
        titleLabel.setFont(new Font("Tahoma", Font.BOLD, 18));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        searchFrame.add(titleLabel, gbc);

        // 2. Create Search Bar with Placeholder
        JTextField searchBar = new JTextField(30);
        String placeholderText = "Enter your search term here...";
        Color placeholderColor = new Color(0, 0, 0, 100);
        Color textColor = Color.BLACK;

        searchBar.setText(placeholderText);
        searchBar.setForeground(placeholderColor);

        searchBar.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                if (searchBar.getText().equals(placeholderText)) {
                    searchBar.setText("");
                    searchBar.setForeground(textColor);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (searchBar.getText().isEmpty()) {
                    searchBar.setText(placeholderText);
                    searchBar.setForeground(placeholderColor);
                }
            }
        });

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        searchFrame.add(searchBar, gbc);

        // 3. Create Search Button
        JButton searchButton = new JButton("Search");
        searchButton.setForeground(Color.BLUE);
        searchButton.setFont(new Font("Tahoma", Font.BOLD, 14));

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        searchFrame.add(searchButton, gbc);

        // Allow pressing Enter in the search bar to trigger search
        searchBar.addActionListener(e -> searchButton.doClick());

        // 4. Create Clickable Results List Box
        DefaultListModel<NextUpSearchReturnsDatabaseManager.SearchResult> resultsModel = new DefaultListModel<>();
        JList<NextUpSearchReturnsDatabaseManager.SearchResult> resultsList = new JList<>(resultsModel);
        resultsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsList.setFont(new Font("Tahoma", Font.PLAIN, 13));
        resultsList.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        resultsList.setCellRenderer(new SearchResultRenderer());

        // Status label above/inside results area for messages and counts
        JLabel statusLabel = new JLabel("Enter a search term and click Search. Click any result to open in your browser.");
        statusLabel.setFont(new Font("Tahoma", Font.ITALIC, 12));
        statusLabel.setForeground(Color.DARK_GRAY);

        JPanel resultsContainer = new JPanel(new BorderLayout(0, 6));
        resultsContainer.add(statusLabel, BorderLayout.NORTH);
        resultsContainer.add(new JScrollPane(resultsList), BorderLayout.CENTER);

        // Open clicked result in the user's default browser
        resultsList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int index = resultsList.locationToIndex(e.getPoint());
                    if (index >= 0 && resultsList.getCellBounds(index, index).contains(e.getPoint())) {
                        NextUpSearchReturnsDatabaseManager.SearchResult clicked = resultsModel.getElementAt(index);
                        if (clicked != null) {
                            openInDefaultBrowser(searchFrame, clicked.url);
                        }
                    }
                }
            }
        });

        // Also support opening the selected result with Enter key
        resultsList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    NextUpSearchReturnsDatabaseManager.SearchResult selected = resultsList.getSelectedValue();
                    if (selected != null) {
                        openInDefaultBrowser(searchFrame, selected.url);
                    }
                }
            }
        });

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        searchFrame.add(resultsContainer, gbc);

        // 5. Add Action Listener to Search Button (Calls NextUpSearchFunction off the UI thread)
        searchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String query = searchBar.getText();

                if (query.equals(placeholderText) || query.trim().isEmpty()) {
                    resultsModel.clear();
                    statusLabel.setText("Please enter a valid search term.");
                    return;
                }

                searchButton.setEnabled(false);
                resultsModel.clear();
                statusLabel.setText("Searching for \"" + query.trim() + "\"...");

                new SwingWorker<List<NextUpSearchReturnsDatabaseManager.SearchResult>, Void>() {
                    @Override
                    protected List<NextUpSearchReturnsDatabaseManager.SearchResult> doInBackground() {
                        List<NextUpSearchReturnsDatabaseManager.SearchResult> rawResults =
                                NextUpSearchFunction.executeSearch(query);

                        List<String> blacklistedDomains = (currentUserEmail != null && !currentUserEmail.trim().isEmpty())
                                ? NextUpProfilesDatabaseManager.getUserBlacklistedSites(currentUserEmail)
                                : new ArrayList<>();

                        if (blacklistedDomains.isEmpty()) {
                            return rawResults;
                        }

                        List<NextUpSearchReturnsDatabaseManager.SearchResult> filteredResults = new ArrayList<>();
                        for (NextUpSearchReturnsDatabaseManager.SearchResult r : rawResults) {
                            if (!isUrlBlacklisted(r.url, blacklistedDomains)) {
                                filteredResults.add(r);
                            }
                        }
                        return filteredResults;
                    }

                    @Override
                    protected void done() {
                        try {
                            List<NextUpSearchReturnsDatabaseManager.SearchResult> results = get();
                            resultsModel.clear();
                            if (results.isEmpty()) {
                                statusLabel.setText("No results found for: " + query.trim()
                                        + " — Try 'Refresh Feeds' or check blacklisted sites in Profile.");
                            } else {
                                statusLabel.setText("Found " + results.size()
                                        + " result(s) — click an item to open in browser:");
                                for (NextUpSearchReturnsDatabaseManager.SearchResult r : results) {
                                    resultsModel.addElement(r);
                                }
                                resultsList.ensureIndexIsVisible(0);
                            }
                        } catch (Exception ex) {
                            statusLabel.setText("Error retrieving search results: " + ex.getMessage());
                        } finally {
                            searchButton.setEnabled(true);
                        }
                    }
                }.execute();
            }
        });

        // 6. Add "Back" button and "Refresh Feeds" button
        JButton backButton = new JButton("Back");
        backButton.setForeground(Color.RED);
        backButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new NextUpHome(currentUserEmail);
                searchFrame.dispose();
            }
        });
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.WEST;
        searchFrame.add(backButton, gbc);

        JButton refreshButton = new JButton("Refresh Feeds");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshButton.setEnabled(false);
                searchButton.setEnabled(false);
                resultsModel.clear();
                statusLabel.setText("Crawling RSS feeds and updating database... Please wait.");

                new SwingWorker<Integer, Void>() {
                    @Override
                    protected Integer doInBackground() {
                        return NextUpSearchFunction.refreshAllFeeds();
                    }

                    @Override
                    protected void done() {
                        try {
                            int added = get();
                            statusLabel.setText("Feed refresh complete. " + added
                                    + " new article(s) added to the database. Enter a search term above to query them.");
                        } catch (Exception ex) {
                            statusLabel.setText("Error refreshing feeds: " + ex.getMessage());
                        } finally {
                            refreshButton.setEnabled(true);
                            searchButton.setEnabled(true);
                        }
                    }
                }.execute();
            }
        });
        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.EAST;
        searchFrame.add(refreshButton, gbc);

        searchFrame.setSize(800, 500);
        searchFrame.setLocationRelativeTo(null);
        searchFrame.setVisible(true);
    }

    private static void openInDefaultBrowser(Component parent, String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            JOptionPane.showMessageDialog(parent, "This result does not have a valid URL.");
            return;
        }

        String formattedUrl = rawUrl.trim();
        if (!formattedUrl.startsWith("http://") && !formattedUrl.startsWith("https://")) {
            formattedUrl = "https://" + formattedUrl;
        }

        final String targetUrl = formattedUrl;
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                URI uri = new URI(targetUrl);
                new SwingWorker<Void, Void>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        Desktop.getDesktop().browse(uri);
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(parent, "Couldn't open link:\n" + targetUrl);
                        }
                    }
                }.execute();
            } else {
                JOptionPane.showMessageDialog(parent, "Opening links is not supported on this system:\n" + targetUrl);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Invalid URL:\n" + targetUrl);
        }
    }

    private static class SearchResultRenderer extends JPanel implements ListCellRenderer<NextUpSearchReturnsDatabaseManager.SearchResult> {
        private final JLabel titleLabel = new JLabel();
        private final JLabel metaLabel = new JLabel();

        public SearchResultRenderer() {
            setLayout(new BorderLayout(0, 2));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(225, 228, 232)),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));
            titleLabel.setFont(new Font("Tahoma", Font.BOLD, 13));
            metaLabel.setFont(new Font("Tahoma", Font.PLAIN, 11));
            add(titleLabel, BorderLayout.NORTH);
            add(metaLabel, BorderLayout.SOUTH);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends NextUpSearchReturnsDatabaseManager.SearchResult> list,
                NextUpSearchReturnsDatabaseManager.SearchResult value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {

            String safeTitle = escapeHtml(value.title);
            String safeTopic = escapeHtml(value.topic);
            String safeDate = escapeHtml(value.datePublished);
            String safeUrl = escapeHtml(value.url);

            titleLabel.setText("<html><u>" + safeTitle + "</u></html>");
            metaLabel.setText("[" + safeTopic + "]  •  " + safeDate + "  •  " + safeUrl);

            if (isSelected) {
                setBackground(new Color(220, 235, 252));
                titleLabel.setForeground(new Color(10, 70, 160));
                metaLabel.setForeground(new Color(40, 55, 75));
            } else {
                setBackground(index % 2 == 0 ? Color.WHITE : new Color(249, 250, 252));
                titleLabel.setForeground(new Color(20, 90, 190));
                metaLabel.setForeground(Color.GRAY);
            }

            return this;
        }

        private static String escapeHtml(String text) {
            if (text == null) {
                return "";
            }
            return text.replace("&", "&amp;")
                       .replace("<", "&lt;")
                       .replace(">", "&gt;");
        }
    }

    private static boolean isUrlBlacklisted(String url, List<String> blacklistedDomains) {
        if (url == null) {
            return false;
        }
        String lowerUrl = url.toLowerCase();
        for (String domain : blacklistedDomains) {
            if (lowerUrl.contains(domain.toLowerCase().trim())) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Search_Page_NU());
    }
}