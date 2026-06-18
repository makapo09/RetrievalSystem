/**
 * MainRetrieval.java
 *
 * Description: This is the start of the search system for Phase B.
 * It loads the index, asks the user for the search options,
 * and runs the vector search.
 *
 * @author Marios Apodoulianakis
 * @version 1.2
 */
import indexer.retrieval.QueryEvaluator;
import java.util.Scanner;

public class MainRetrieval {

    public static void main(String[] args) throws Exception {

        String indexPath     = "/Users/mariosapodoulianakis/Documents/Computer Science Department/cs463/2026/Assignments/Assignment2/CS463_Project2026/CollectionIndex";
        String stopwordsPath = "/Users/mariosapodoulianakis/Documents/Computer Science Department/cs463/2026/Assignments/Assignment2/CS463_Project2026/resources/stopwords";

        System.out.println("=== Loading Search Engine ===");
        // Load the index into memory (Vocabulary, Norms, Paths)
        QueryEvaluator evaluator = new QueryEvaluator(indexPath, stopwordsPath);
        System.out.println("Engine is ready!\n");

        Scanner scanner = new Scanner(System.in);

        // Step 1: Ask the user for the medical topic type
        System.out.println("Select Medical Topic Type:");
        System.out.println("1. Diagnosis");
        System.out.println("2. Test");
        System.out.println("3. Treatment");
        System.out.print("Your choice (1-3): ");
        String typeChoice = scanner.nextLine().trim();

        String topicType;
        if      (typeChoice.equals("1")) topicType = "diagnosis";
        else if (typeChoice.equals("2")) topicType = "test";
        else if (typeChoice.equals("3")) topicType = "treatment";
        else {
            System.out.println("Invalid choice. Using 'diagnosis' as default.");
            topicType = "diagnosis";
        }

        // Step 2: Ask for description or summary
        System.out.println("\nSelect Input Data Type:");
        System.out.println("1. Description (Long text)");
        System.out.println("2. Summary (Short text)");
        System.out.print("Your choice (1-2): ");
        String inputChoice = scanner.nextLine().trim();

        String inputType = inputChoice.equals("2") ? "summary" : "description";

        // Step 3: Ask the user to type the search query
        System.out.print("\nEnter the " + inputType + " text to search: ");
        String queryText = scanner.nextLine();

        // Step 4: Combine the options into a smart query (Query Expansion)
        // We add the medical topic type to the query to get better medical results!
        String finalQuery = queryText + " " + topicType;

        // Step 5: Run the search and print results
        System.out.println("\n========================================");
        System.out.println("Searching for: " + queryText);
        System.out.println("Medical Aspect: " + topicType.toUpperCase());
        System.out.println("========================================");

        evaluator.vectorSearch(finalQuery);

        scanner.close();
    }
}