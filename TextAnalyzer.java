import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

class NeighborNode {
    WordMap previousWords = new WordMap();
    WordMap followingWords = new WordMap();
}

class TextAnalyzer {
    public static final int LINES_PER_PAGE = 40;
    StrList tokens = new StrList();
    WordMap freqMap = new WordMap();
    WordMap neighborMap = new WordMap();
    WordMap invertedIndex = new WordMap();
    Trie trie = new Trie();
    int totalLines = 0;
    String lastBookPath = "";

    public boolean loadBook(String path) {
        if (path == null || path.trim().isEmpty()) path = "book.txt";
        StrList loadedTokens = new StrList();
        WordMap loadedFreqMap = new WordMap();
        WordMap loadedNeighborMap = new WordMap();
        WordMap loadedIndex = new WordMap();
        Trie loadedTrie = new Trie();
        int loadedLines = 0;

        String prevWord = null;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(path), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                loadedLines++;
                StrList lineTokens = tokenizeLine(line);
                for (int i = 0; i < lineTokens.size(); i++) {
                    String word = lineTokens.get(i);
                    loadedTokens.add(word);
                    loadedFreqMap.put(word, loadedFreqMap.get(word) + 1);
                    loadedTrie.insert(word);

                    IntList wordLines = (IntList) loadedIndex.getRef(word);
                    if (wordLines == null) {
                        wordLines = new IntList();
                        loadedIndex.putRef(word, wordLines);
                    }
                    if (wordLines.size() == 0
                            || wordLines.get(wordLines.size() - 1) != loadedLines)
                        wordLines.add(loadedLines);

                    NeighborNode neighbors = (NeighborNode) loadedNeighborMap.getRef(word);
                    if (neighbors == null) {
                        neighbors = new NeighborNode();
                        loadedNeighborMap.putRef(word, neighbors);
                    }
                    if (prevWord != null) {
                        neighbors.previousWords.put(prevWord,
                                neighbors.previousWords.get(prevWord) + 1);
                        NeighborNode prevNeighbors =
                                (NeighborNode) loadedNeighborMap.getRef(prevWord);
                        if (prevNeighbors != null) {
                            prevNeighbors.followingWords.put(word,
                                    prevNeighbors.followingWords.get(word) + 1);
                        }
                    }
                    prevWord = word;
                }
            }
            tokens = loadedTokens;
            freqMap = loadedFreqMap;
            neighborMap = loadedNeighborMap;
            invertedIndex = loadedIndex;
            trie = loadedTrie;
            totalLines = loadedLines;
            lastBookPath = path;
            return true;
        } catch (IOException e) {
            System.out.println("[ERROR] Could not load book '" + path + "': " + e.getMessage());
            return false;
        }
    }

    public StrList tokenizeLine(String line) {
        StrList words = new StrList();
        if (line == null) return words;
        line = line.replace('\u2019', '\''); // Normalize curly apostrophe to ASCII apostrophe
        StringBuilder currentWord = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (Character.isLetter(c) || Character.isDigit(c) || c == '-' || c == '\'')
                currentWord.append(Character.toLowerCase(c));
            else addCleanWord(words, currentWord);
        }
        addCleanWord(words, currentWord);
        return words;
    }

    private void addCleanWord(StrList words, StringBuilder currentWord) {
        String cleanedWord = cleanWord(currentWord.toString());
        if (!cleanedWord.isEmpty()) words.add(cleanedWord);
        currentWord.setLength(0);
    }

    public String cleanWord(String w) {
        if (w == null) return "";
        int first = 0, last = w.length() - 1;
        while (first <= last && !isLetterOrDigit(w.charAt(first))) first++;
        while (last >= first && !isLetterOrDigit(w.charAt(last))) last--;
        return first <= last ? w.substring(first, last + 1) : "";
    }

    private boolean isLetterOrDigit(char character) {
        return Character.isLetter(character) || Character.isDigit(character);
    }

    // Task 1: Basic Statistics and Top 10
    public int getTotalWords() { return tokens.size(); }
    public int getUniqueWords() { return freqMap.size(); }
    public int getFrequency(String word) {
        return freqMap.get(normalizeQuery(word));
    }

    private String normalizeQuery(String word) {
        return word == null ? "" : cleanWord(word.toLowerCase(Locale.ROOT));
    }

    public WordCount[] getTop10Words() {
        WordCount[] topWords = new WordCount[10];
        int topWordCount = 0;
        StrList vocabulary = freqMap.keys();
        for (int i = 0; i < vocabulary.size(); i++) {
            String word = vocabulary.get(i);
            int frequency = freqMap.get(word);
            int pos = topWordCount;

            // Move less important entries right to keep the top ten sorted.
            while (pos > 0 && shouldComeBefore(word, frequency, topWords[pos - 1])) {
                if (pos < topWords.length) topWords[pos] = topWords[pos - 1];
                pos--;
            }
            if (pos < topWords.length) {
                topWords[pos] = new WordCount(word, frequency);
                if (topWordCount < topWords.length) topWordCount++;
            }
        }
        return topWords;
    }

    private boolean shouldComeBefore(String word, int frequency, WordCount existingWord) {
        return existingWord.count < frequency
                || (existingWord.count == frequency
                && word.compareTo(existingWord.word) < 0);
    }

    // Task 2: Directional Neighbors
    public WordCount[] getNeighbors(String word, boolean isFollowing) {
        String cleanedWord = normalizeQuery(word);
        NeighborNode neighbors = (NeighborNode) neighborMap.getRef(cleanedWord);
        if (neighbors == null) return new WordCount[0];

        WordMap matchingNeighbors =
                isFollowing ? neighbors.followingWords : neighbors.previousWords;
        StrList neighborWords = matchingNeighbors.keys();
        WordCount[] results = new WordCount[neighborWords.size()];
        for (int i = 0; i < neighborWords.size(); i++) {
            String neighbor = neighborWords.get(i);
            results[i] = new WordCount(neighbor, matchingNeighbors.get(neighbor));
        }
        return results;
    }

    // Task 3: Prefix Auto-Complete via Trie
    public StrList getWordsWithPrefix(String prefix) {
        String normalizedPrefix = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT).trim();
        return trie.getWordsWithPrefix(normalizedPrefix);
    }

    // Task 4: Inverted Index Page Range Search via Binary Search (40 lines/page)
    public IntList searchInPageRange(String word, int startPage, int endPage) {
        IntList matches = new IntList();
        String cleanedWord = normalizeQuery(word);
        IntList occurrences = (IntList) invertedIndex.getRef(cleanedWord);
        if (occurrences == null || startPage > endPage || startPage < 1) return matches;
        int lastPage = (totalLines + LINES_PER_PAGE - 1) / LINES_PER_PAGE;
        if (startPage > lastPage) return matches;
        endPage = Math.min(endPage, lastPage);

        int firstLine = (startPage - 1) * LINES_PER_PAGE + 1;
        int lastLine = endPage * LINES_PER_PAGE;
        int firstMatch = occurrences.lowerBound(firstLine);
        int afterLastMatch = occurrences.upperBound(lastLine);
        for (int i = firstMatch; i < afterLastMatch; i++) matches.add(occurrences.get(i));
        return matches;
    }

    // Task 4/5 Baseline: Raw file line scanning for comparison
    public IntList rawSearchInPageRange(String word, int startPage, int endPage) {
        IntList matches = new IntList();
        String cleanedWord = normalizeQuery(word);
        if (cleanedWord.isEmpty() || startPage > endPage || startPage < 1) return matches;
        int lastPage = (totalLines + LINES_PER_PAGE - 1) / LINES_PER_PAGE;
        if (startPage > lastPage) return matches;
        endPage = Math.min(endPage, lastPage);

        int firstLine = (startPage - 1) * LINES_PER_PAGE + 1;
        int lastLine = endPage * LINES_PER_PAGE;
        int lineNumber = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(lastBookPath), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (++lineNumber > lastLine) break;
                if (lineNumber >= firstLine) {
                    StrList lineTokens = tokenizeLine(line);
                    for (int i = 0; i < lineTokens.size(); i++) {
                        if (lineTokens.get(i).equals(cleanedWord)) {
                            matches.add(lineNumber);
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return matches;
    }
}