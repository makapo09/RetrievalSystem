/**
 * DocumentInfo.java
 *
 * this class keeps the basic info about one document
 * it saves the id, the file path, and the norm of the document
 * the norm is used later to find how similar a document is to a query
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */
package indexer.index;

public class DocumentInfo {

    private int docID;     // the id of the document
    private String path;   // the full path to the file on disk
    private double norm;   // the length of the document vector

    /**
     * creates a new documentinfo with id and path
     * the norm starts at zero and is set later
     *
     * @param docID the id of the document
     * @param path  the full path to the file
     * @pre  docID >= 0, path != null
     * @post docID and path are set, norm is 0.0
     */
    public DocumentInfo(int docID, String path) {
        this.docID = docID;
        this.path  = path;
        this.norm  = 0.0;
    }
    /**
     * returns the id of the document
     *
     * @pre  constructor has been called
     * @post returns docID >= 0
     */
    public int getDocID(){
        return docID;
    }
    /**
     * returns the full path to the file
     *
     * @pre  constructor has been called
     * @post returns a non-null string with the file path
     */
    public String getPath(){
        return path;
    }
    /**
     * returns the norm of the document
     * the norm is the length of the document vector
     * it is used to compute similarity with a query
     *
     * @pre  constructor has been called
     * @post returns 0.0 if norm has not been set yet, else returns the norm value
     */
    public double getNorm(){
        return norm;
    }
    /**
     * sets the norm of the document
     * this is called after all words have been processed
     *
     * @param norm the norm value to set
     * @pre  norm >= 0.0
     * @post the norm of this document is updated
     */
    public void setNorm(double norm){
        this.norm = norm;
    }
}