import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;

/**
 * A Java Swing GUI prototype for a web scraper application, designed as a dashboard.
 * This version uses dummy data to simulate a scraping process with proxies, errors, and skipped records.
 */
public class WebScraperGUI extends JFrame {

    private final JTextField urlField;
    private final JButton scrapeButton;
    private final JButton saveButton;
    private final JTextArea resultsArea;
    private List<Map<String, String>> scrapedData;

    // --- Dashboard Components ---
    private final JLabel recordsExtractedLabel = new JLabel("0");
    private final JLabel recordsSkippedLabel = new JLabel("0");
    private final JLabel errorsLabel = new JLabel("0");
    private final JLabel proxyRotatedLabel = new JLabel("N/A");

    public WebScraperGUI() {
        super("Scraper Dashboard Prototype");

        // --- Basic Window Setup ---
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);

        // --- Set a modern Look and Feel ---
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // --- UI Components ---
        urlField = new JTextField("http://example-data-source.com/");
        urlField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        scrapeButton = new JButton("Start Process");
        scrapeButton.setFont(new Font("SansSerif", Font.BOLD, 12));

        saveButton = new JButton("Save to CSV");
        saveButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        saveButton.setEnabled(false);

        resultsArea = new JTextArea();
        resultsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        resultsArea.setEditable(false);
        resultsArea.setLineWrap(true);
        resultsArea.setWrapStyleWord(true);

        // --- Layout Panels ---
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        topPanel.add(new JLabel("Source:"), BorderLayout.WEST);
        topPanel.add(urlField, BorderLayout.CENTER);
        topPanel.add(scrapeButton, BorderLayout.EAST);

        // --- Dashboard Panel ---
        JPanel dashboardPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        dashboardPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Live Statistics", TitledBorder.LEFT, TitledBorder.TOP));
        dashboardPanel.add(createStatPanel("Records Extracted:", recordsExtractedLabel));
        dashboardPanel.add(createStatPanel("Records Skipped:", recordsSkippedLabel));
        dashboardPanel.add(createStatPanel("Errors Encountered:", errorsLabel));
        dashboardPanel.add(createStatPanel("Current Proxy:", proxyRotatedLabel));

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        bottomPanel.add(saveButton);

        // --- Center Panel for Dashboard and Logs ---
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        centerPanel.add(dashboardPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(resultsArea), BorderLayout.CENTER);

        // --- Assemble Main Window ---
        Container contentPane = getContentPane();
        contentPane.setLayout(new BorderLayout());
        contentPane.add(topPanel, BorderLayout.NORTH);
        contentPane.add(centerPanel, BorderLayout.CENTER);
        contentPane.add(bottomPanel, BorderLayout.SOUTH);

