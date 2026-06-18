package indexer.retrieval;

import indexer.preprocessing.Preprocessor;
import indexer.parser.DocumentParser;
import java.io.*;
import java.util.*;

public class QueryEvaluator {

    private Map<String, long[]> vocabulary; // word -> [df, pointer]
    private Map<Integer, Double> docNorms;  // docID -> norm (loaded once to save time)
    private Map<Integer, String> docPaths;  // docID -> path (loaded once to save time)
    private String indexPath;
    private Preprocessor preprocessor;
    private int totalDocs;

    /**
     * Creates a new QueryEvaluator.
     * It loads all dictionary and document info into RAM once.
     *
     * @param indexPath the path to the CollectionIndex folder
     * @param stopwordsPath the path to the stopwords folder
     * @throws IOException if any index file cannot be read
     * @pre indexPath must exist and contain the index files
     * @post vocabulary, norms, and paths are loaded in memory
     */
    public QueryEvaluator(String indexPath, String stopwordsPath) throws IOException {
        this.indexPath    = indexPath;
        this.vocabulary   = new HashMap<>();
        this.docNorms     = new HashMap<>();
        this.docPaths     = new HashMap<>();
        this.preprocessor = new Preprocessor(stopwordsPath);

        // Load everything once during startup
        loadVocabulary();
        loadDocumentsInfo();
    }

