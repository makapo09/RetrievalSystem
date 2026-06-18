/**
 * SearchGUI.java
 *
 * Description: This class makes a window for our search engine.
 * The user can select options from dropdown boxes, type a query,
 * and see the results on the screen.
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
import indexer.retrieval.QueryEvaluator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;

public class SearchGUI {

    private QueryEvaluator evaluator;
    private JFrame frame;
    private JTextField queryField;
    private JComboBox<String> typeBox;
    private JComboBox<String> inputBox;
    private JTextArea resultsArea;

    /**
     * Creates the search window and loads the engine.
     *
     * @param indexPath     path to the index folder.
     * @param stopwordsPath path to the stopwords folder.
     * @throws IOException if the index files cannot be read.
     * @pre  indexPath and stopwordsPath are not null and exist.
     * @post the engine is loaded and the window is ready.
     */
    public SearchGUI(String indexPath, String stopwordsPath) throws IOException {
        evaluator = new QueryEvaluator(indexPath, stopwordsPath);
        buildWindow();
    }

    /**
     * Builds all visual parts of the window (buttons, boxes, text area).
     *
     * @pre  evaluator is created successfully.
     * @post the window is built and visible on the screen.
     */
    private void buildWindow() {
        // Create main window frame
        frame = new JFrame("Information Retrieval System - Medical Search");
        frame.setSize(900, 600);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        // Top panel for choices and user input
        JPanel topPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Dropdown box for medical topic type
        topPanel.add(new JLabel("Topic Type:"));
        typeBox = new JComboBox<>(new String[]{"diagnosis", "test", "treatment"});
        topPanel.add(typeBox);

        // Dropdown box for input description/summary type
        topPanel.add(new JLabel("Input Type:"));
        inputBox = new JComboBox<>(new String[]{"description", "summary"});
        topPanel.add(inputBox);

        // Text field for user query
        topPanel.add(new JLabel("Enter Query:"));
        queryField = new JTextField();
        topPanel.add(queryField);

        // Simple search button
        topPanel.add(new JLabel(""));
        JButton searchButton = new JButton("Search");
        topPanel.add(searchButton);

        frame.add(topPanel, BorderLayout.NORTH);

        // Large text area to print the search results
        resultsArea = new JTextArea();
        resultsArea.setEditable(false);
        resultsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(resultsArea);
        frame.add(scrollPane, BorderLayout.CENTER);

        // Action when user clicks the button
        searchButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doSearch();
            }
        });

        // Action when user presses Enter key on keyboard
        queryField.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doSearch();
            }
        });

        frame.setVisible(true);
    }

    /**
     * Reads choices from the window, runs the search, and prints results.
     *
     * @pre  the window is open and the search button is clicked.
     * @post search results or error messages are shown in the text area.
     */
    private void doSearch() {
        String query = queryField.getText().trim();

        if (query.isEmpty()) {
            resultsArea.setText("Please enter a query text.");
            return;
        }

        resultsArea.setText("Searching...\n");

        // Get the selected topic type from the box
        String selectedTopic = (String) typeBox.getSelectedItem();

        // Make a smart query by adding the medical topic type (Query Expansion)
        String finalQuery = query + " " + selectedTopic;

        try {
            // Save old system output and catch new output text
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(baos);
            PrintStream old = System.out;
            System.setOut(ps);

            // Run the Vector Space Model search
            evaluator.vectorSearch(finalQuery);

            // Give the text back to the screen window
            System.out.flush();
            System.setOut(old);

            resultsArea.setText(baos.toString());

        } catch (Exception ex) {
            resultsArea.setText("Error during search: " + ex.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        // chec if the user gave both paths in the command line
        if (args.length < 2) {
            System.out.println("Error: Missing arguments!");
            System.out.println("How to use: java -jar search_engine.jar <index_path> <stopwords_path>");

            // open a pop-up window so the user sees the error even if they run it via doubleclick
            JOptionPane.showMessageDialog(null,
                    "Missing arguments!\nUse: java -jar search_engine.jar <index_path> <stopwords_path>",
                    "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        // get the paths dynamically from arguments
        String indexPath     = args[0];
        String stopwordsPath = args[1];

        // here starts the GUI ;)
        new SearchGUI(indexPath, stopwordsPath);
    }
}