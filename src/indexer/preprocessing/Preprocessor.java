/**
 * Preprocessor.java
 *
 * this class cleans the text before we save it
 * It removes bad words (stopwords) and small words
 * It also finds the root of every word (stemming)
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
package indexer.preprocessing;

import mitos.stemmer.Stemmer;
import java.io.*;
import java.util.*;

public class Preprocessor {

    private Set<String> stopwords;
    /**
     * This makes a new Preprocessor
     * It reads the stopword files and starts the stemmer
     *
     * @param stopwordsPath the folder path with the stopword files
     * @throws IOException if the program cannot open the files
     * @pre  stopwordsPath is not null and the folder exists
     * @post the program loads English and Greek stopwords and the stemmer is ready
     */
    public Preprocessor(String stopwordsPath) throws IOException {
        stopwords = new HashSet<>();

        String[] files = {"/stopwordsEn.txt", "/stopwordsGr.txt"};

        for (String fileName : files) {
            File file = new File(stopwordsPath + fileName);
            if (file.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        stopwords.add(line.trim().toLowerCase());
                    }
                }
            } else {
                System.out.println("Warning: Stopword file not found: " + file.getAbsolutePath());
            }
        }
        mitos.stemmer.Stemmer.Initialize();
    }
    /**
     * This method takes a text and makes it clean
     * 1. It cuts the text into words
     * 2. It removes stopwords and very short words
     * 3. It removes numbers and special codes
     * 4. It finds the root of every word
     *
     * @param text the raw text from the document
     * @pre  the text can be null, empty, or have many words
     * @post returns a list of clean words with their roots. The list is never null
     */
    public List<String> process(String text) {
        List<String> result = new ArrayList<>();
        // If text is empty, return empty list
        if (text == null || text.isEmpty()) {
            return result;
        }
        // Split text into words using punctuation as separators
        StringTokenizer tokenizer = new StringTokenizer(text, " \t\n\r\f,.:;!?()[]{}\"'-/\\@#$%^&*+=|<>~`");

        while (tokenizer.hasMoreTokens()) {
            String word = tokenizer.nextToken().toLowerCase();

            // skip stopwords (for example "the", "is", "and")
            if (stopwords.contains(word)) continue;

            // skip very short words
            if (word.length() < 2) continue;

            // skip HTML entities (for example "&#x0003c")
            if (word.contains("&#")) continue;
            // skip unicode entities (for example "x02013")
            if (word.matches("^x[0-9a-f]+$")) continue;

            // skip wortds with many numbers (for example "abc123456")
            if (word.matches(".*\\d{3,}.*")) continue;
            // skip words that start with a number (for example "3abc")
            if (Character.isDigit(word.charAt(0))) continue;

            // skip words that have no letters at all (for example "123", "---")
            boolean hasLetter = false;
            for (char c : word.toCharArray()) {
                if (Character.isLetter(c)) { hasLetter = true; break; }
            }
            if (!hasLetter) continue;

            //apply stemming to find the root of the word
            String stemmed = Stemmer.Stem(word);
            result.add(stemmed);
        }

        return result;
    }
}