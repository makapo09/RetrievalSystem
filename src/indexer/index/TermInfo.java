/**
 * TermInfo.java
 *
 * This class keeps all the information for one specific word
 * It counts how many documents have this word (df)
 * It also saves how many times the word appears in different parts
 * of a document (title, abstract, or body) and its exact positions
 *
 * @author Marios Apodoulianakis
 * @version 1.0
 */

package indexer.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TermInfo {

    private int df; //how many documents have this word
    private long pointer; //how many documents have this word

    // docID -> [tf_title, tf_abstract, tf_body]
    private Map<Integer, int[]> tfPerField;   // [0]=title, [1]=abstract, [2]=body
    // docID -> list of positions where the word appears
    private Map<Integer, List<Integer>> positions;
    /**
     * creates a new terminfo with zero values.
     *
     * @pre  none
     * @post df=0, pointer=0, all maps are empty
     */
    public TermInfo() {
        this.df = 0;
        this.pointer = 0;
        this.tfPerField = new HashMap<>();
        this.positions  = new HashMap<>();
    }
    /**
     * adds one time this word was found in a document
     * if the document is new, it makes a new entry
     * then it adds 1 to the right field (title, abstract or body)
     * it also saves the position of the word
     *
     * @param docID    the id of the document
     * @param position the position of the word in the text
     * @param field    where the word was found: "title", "abstract" or "body"
     * @pre  docID >= 0, position >= 0, field is "title", "abstract" or "body"
     * @post df goes up by 1 if the document is new, tf for the field goes up by 1,
     *       position is saved in the list
     */
    public void addPosting(int docID, int position, String field) {
        // if we see this document for the first time, make a new entry
        if (!tfPerField.containsKey(docID)) {
            tfPerField.put(docID, new int[]{0, 0, 0});
            positions.put(docID, new ArrayList<>());
            df++;
        }

        // add 1 to the right field
        int[] tfs = tfPerField.get(docID);
        if      (field.equals("title"))    tfs[0]++;
        else if (field.equals("abstract")) tfs[1]++;
        else if (field.equals("body"))     tfs[2]++;

        // save the position
        positions.get(docID).add(position);
    }

    /**
     * returns how many times this word appears in a document
     * it adds title + abstract + body counts together
     *
     * @param docID the id of the document
     * @pre  docID >= 0
     * @post returns 0 if the word is not in the document, else returns the total count
     */
    public int getTf(int docID) {
        if (!tfPerField.containsKey(docID)) return 0;
        int[] tfs = tfPerField.get(docID);
        return tfs[0] + tfs[1] + tfs[2];
    }
    /**
     * returns how many documents have this word
     *
     * @pre  none
     * @post returns df >= 0
     */
    public int getDf()                              {
        return df;
    }
    /**
     * returns where this word starts in the posting file
     *
     * @pre  none
     * @post returns the pointer value (0 if not set yet)
     */
    public long getPointer()                        {
        return pointer;
    }
    /**
     * sets where this word starts in the posting file
     *
     * @param p the pointer value
     * @pre  p >= 0
     * @post pointer is set to p
     */
    public void setPointer(long p)                  {
        this.pointer = p;
    }
    /**
     * returns the map with tf values for each document.
     * each entry is: docID -> [tf_title, tf_abstract, tf_body]
     *
     * @pre  none
     * @post returns the map (never null)
     */
    public Map<Integer, int[]> getTfPerField()      {
        return tfPerField;
    }
    /**
     * returns the map with positions for each document
     * each entry is: docID -> list of positions
     *
     * @pre  none
     * @post returns the map (never null)
     */
    public Map<Integer, List<Integer>> getPositions(){
        return positions;
    }
}