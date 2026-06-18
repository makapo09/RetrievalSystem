/**
 * CollectionReader.java
 *
 * This class looks for files in a folder
 * It finds all files that end with ".nxml"
 * It also looks inside every sub-folder to find more files
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
package indexer.parser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class CollectionReader {

    private List<File> documents;
    /**
     * This makes a new CollectionReader.
     * It starts searching for .nxml files in the path you give
     *
     * @param collectionPath the path of the folder with the documents
     * @pre  the collectionPath is not null and the folder exists on the computer
     * @post the program finds all .nxml files and puts them in a list
     */
    public CollectionReader(String collectionPath) {
        documents = new ArrayList<>();
        File folder = new File(collectionPath);
        readFilesRecursively(folder);
    }
    /**
     * This method looks inside a folder for files
     * If it finds a sub-folder, it opens it and looks inside that too
     * It only keeps files that have the .nxml name
     *
     * @param folder the folder to check
     * @pre  the folder is not null
     * @post all .nxml files from this folder and sub-folders are added to the list
     */
    private void readFilesRecursively(File folder) {
        if (folder.listFiles() == null) return;

        for (File entry : folder.listFiles()) {
            if (entry.isDirectory()) {
                readFilesRecursively(entry);
            } else {
                if (entry.getName().endsWith(".nxml")) {
                    documents.add(entry);
                }
            }
        }
    }
    /**
     * This method gives you the list of all files the program found
     *
     * @pre  the program has finished looking for files
     * @post returns a list of File objects. The list can be empty if no files were found
     */
    public List<File> getDocuments() {
        return documents;
    }
}