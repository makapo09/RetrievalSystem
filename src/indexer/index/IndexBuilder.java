/**
 * IndexBuilder.java
 *
 * This class is the main engine
 * it reads all files and makes the index
 * It uses "Partial Indexing" to save memory
 * This means it saves small parts to the
 * disk and joins them later
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
package indexer.index;

import indexer.parser.CollectionReader;
import indexer.parser.DocumentParser;
import indexer.preprocessing.Preprocessor;

import java.io.*;
import java.util.*;

public class IndexBuilder {

    private static final int MAX_DOCS_IN_MEMORY = 5000;
    private int partialIndexCount = 0;

    private Map<String, TermInfo> vocabulary;
    private List<DocumentInfo> documents;
    private Preprocessor preprocessor;

    private String collectionPath;
    private String indexPath;
    private String stopwordsPath;
    /**
     * This makes a new IndexBuilder. It sets the paths for files and
     * prepares the lists for words and documents.
     *
     * @param collectionPath folder with NXML files
     * @param indexPath folder to save the results
     * @param stopwordsPath folder with stopword files
     * @throws IOException if there is a problem with files
     *
     * @pre all three folders must exist on the disk
     * @post the builder is ready to start indexing
     */
    public IndexBuilder(String collectionPath, String indexPath, String stopwordsPath) throws IOException {
        this.collectionPath = collectionPath;
        this.indexPath      = indexPath;
        this.stopwordsPath  = stopwordsPath;

        this.vocabulary  = new TreeMap<>();
        this.documents   = new ArrayList<>();
        this.preprocessor = new Preprocessor(stopwordsPath);
    }
    /**
     * This starts the indexing process
     * 1. It reads documents one by one
     * 2. Every 5000 documents, it saves a small file and cleans the RAM
     * 3. At the end, it joins all small files into the final index
     *
     * @throws IOException if it cannot read or write files
     *
     * @pre the constructor was called successfully
     * @post all final files (Vocabulary, Posting, Documents) are created
     */
    public void buildIndex() throws IOException {

        // Step 1: Find all files in the folder
        CollectionReader reader = new CollectionReader(collectionPath);
        List<File> files = reader.getDocuments();

        System.out.println("Files to index: " + files.size());
        int docID = 0;
        int maxDocsInMemory = 5000; // the maximum number of documents we keep in RAM

        // Step 2: Read each file one by one
        for (File file : files) {
            try {
                DocumentParser doc = new DocumentParser(file.getAbsolutePath());

                DocumentInfo docInfo = new DocumentInfo(docID, file.getAbsolutePath());
                documents.add(docInfo);

                // read words from the document fields
                processField(doc.getTitle(), docID, "title");
                processField(doc.getAbstractText(), docID, "abstract");
                processField(doc.getBody(), docID, "body");

                System.out.println("Read document [" + docID + "]: " + file.getName());
                docID++;

                // Step 3: Check memory limit
                // If we reach 5000 documents save them and clean the memory
                if (docID % maxDocsInMemory == 0) {
                    writePartialIndex();
                    vocabulary.clear();
                    System.out.println("Memory is full so saved a partial index and cleaned RAM");
                }

            } catch (Exception e) {
                System.out.println("Error reading file: " + file.getName());
            }
        }

        // Step 4: save the last documents if the memory is not empty
        if (!vocabulary.isEmpty()) {
            writePartialIndex();
            vocabulary.clear();
            System.out.println("Saved the last partial index.");
        }

        // Step 5: Join (merge) all small files into one big file
        System.out.println("Starting to merge all files...");
        mergePartialIndexes();

        System.out.println("\nIndexing is 100% complete!");
        System.out.println("Total documents: " + documents.size());
    }
    /**
     * processes one field of a document (title, abstract or body).
     * It cleans the text and adds each word to the vocabulary.
     *
     * @param text      the text of the field
     * @param docID     the ID of the document
     * @param fieldName the name of the field ("title" , "abstract" or "body")
     * @pre  preprocessor has been set up, docID >= 0
     * @post all words from the field are added to the vocabulary with the correct field name
     */
    private void processField(String text, int docID, String fieldName) {
        if (text == null || text.isEmpty()) return;

        List<String> words = preprocessor.process(text);

        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);

            if (!vocabulary.containsKey(word)) {
                vocabulary.put(word, new TermInfo());
            }

            vocabulary.get(word).addPosting(docID, i,fieldName);
        }
    }

    /**
     * This saves the final list of documents
     * It includes the ID, the path, and the final norm value
     *
     * @throws IOException if the file cannot be saved
     * @pre the merging process is finished
     * @post "DocumentsFile.txt" is saved on the disk
     */
    private void writeDocumentsFile() throws IOException {
        File dir = new File(indexPath);
        if (!dir.exists()) dir.mkdirs();

        BufferedWriter writer = new BufferedWriter(new FileWriter(indexPath + "/DocumentsFile.txt"));

        for (DocumentInfo doc : documents) {
            // Apply square root to finish the norm calculation
            double finalNorm = Math.sqrt(doc.getNorm());
            doc.setNorm(finalNorm);

            // Write to file
            writer.write(doc.getDocID() + "\t" + doc.getPath() + "\t" + doc.getNorm());
            writer.newLine();
        }

        writer.close();
        System.out.println("DocumentsFile.txt completed!");
        System.out.println("VocabularyFile.txt completed!");
        System.out.println("PostingFile.txt completed!");
    }
    /**
     * Saves the vocabulary and postings to VocabularyFile.txt and PostingFile.txt.
     * For each word it saves: how many documents contain it, and where to find
     * its postings in the PostingFile.
     * For each posting it saves: docID, tf in title, tf in abstract, tf in body,
     * and the positions where the word appears.
     *
     * @throws IOException if the files cannot be written
     * @pre  vocabulary must be filled and pointers must not be set yet
     * @post VocabularyFile.txt and PostingFile.txt are created
     */
    private void writeVocabularyAndPostingFile() throws IOException {
        RandomAccessFile postingFile = new RandomAccessFile(
                indexPath + "/PostingFile.txt", "rw"
        );

        BufferedWriter vocabWriter = new BufferedWriter(
                new FileWriter(indexPath + "/VocabularyFile.txt")
        );

        for (Map.Entry<String, TermInfo> entry : vocabulary.entrySet()) {
            String term     = entry.getKey();
            TermInfo termInfo = entry.getValue();

            // Save the position in the PostingFile
            long pointer = postingFile.getFilePointer();
            termInfo.setPointer(pointer);

            //write the postings
            for (Map.Entry<Integer, int[]> posting : termInfo.getTfPerField().entrySet()) {
                int docID = posting.getKey();
                int[] tfs = posting.getValue();
                List<Integer> pos = termInfo.getPositions().get(docID);

                String line = docID + "\t"
                        + tfs[0] + "\t"   // tf_title
                        + tfs[1] + "\t"   // tf_abstract
                        + tfs[2] + "\t"   // tf_body
                        + pos.toString() + "\n";
                postingFile.writeBytes(line);
            }

            //wwrite to VocabularyFile
            vocabWriter.write(term + "\t" + termInfo.getDf() + "\t" + pointer);
            vocabWriter.newLine();
        }

        postingFile.close();
        vocabWriter.close();
        System.out.println("VocabularyFile.txt completed!");
        System.out.println("PostingFile.txt completed!");
    }
    /**
     * This saves a small part of the index to a temporary file.
     * It helps the computer memory stay safe.
     *
     * @throws IOException if the temporary file cannot be saved.
     * @pre the vocabulary list has data.
     * @post a new "partial_X.txt" file is created on the disk.
     */
    private void writePartialIndex() throws IOException {
        partialIndexCount++; // Increase the file number

        File dir = new File(indexPath);
        if (!dir.exists()) dir.mkdirs();

        String partialFileName = indexPath + "/partial_" + partialIndexCount + ".txt";
        BufferedWriter writer = new BufferedWriter(new FileWriter(partialFileName));

        // Write each word and its postings to the file
        for (Map.Entry<String, TermInfo> entry : vocabulary.entrySet()) {
            String term = entry.getKey();
            TermInfo termInfo = entry.getValue();

            // We put all postings for this word on one line to make reading easier later
            StringBuilder postingsLine = new StringBuilder();
            postingsLine.append(term).append("\t");

            for (Map.Entry<Integer, int[]> posting : termInfo.getTfPerField().entrySet()) {
                int docID = posting.getKey();
                int[] tfs = posting.getValue();
                List<Integer> pos = termInfo.getPositions().get(docID);

                // Format: docID,tfTitle,tfAbstract,tfBody,[pos1,pos2] |
                postingsLine.append(docID).append(",")
                        .append(tfs[0]).append(",")
                        .append(tfs[1]).append(",")
                        .append(tfs[2]).append(",")
                        .append(pos.toString().replaceAll(" ", "")).append("|");
            }

            // Remove the last "|" and write the line
            String line = postingsLine.toString();
            if (line.endsWith("|")) {
                line = line.substring(0, line.length() - 1);
            }

            writer.write(line);
            writer.newLine();
        }

        writer.close();
    }
    /**
     * This joins all small temporary files into one big final index
     * It also calculates the final "norm" for every document
     *
     * @throws IOException if there is a problem during merging
     * @pre all partial files are saved on the disk
     * @post final index files are ready and temporary files are deleted
     */
    private void mergePartialIndexes() throws IOException {
        // Step 1: Open all temporary files for reading
        BufferedReader[] readers = new BufferedReader[partialIndexCount];
        String[] currentLines = new String[partialIndexCount];

        for (int i = 0; i < partialIndexCount; i++) {
            int fileNum = i + 1;
            File f = new File(indexPath + "/partial_" + fileNum + ".txt");
            readers[i] = new BufferedReader(new FileReader(f));
            currentLines[i] = readers[i].readLine(); // Read the first line of each file
        }

        // Open the final files for writing
        RandomAccessFile postingFile = new RandomAccessFile(indexPath + "/PostingFile.txt", "rw");
        BufferedWriter vocabWriter = new BufferedWriter(new FileWriter(indexPath + "/VocabularyFile.txt"));

        int totalDocs = documents.size();

        // Step 2: Loop until all files are empty
        while (true) {
            String smallestWord = null;

            // Find the first word alphabetically
            for (int i = 0; i < partialIndexCount; i++) {
                if (currentLines[i] != null) {
                    String word = currentLines[i].split("\t")[0];
                    if (smallestWord == null || word.compareTo(smallestWord) < 0) {
                        smallestWord = word;
                    }
                }
            }

            // If we found no word, we are done! Break the loop
            if (smallestWord == null) {
                break;
            }

            // Step 3: Collect all data for the smallest word
            List<String> allPostingsForWord = new ArrayList<>();

            for (int i = 0; i < partialIndexCount; i++) {
                if (currentLines[i] != null) {
                    String[] parts = currentLines[i].split("\t");
                    String word = parts[0];

                    if (word.equals(smallestWord)) {
                        // This file has the word! Get its postings.
                        if (parts.length > 1) {
                            String[] docs = parts[1].split("\\|");
                            for (String docData : docs) {
                                allPostingsForWord.add(docData);
                            }
                        }
                        // Read the next line for this file
                        currentLines[i] = readers[i].readLine();
                    }
                }
            }

            // Step 4: Calculate final values for the word
            int df = allPostingsForWord.size();
            long pointer = postingFile.getFilePointer();

            // Write to VocabularyFile.txt
            vocabWriter.write(smallestWord + "\t" + df + "\t" + pointer);
            vocabWriter.newLine();

            // Calculate IDF for this word
            double idf = Math.log((double) totalDocs / df);

            // Step 5: Write to PostingFile.txt and update Document Norms
            for (String docData : allPostingsForWord) {
                // docData looks like: docID,tfTitle,tfAbstract,tfBody,[pos1,pos2]
                String[] docParts = docData.split(",", 5);
                int docID = Integer.parseInt(docParts[0]);
                int tfTitle = Integer.parseInt(docParts[1]);
                int tfAbstract = Integer.parseInt(docParts[2]);
                int tfBody = Integer.parseInt(docParts[3]);
                String positions = docParts[4];

                int totalTf = tfTitle + tfAbstract + tfBody;

                // Update document norm ( TF-IDF squared )
                double tfidf = totalTf * idf;
                double currentNorm = documents.get(docID).getNorm();
                documents.get(docID).setNorm(currentNorm + (tfidf * tfidf));

                // Write posting line
                String postLine = docID + "\t" + tfTitle + "\t" + tfAbstract + "\t" + tfBody + "\t" + positions + "\n";
                postingFile.writeBytes(postLine);
            }
        }

        // Step 6: Close readers and delete temporary files
        postingFile.close();
        vocabWriter.close();
        for (int i = 0; i < partialIndexCount; i++) {
            readers[i].close();
            new File(indexPath + "/partial_" + (i + 1) + ".txt").delete(); // Delete the partial file
        }

        // Step 7: Write the final DocumentsFile.txt
        writeDocumentsFile();
    }
}