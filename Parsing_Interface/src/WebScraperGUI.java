import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class WebScraperGUI extends JFrame {

    private final JTextField urlField;
    private final JButton scrapeButton;
    private final JButton saveButton;
    private final JTextArea resultsArea;
    private List<Map<String, String>> scrapedData;

    public WebScraperGUI() {
        super("E-commerce Web Scraper");

        // --- Basic Window Setup ---
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null); // Center the window

        // --- Set a modern Look and Feel ---
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // --- UI Components ---
        urlField = new JTextField("http://example-data-source.com/");
        urlField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        scrapeButton = new JButton("Generate Data");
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
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        topPanel.add(new JLabel("Source:"), BorderLayout.WEST);
        topPanel.add(urlField, BorderLayout.CENTER);
        topPanel.add(scrapeButton, BorderLayout.EAST);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        bottomPanel.add(saveButton);

        // --- Assemble Main Window ---
        Container contentPane = getContentPane();
        contentPane.setLayout(new BorderLayout());
        contentPane.add(topPanel, BorderLayout.NORTH);
        contentPane.add(new JScrollPane(resultsArea), BorderLayout.CENTER);
        contentPane.add(bottomPanel, BorderLayout.SOUTH);

        // --- Action Listeners ---
        scrapeButton.addActionListener(e -> startScraping());
        saveButton.addActionListener(e -> saveDataToCsv());
    }

    /**
     * Initiates the scraping process by executing a SwingWorker.
     */
    private void startScraping() {
        String url = urlField.getText();
        if (url == null || url.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "URL field cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Disable buttons and clear previous results
        scrapeButton.setEnabled(false);
        saveButton.setEnabled(false);
        resultsArea.setText("");
        scrapedData = null;

        // Create and execute the worker thread
        new ScraperWorker(url).execute();
    }

    /**
     * Opens a file chooser dialog and saves the scraped data to a CSV file.
     */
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
                // Write header
                writer.println(String.join(",", scrapedData.get(0).keySet()));
                // Write data rows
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
     * SwingWorker to perform web scraping in a background thread without freezing the GUI.
     */
    private class ScraperWorker extends SwingWorker<List<Map<String, String>>, String> {
        private final String url;

        ScraperWorker(String url) {
            this.url = url;
        }

        @Override
        protected List<Map<String, String>> doInBackground() throws Exception {
            publish("Generating dummy data from " + url + "...");
            List<Map<String, String>> data = new ArrayList<>();

            // --- DUMMY DATA GENERATION ---
            // This block replaces the JSoup web scraping logic.
            String[] titles = {
                    "A Light in the Attic", "Tipping the Velvet", "Soumission",
                    "The Black Maria", "Starving Hearts (Triangular Trade Trilogy, #1)",
                    "Sharp Objects", "Sapiens: A Brief History of Humankind",
                    "The Cuckoo's Calling", "The Grapes of Wrath", "Pride and Prejudice"
            };

            String[] prices = {
                    "£51.77", "£53.74", "£50.10", "£52.15", "£13.99",
                    "£47.82", "£54.23", "£18.50", "£22.98", "£19.99"
            };

            for (int i = 0; i < titles.length; i++) {
                // Using LinkedHashMap to preserve insertion order
                Map<String, String> bookData = new LinkedHashMap<>();
                bookData.put("Title", "\"" + titles[i].replace("\"", "\"\"") + "\"");
                bookData.put("Price", prices[i]);
                bookData.put("Availability", "In stock");
                data.add(bookData);

                publish("Generated: " + titles[i]);
                Thread.sleep(150); // Simulate network latency/work
            }
            return data;
        }

        @Override
        protected void process(List<String> chunks) {
            // This method runs on the Event Dispatch Thread (EDT)
            // so it's safe to update the GUI
            for (String message : chunks) {
                resultsArea.append(message + "\n");
            }
        }

        @Override
        protected void done() {
            try {
                // Get the result of doInBackground
                scrapedData = get();
                if (scrapedData != null && !scrapedData.isEmpty()) {
                    publish("\n--- Data Generation Finished: Found " + scrapedData.size() + " items. ---");
                    saveButton.setEnabled(true);
                } else {
                    publish("\n--- Data Generation Finished: No data was found. ---");
                }
            } catch (InterruptedException | ExecutionException e) {
                String errorMessage = "An error occurred during data generation: " + e.getCause().getMessage();
                publish("\n" + errorMessage);
                JOptionPane.showMessageDialog(WebScraperGUI.this, errorMessage, "Worker Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                // Re-enable the scrape button regardless of outcome
                scrapeButton.setEnabled(true);
            }
        }
    }

    public static void main(String[] args) {
        // Run the GUI on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            new WebScraperGUI().setVisible(true);
        });
    }
}

