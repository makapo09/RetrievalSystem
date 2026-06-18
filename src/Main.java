/**
 * Main.java
 *
 * Description: This is the start of our program.
 * It gets the folder paths from the user and makes the index.
 *
 * @author Marios Apodoulianakis
 * @version 1.2
 */
import indexer.index.IndexBuilder;

public class Main {
    /**
     * the program starts here.
     * We need 3 things from the user to start:
     *
     * args[0] - collectionPath: the folder with the NXML documents.
     * args[1] - indexPath:      the folder to save the index files.
     * args[2] - stopwordsDir:   the folder with the stopword text files.
     *
     * @param args the words the user types in the command line.
     * @throws Exception if a file is missing or we cannot read it.
     */
    public static void main(String[] args) throws Exception {

        // Check if the user gave all 3 paths
        if (args.length < 3) {
            System.out.println("Error: Some paths are missing!");
            System.out.println("How to use: java -jar indexer.jar <docs_folder> <index_folder> <stopwords_folder>");
            System.exit(1);
        }

        // Get the paths from the user input
        String collectionPath = args[0];
        String indexPath      = args[1];
        String stopwordsDir   = args[2];

        // print what we are doing
        System.out.println("Starting index");
        System.out.println("Documents folder: " + collectionPath);
        System.out.println("Index folder:     " + indexPath);
        System.out.println("Stopwords folder: " + stopwordsDir);

        //make the index builder and start
        IndexBuilder builder = new IndexBuilder(collectionPath, indexPath, stopwordsDir);
        builder.buildIndex();
    }
}