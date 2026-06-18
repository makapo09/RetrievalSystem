/**
 * DocumentParser.java
 *
 * This class reads one medical article file (.nxml).
 * It takes the important parts like the title, the abstract, and the body.
 * It uses the BioReader library to do this work.
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
package indexer.parser;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import gr.uoc.csd.hy463.NXMLFileReader;

public class DocumentParser {

    private String pmcid;
    private String title;
    private String abstractText;
    private String body;
    private String journal;
    private String publisher;
    private ArrayList<String> authors;
    private HashSet<String> categories;
    /**
     * This makes a new DocumentParser
     * It opens the file and finds all the information inside
     *
     * @param filePath the exact location of the .nxml file
     * @throws IOException if the program cannot read the file
     * @pre  filePath is not null and points to a real .nxml file
     * @post the program fills all fields (title, body and and and) with data from the file
     */
    public DocumentParser(String filePath) throws IOException {
        File file = new File(filePath);
        NXMLFileReader xmlFile = new NXMLFileReader(file);

        this.pmcid         = xmlFile.getPMCID();
        this.title         = xmlFile.getTitle();
        this.abstractText  = xmlFile.getAbstr();
        this.body          = xmlFile.getBody();
        this.journal       = xmlFile.getJournal();
        this.publisher     = xmlFile.getPublisher();
        this.authors       = xmlFile.getAuthors();
        this.categories    = xmlFile.getCategories();
    }
    /**
     * Returns the unique PubMed Central identifier of the article
     *
     * @pre  constructor has been called successfully
     * @post returns the PMCID of the article (may be null)
     */
    public String getPmcid(){
        return pmcid;
    }
    /**
     * Returns the title of the biomedical article
     *
     * @pre  constructor has been called successfully
     * @post returns the title of the article (may be null)
     */
    public String getTitle(){
        return title;
    }
    /**
     * Returns the abstract text of the biomedical article
     *
     * @pre  constructor has been called successfully
     * @post returns the abstract text of the article (may be null)
     */
    public String getAbstractText(){
        return abstractText;
    }
    /**
     * Returns the main body text of the biomedical article
     *
     * @pre  constructor has been called successfully
     * @post returns the body text of the article (may be null)
     */
    public String getBody() {
        return body;
    }
    /**
     * Returns the name of the journal where the article was published
     *
     * @pre  constructor has been called successfully
     * @post returns the journal name (may be null)
     */
    public String getJournal() {
        return journal;
    }
    /**
     * Returns the name of the publisher of the article
     *
     * @pre  constructor has been called successfully
     * @post returns the publisher name (may be null)
     */
    public String getPublisher() {
        return publisher;
    }
    /**
     * Returns the list of authors of the biomedical article
     *
     * @pre  constructor has been called successfully
     * @post returns a list of authors (may be empty, not null)
     */
    public ArrayList<String> getAuthors() {
        return authors;
    }
    /**
     * Returns the set of categories/topics of the biomedical article
     *
     * @pre  constructor has been called successfully
     * @post returns a set of categories (may be empty, not null)
     */
    public HashSet<String> getCategories() {
        return categories;
    }
    /**
     * This method makes a simple text with all the article info
     * It is very helpful for testing and finding errors
     *
     * @pre  the constructor has finished reading the file
     * @post returns a text string with the PMCID, Title, and other fields
     */

    @Override
    public String toString() {
        return "PMCID: "      + pmcid        + "\n" +
                "Title: "      + title        + "\n" +
                "Abstract: "   + abstractText + "\n" +
                "Journal: "    + journal      + "\n" +
                "Publisher: "  + publisher    + "\n" +
                "Authors: "    + authors      + "\n" +
                "Categories: " + categories;
    }
}