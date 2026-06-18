/**
 * IRQualityEvaluator.java
 *
 * description: this class reads the topics, sends queries to the system,
 * and calculates the quality of the results using bpref, AveP and NDCG.
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
import gr.uoc.csd.hy463.Topic;
import gr.uoc.csd.hy463.TopicsReader;
import indexer.retrieval.QueryEvaluator;

import java.io.*;
import java.util.*;

public class IRQualityEvaluator {

    private String indexPath;
    private String stopwordsPath;
    private String topicsPath;
    private String qrelsPath;
    private String resultsPath;
    private String evalResultsPath;

    private QueryEvaluator evaluator;

    /**
     * creates a new IRQualityEvaluator.
     *
     * @param indexPath      path to the index folder
     * @param stopwordsPath  path to the stopwords folder
     * @param topicsPath     path to topics.xml
     * @param qrelsPath      path to qrels.txt
     * @param resultsPath    path to save results.txt
     * @param evalResultsPath path to save eval_results.txt
     * @throws IOException if files cannot be read
     * @pre  all paths must exist
     * @post the evaluator is ready to run
     */
    public IRQualityEvaluator(String indexPath, String stopwordsPath,
                              String topicsPath, String qrelsPath,
                              String resultsPath, String evalResultsPath) throws IOException {
        this.indexPath       = indexPath;
        this.stopwordsPath   = stopwordsPath;
        this.topicsPath      = topicsPath;
        this.qrelsPath       = qrelsPath;
        this.resultsPath     = resultsPath;
        this.evalResultsPath = evalResultsPath;

        this.evaluator = new QueryEvaluator(indexPath, stopwordsPath);
    }

    /**
     * runs the full evaluation process.
     * step 1: read topics
     * step 2: send queries and save results
     * step 3: read qrels
     * step 4: calculate metrics
     * step 5: save eval results
     *
     * @throws Exception if something goes wrong
     * @pre  all files must exist
     * @post results.txt and eval_results.txt are created
     */
    public void evaluate() throws Exception {

        // step 1: read topics
        System.out.println("reading topics...");
        ArrayList<Topic> topics = TopicsReader.readTopics(topicsPath);
        System.out.println("found " + topics.size() + " topics");

        // step 2: send queries and save results
        System.out.println("sending queries...");
        Map<Integer, List<String[]>> allResults = new LinkedHashMap<>();

        for (Topic topic : topics) {
            int topicNo = topic.getNumber();
            String query = topic.getDescription(); // use description

            // get results for this topic
            List<String[]> results = evaluator.vectorSearchForEval(query, 1000);
            allResults.put(topicNo, results);

            System.out.println("topic " + topicNo + " done. found " + results.size() + " results.");
        }

        // step 3: save results.txt
        System.out.println("saving results.txt...");
        saveResults(allResults);

        // step 4: read qrels
        System.out.println("reading qrels...");
        Map<Integer, Map<String, Integer>> qrels = readQrels();

        // step 5: calculate metrics and save eval_results.txt
        System.out.println("calculating metrics...");
        saveEvalResults(allResults, qrels);

        System.out.println("done!");
    }

    /**
     * saves the results to results.txt.
     * format: TOPIC_NO Q0 PMCID RANK SCORE RUN_NAME
     *
     * @param allResults map of topicNo -> list of [pmcid, score]
     * @throws IOException if the file cannot be written
     * @pre  allResults is not empty
     * @post results.txt is created
     */
    private void saveResults(Map<Integer, List<String[]>> allResults) throws IOException {
        BufferedWriter writer = new BufferedWriter(new FileWriter(resultsPath));

        for (Map.Entry<Integer, List<String[]>> entry : allResults.entrySet()) {
            int topicNo = entry.getKey();
            List<String[]> results = entry.getValue();

            int rank = 1;
            for (String[] result : results) {
                String pmcid = result[0];
                String score = result[1];
                writer.write(topicNo + " Q0 " + pmcid + " " + rank + " " + score + " mySystem");
                writer.newLine();
                rank++;
            }
        }

        writer.close();
        System.out.println("results.txt saved!");
    }

    /**
     * reads the qrels file.
     * format: topicNo 0 pmcid relevance
     *
     * @return map of topicNo -> (pmcid -> relevance)
     * @throws IOException if the file cannot be read
     * @pre  qrelsPath must exist
     * @post returns a map with all relevance judgments
     */
    private Map<Integer, Map<String, Integer>> readQrels() throws IOException {
        Map<Integer, Map<String, Integer>> qrels = new HashMap<>();

        BufferedReader reader = new BufferedReader(new FileReader(qrelsPath));
        String line;

        while ((line = reader.readLine()) != null) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 4) continue;

            int topicNo    = Integer.parseInt(parts[0]);
            String pmcid   = parts[2];
            int relevance  = Integer.parseInt(parts[3]);

            if (!qrels.containsKey(topicNo)) {
                qrels.put(topicNo, new HashMap<>());
            }
            qrels.get(topicNo).put(pmcid, relevance);
        }

        reader.close();
        return qrels;
    }

    /**
     * calculates bpref, AveP and NDCG for each topic
     * and saves them to eval_results.txt.
     *
     * @param allResults map of topicNo -> list of [pmcid, score]
     * @param qrels      map of topicNo -> (pmcid -> relevance)
     * @throws IOException if the file cannot be written
     * @pre  allResults and qrels are not empty
     * @post eval_results.txt is created
     */
    private void saveEvalResults(Map<Integer, List<String[]>> allResults,
                                 Map<Integer, Map<String, Integer>> qrels) throws IOException {

        BufferedWriter writer = new BufferedWriter(new FileWriter(evalResultsPath));

        for (Map.Entry<Integer, List<String[]>> entry : allResults.entrySet()) {
            int topicNo = entry.getKey();
            List<String[]> results = entry.getValue();
            Map<String, Integer> topicQrels = qrels.getOrDefault(topicNo, new HashMap<>());

            double bpref = calculateBpref(results, topicQrels);
            double aveP  = calculateAveP(results, topicQrels);
            double ndcg  = calculateNDCG(results, topicQrels);

            writer.write(topicNo + "\t" +
                    String.format("%.4f", bpref) + "\t" +
                    String.format("%.4f", aveP)  + "\t" +
                    String.format("%.4f", ndcg));
            writer.newLine();
        }

        writer.close();
        System.out.println("eval_results.txt saved!");
    }

    /**
     * calculates bpref for one topic.
     * bpref counts how many relevant documents appear
     * before non-relevant ones in the results list.
     *
     * @param results    list of [pmcid, score]
     * @param qrels      map of pmcid -> relevance for this topic
     * @return bpref value between 0 and 1
     * @pre  results and qrels are not null
     * @post returns a value between 0.0 and 1.0
     */
    private double calculateBpref(List<String[]> results, Map<String, Integer> qrels) {
        int R = 0; // total relevant documents
        for (int rel : qrels.values()) {
            if (rel > 0) R++;
        }
        if (R == 0) return 0.0;

        int nonRelSeen = 0;
        double sum = 0.0;
        int relSeen = 0;

        for (String[] result : results) {
            String pmcid = result[0];
            int rel = qrels.getOrDefault(pmcid, -1); // -1 = not judged

            if (rel > 0) {
                // relevant document
                sum += 1.0 - ((double) Math.min(nonRelSeen, R) / R);
                relSeen++;
            } else if (rel == 0) {
                // non-relevant document
                nonRelSeen++;
            }
            // not judged documents are ignored
        }

        return relSeen > 0 ? sum / R : 0.0;
    }

    /**
     * calculates AveP (average precision) for one topic.
     * it is the average of precision at each relevant document.
     *
     * @param results    list of [pmcid, score]
     * @param qrels      map of pmcid -> relevance for this topic
     * @return AveP value between 0 and 1
     * @pre  results and qrels are not null
     * @post returns a value between 0.0 and 1.0
     */
    private double calculateAveP(List<String[]> results, Map<String, Integer> qrels) {
        int R = 0;
        for (int rel : qrels.values()) {
            if (rel > 0) R++;
        }
        if (R == 0) return 0.0;

        double sum = 0.0;
        int relSeen = 0;
        int judgedSeen = 0;

        for (String[] result : results) {
            String pmcid = result[0];
            int rel = qrels.getOrDefault(pmcid, -1);

            if (rel == -1) continue; // skip not judged

            judgedSeen++;

            if (rel > 0) {
                relSeen++;
                sum += (double) relSeen / judgedSeen;
            }
        }

        return relSeen > 0 ? sum / R : 0.0;
    }

    /**
     * calculates NDCG (normalized discounted cumulative gain) for one topic.
     * it checks if the most relevant documents appear first in the results.
     *
     * @param results    list of [pmcid, score]
     * @param qrels      map of pmcid -> relevance for this topic
     * @return NDCG value between 0 and 1
     * @pre  results and qrels are not null
     * @post returns a value between 0.0 and 1.0
     */
    private double calculateNDCG(List<String[]> results, Map<String, Integer> qrels) {
        // calculate DCG
        double dcg = 0.0;
        int judgedRank = 0;

        for (String[] result : results) {
            String pmcid = result[0];
            int rel = qrels.getOrDefault(pmcid, -1);

            if (rel == -1) continue; // skip not judged

            judgedRank++;
            if (rel > 0) {
                dcg += (double) rel / (Math.log(judgedRank + 1) / Math.log(2));
            }
        }

        // calculate ideal DCG
        List<Integer> idealRels = new ArrayList<>();
        for (int rel : qrels.values()) {
            if (rel > 0) idealRels.add(rel);
        }
        idealRels.sort(Collections.reverseOrder());

        double idcg = 0.0;
        for (int i = 0; i < idealRels.size(); i++) {
            idcg += (double) idealRels.get(i) / (Math.log(i + 2) / Math.log(2));
        }

        return idcg > 0 ? dcg / idcg : 0.0;
    }

    public static void main(String[] args) throws Exception {
        String base = "/Users/mariosapodoulianakis/Documents/Computer Science Department/cs463/2026/Assignments/Assignment2/CS463_Project2026/";

        IRQualityEvaluator eval = new IRQualityEvaluator(
                base + "CollectionIndex",
                base + "resources/stopwords",
                base + "resources/topics.xml",
                base + "resources/qrels.txt",
                base + "resources/results.txt",
                base + "resources/eval_results.txt"
        );

        eval.evaluate();
    }
}