        // --- Action Listeners ---
        scrapeButton.addActionListener(e -> startScraping());
        saveButton.addActionListener(e -> saveDataToCsv());
    }

    private JPanel createStatPanel(String title, JLabel label) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(title), BorderLayout.WEST);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private void startScraping() {
        String url = urlField.getText();
        if (url == null || url.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "URL field cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        resetDashboard();
        new ScraperWorker(url).execute();
    }

    private void resetDashboard() {
        scrapeButton.setEnabled(false);
        saveButton.setEnabled(false);
        resultsArea.setText("");
        scrapedData = null;
        recordsExtractedLabel.setText("0");
        recordsSkippedLabel.setText("0");
        errorsLabel.setText("0");
        proxyRotatedLabel.setText("Initializing...");
    }

    private void saveDataToCsv() {
        if (scrapedData == null || scrapedData.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No data to save.", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Scraped Data");
        fileChooser.setSelectedFile(new File("scraped_books.csv"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();

            try (PrintWriter writer = new PrintWriter(new FileWriter(fileToSave))) {
                writer.println(String.join(",", scrapedData.get(0).keySet()));
                for (Map<String, String> row : scrapedData) {
                    writer.println(String.join(",", row.values()));
                }
                JOptionPane.showMessageDialog(this, "Data successfully saved to:\n" + fileToSave.getAbsolutePath(), "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Error writing to file: " + e.getMessage(), "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Helper class to pass updates from the worker thread to the GUI.
     */
    private static class DashboardUpdate {
        final int extractedCount;
        final int skippedCount;
        final int errorCount;
        final String currentProxy;
        final String logMessage;

        DashboardUpdate(int extracted, int skipped, int errors, String proxy, String log) {
            this.extractedCount = extracted;
            this.skippedCount = skipped;
            this.errorCount = errors;
            this.currentProxy = proxy;
            this.logMessage = log;
        }
    }

    private class ScraperWorker extends SwingWorker<List<Map<String, String>>, DashboardUpdate> {
        private final String url;

        ScraperWorker(String url) {
            this.url = url;
        }

        @Override
        protected List<Map<String, String>> doInBackground() throws Exception {
            publish(new DashboardUpdate(0, 0, 0, "", "Starting process for " + url + "..."));
            List<Map<String, String>> data = new ArrayList<>();

            // --- SIMULATION SETUP ---
            String[] proxies = {"192.168.1.1:8080", "10.0.0.5:3128", "203.0.113.10:8888", "198.51.100.2:80"};
            int proxyIndex = 0;

            String[] titles = {
                    "A Light in the Attic", "Tipping the Velvet", "Soumission", "The Black Maria",
                    "Starving Hearts", "Sharp Objects", "Sapiens: A Brief History", "The Cuckoo's Calling",
                    "The Grapes of Wrath", "Pride and Prejudice", "The Great Gatsby", "Moby Dick"
            };
            String[] prices = {"£51.77", "£53.74", "£50.10", "£52.15", "£13.99", "£47.82", "£54.23", "£18.50", "£22.98", "£19.99", "£25.50", "£21.20"};

            int extracted = 0, skipped = 0, errors = 0;
            Random random = new Random();

            for (int i = 0; i < titles.length; i++) {
                String currentProxy = proxies[proxyIndex];
                String logMessage;

                // Simulate different outcomes
                double outcome = random.nextDouble();
                if (outcome < 0.75) { // 75% chance of success
                    extracted++;
                    Map<String, String> bookData = new LinkedHashMap<>();
                    bookData.put("Title", "\"" + titles[i].replace("\"", "\"\"") + "\"");
                    bookData.put("Price", prices[i]);
                    bookData.put("Availability", "In stock");
                    data.add(bookData);
                    logMessage = "[SUCCESS] Extracted: " + titles[i];
                } else if (outcome < 0.90) { // 15% chance of being skipped
                    skipped++;
                    logMessage = "[SKIPPED] Incomplete data for item: " + titles[i];
                } else { // 10% chance of error
                    errors++;
                    logMessage = "[ERROR] Failed to parse item: " + titles[i];
                }

                publish(new DashboardUpdate(extracted, skipped, errors, currentProxy, logMessage));
                Thread.sleep(300); // Simulate work

                // Rotate proxy every 3 items
                if ((i + 1) % 3 == 0) {
                    proxyIndex = (proxyIndex + 1) % proxies.length;
                }
            }
            return data;
        }

        @Override
        protected void process(List<DashboardUpdate> chunks) {
            for (DashboardUpdate update : chunks) {
                recordsExtractedLabel.setText(String.valueOf(update.extractedCount));
                recordsSkippedLabel.setText(String.valueOf(update.skippedCount));
                errorsLabel.setText(String.valueOf(update.errorCount));
                proxyRotatedLabel.setText(update.currentProxy);
                if (!update.logMessage.isEmpty()) {
                    resultsArea.append(update.logMessage + "\n");
                }
            }
        }

        @Override
        protected void done() {
            try {
                scrapedData = get();
                if (scrapedData != null && !scrapedData.isEmpty()) {
                    resultsArea.append("\n--- Process Finished. " + scrapedData.size() + " records ready to be saved. ---");
                    saveButton.setEnabled(true);
                } else {
                    resultsArea.append("\n--- Process Finished: No data was successfully extracted. ---");
                }
            } catch (InterruptedException | ExecutionException e) {
                String errorMessage = "An error occurred during the process: " + e.getCause().getMessage();
                resultsArea.append("\n" + errorMessage);
                JOptionPane.showMessageDialog(WebScraperGUI.this, errorMessage, "Worker Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                scrapeButton.setEnabled(true);
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WebScraperGUI().setVisible(true));
    }
}