    /**
     * Reads the vocabulary file and saves it in memory.
     */
    private void loadVocabulary() throws IOException {
        File file = new File(indexPath + "/VocabularyFile.txt");
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t");
                String word    = parts[0];
                int df         = Integer.parseInt(parts[1]);
                long pointer   = Long.parseLong(parts[2]);
                vocabulary.put(word, new long[]{df, pointer});
            }
        }
        System.out.println("Vocabulary loaded: " + vocabulary.size() + " words.");
    }

    /**
     * Reads the DocumentsFile once and keeps norms and paths in RAM.
     * This makes the search method 1000 times faster.
     */
    private void loadDocumentsInfo() throws IOException {
        File file = new File(indexPath + "/DocumentsFile.txt");
        this.totalDocs = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t");
                int docID      = Integer.parseInt(parts[0]);
                String path    = parts[1];
                double norm    = Double.parseDouble(parts[2]);

                docPaths.put(docID, path);
                docNorms.put(docID, norm);
                this.totalDocs++;
            }
        }
        System.out.println("Documents info loaded: " + totalDocs + " files.");
    }

    /**
     * Searches for a query using the Vector Space Model.
     *
     * @param query the text typed by the user
     * @throws IOException if the posting file cannot be read
     */
    public void vectorSearch(String query) throws IOException {
        // Step 1: Clean the query words
        List<String> queryWords = preprocessor.process(query);

        if (queryWords.isEmpty()) {
            System.out.println("No valid words in query.");
            return;
        }

        System.out.println("Query words after cleaning: " + queryWords);

        // Step 2: Count how many times each word appears in the query (Query TF)
        Map<String, Integer> queryTFs = new HashMap<>();
        for (String word : queryWords) {
            queryTFs.put(word, queryTFs.getOrDefault(word, 0) + 1);
        }

        // Map to hold the score for each document
        Map<Integer, Double> scores = new HashMap<>();

        // Open the posting file using RandomAccessFile
        try (RandomAccessFile postingFile = new RandomAccessFile(indexPath + "/PostingFile.txt", "r")) {

            // Step 3: Calculate score components for each unique word
            for (Map.Entry<String, Integer> entry : queryTFs.entrySet()) {
                String word = entry.getKey();
                int queryTf = entry.getValue();

                // Handle Out Of Vocabulary (OOV) words
                if (!vocabulary.containsKey(word)) {
                    String closest = findClosestWord(word);
                    if (closest != null) {
                        System.out.println("Word '" + word + "' not found. Using closest: '" + closest + "'");
                        word = closest;
                    } else {
                        continue; // skip if no close word found
                    }
                }

                long[] info  = vocabulary.get(word);
                int df       = (int) info[0];
                long pointer = info[1];

                // Calculate IDF
                double idf = Math.log((double) totalDocs / df);

                // Correct TF-IDF for the query word
                double queryTfidf = queryTf * idf;

                // Move directly to the postings location
                postingFile.seek(pointer);

                // Read exactly df lines for this word
                for (int i = 0; i < df; i++) {
                    String line = postingFile.readLine();
                    if (line == null) break;

                    String[] parts = line.split("\t");
                    int docID      = Integer.parseInt(parts[0]);
                    int tfTitle    = Integer.parseInt(parts[1]);
                    int tfAbstract = Integer.parseInt(parts[2]);
                    int tfBody     = Integer.parseInt(parts[3]);

                    int totalTf = tfTitle + tfAbstract + tfBody;
                    double docTfidf = totalTf * idf;

                    // Dot product calculation
                    double currentScore = scores.getOrDefault(docID, 0.0);
                    scores.put(docID, currentScore + (queryTfidf * docTfidf));
                }
            }
        }

        // Step 4: Normalization (Divide by document norm)
        for (Map.Entry<Integer, Double> entry : scores.entrySet()) {
            int docID     = entry.getKey();
            double score  = entry.getValue();
            double norm   = docNorms.getOrDefault(docID, 1.0);

            // Avoid division by zero if norm is 0
            if (norm > 0) {
                scores.put(docID, score / norm);
            }
        }

        // Step 5: Sort documents by score (highest first)
        List<Map.Entry<Integer, Double>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        // Step 6: Print top 10 results
        System.out.println("\nTop results:");
        System.out.println("---");
        int count = 0;
        for (Map.Entry<Integer, Double> entry : sorted) {
            if (count >= 10) break;

            int docID    = entry.getKey();
            double score = entry.getValue();
            String path  = docPaths.getOrDefault(docID, "Unknown Path");
            String snippet = getSnippet(path, queryWords);

            System.out.printf("Rank %d | Score: %.4f | %s%n", count + 1, score, path);
            if (!snippet.isEmpty()) {
                System.out.println("  Snippet: \"..." + snippet + "...\"");
            }
            count++;
        }
    }

    private String findClosestWord(String word) {
        String closest = null;
        int minDistance = Integer.MAX_VALUE;

        for (String vocabWord : vocabulary.keySet()) {
            int distance = editDistance(word, vocabWord);
            if (distance < minDistance) {
                minDistance = distance;
                closest = vocabWord;
            }
        }
        // Only return if it is a reasonable match (e.g. max 2 mistakes)
        return (minDistance <= 2) ? closest : null;
    }

    private int editDistance(String a, String b) {
        int m = a.length();
        int n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],
                            Math.min(dp[i - 1][j],
                                    dp[i][j - 1]));
                }
            }
        }
        return dp[m][n];
    }

    private String getSnippet(String filePath, List<String> queryWords) {
        try {
            DocumentParser doc = new DocumentParser(filePath);
            String body = doc.getBody();

            if (body == null || body.isEmpty()) return "";

            String[] sentences = body.split("[.!?]");
            for (String sentence : sentences) {
                String lowerSentence = sentence.toLowerCase();

                for (String word : queryWords) {
                    if (lowerSentence.contains(word)) {
                        String snippet = sentence.trim().replaceAll("\\s+", " ");
                        if (snippet.length() > 150) {
                            snippet = snippet.substring(0, 150) + "...";
                        }
                        return snippet;
                    }
                }
            }
        } catch (Exception e) {
            return "";
        }
        return "";
    }
    /**
     * searches for a query and returns the results as a list.
     * this is used by the IRQualityEvaluator.
     * it returns the pmcid and score for each result.
     *
     * @param query   the query text
     * @param topK    how many results to return (max 1000)
     * @return list of [pmcid, score]
     * @throws IOException if the posting file cannot be read
     * @pre  vocabulary is loaded, query != null, topK > 0
     * @post returns a list of up to topK results sorted by score
     */
    public List<String[]> vectorSearchForEval(String query, int topK) throws IOException {

        List<String[]> resultList = new ArrayList<>();

        // step 1: clean the query
        List<String> queryWords = preprocessor.process(query);
        if (queryWords.isEmpty()) return resultList;

        // step 2: calculate scores (same as vectorSearch)
        Map<Integer, Double> scores = new HashMap<>();
        RandomAccessFile postingFile = new RandomAccessFile(
                indexPath + "/PostingFile.txt", "r"
        );

        // totalDocs is already loaded in constructor
        for (String word : queryWords) {
            if (!vocabulary.containsKey(word)) {
                String closest = findClosestWord(word);
                if (closest != null) word = closest;
                else continue;
            }

            long[] info  = vocabulary.get(word);
            int df       = (int) info[0];
            long pointer = info[1];
            double idf   = Math.log((double) totalDocs / df);
            double queryTfidf = 1.0 * idf;

            postingFile.seek(pointer);

            for (int i = 0; i < df; i++) {
                String line = postingFile.readLine();
                if (line == null) break;

                String[] parts = line.split("\t");
                int docID      = Integer.parseInt(parts[0]);
                int tfTitle    = Integer.parseInt(parts[1]);
                int tfAbstract = Integer.parseInt(parts[2]);
                int tfBody     = Integer.parseInt(parts[3]);
                int totalTf    = tfTitle + tfAbstract + tfBody;

                double docTfidf = totalTf * idf;
                double current  = scores.getOrDefault(docID, 0.0);
                scores.put(docID, current + (queryTfidf * docTfidf));
            }
        }

        postingFile.close();

        // step 3: divide by norm
        // docNorms is already loaded in constructor
        for (Map.Entry<Integer, Double> entry : scores.entrySet()) {
            int docID    = entry.getKey();
            double score = entry.getValue();
            double norm  = docNorms.getOrDefault(docID, 1.0);
            scores.put(docID, score / norm);
        }

        // step 4: sort by score
        List<Map.Entry<Integer, Double>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        // step 5: get pmcid for each docID and return
        Map<Integer, String> docPaths = loadDocumentPaths();

        int count = 0;
        for (Map.Entry<Integer, Double> entry : sorted) {
            if (count >= topK) break;

            int docID    = entry.getKey();
            double score = entry.getValue();

            // get pmcid from the file path (filename without .nxml)
            String path  = docPaths.getOrDefault(docID, "");
            String pmcid = new File(path).getName().replace(".nxml", "");

            resultList.add(new String[]{pmcid, String.format("%.6f", score)});
            count++;
        }

        return resultList;
    }

    /**
     * reads all document paths from DocumentsFile.
     *
     * @return map of docID -> path
     * @throws IOException if the file cannot be read
     * @pre  DocumentsFile.txt must exist
     * @post returns a map with all document paths
     */
    private Map<Integer, String> loadDocumentPaths() throws IOException {
        Map<Integer, String> paths = new HashMap<>();
        BufferedReader reader = new BufferedReader(
                new FileReader(indexPath + "/DocumentsFile.txt")
        );
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split("\t");
            int docID      = Integer.parseInt(parts[0]);
            String path    = parts[1];
            paths.put(docID, path);
        }
        reader.close();
        return paths;
    }
}