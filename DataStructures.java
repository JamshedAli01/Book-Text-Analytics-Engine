class StrList {
    private String[] data = new String[8];
    private int size = 0;

    public void add(String value) {
        if (size == data.length) grow();
        data[size] = value;
        size++;
    }

    private void grow() {
        String[] copy = new String[data.length * 2];
        System.arraycopy(data, 0, copy, 0, size);
        data = copy;
    }

    public String get(int index) { return index >= 0 && index < size ? data[index] : null; }
    public int size() { return size; }

    public boolean contains(String value) {
        for (int i = 0; i < size; i++) if (data[i].equals(value)) return true;
        return false;
    }
}

class IntList {
    private int[] data = new int[8];
    private int size = 0;

    public void add(int value) {
        if (size == data.length) {
            int[] copy = new int[data.length * 2];
            System.arraycopy(data, 0, copy, 0, size);
            data = copy;
        }
        data[size] = value;
        size++;
    }

    public int get(int index) { return index >= 0 && index < size ? data[index] : -1; }
    public int size() { return size; }

    public int lowerBound(int target) {
        int first = 0, afterLast = size;
        while (first < afterLast) {
            int middle = (first + afterLast) / 2;
            if (data[middle] >= target) afterLast = middle;
            else first = middle + 1;
        }
        return first;
    }

    public int upperBound(int target) {
        int first = 0, afterLast = size;
        while (first < afterLast) {
            int middle = (first + afterLast) / 2;
            if (data[middle] > target) afterLast = middle;
            else first = middle + 1;
        }
        return first;
    }
}

class MapNode {
    String key; int value; Object reference; MapNode next;

    MapNode(String key, int value, Object reference, MapNode next) {
        this.key = key; this.value = value; this.reference = reference; this.next = next;
    }
}

class WordMap {
    private MapNode[] buckets = new MapNode[16];
    private int size = 0;

    private int hash(String key) {
        int hashValue = 0;
        for (int i = 0; i < key.length(); i++) hashValue = hashValue * 31 + key.charAt(i);
        return (hashValue & 0x7fffffff) % buckets.length;
    }

    public void put(String key, int value) { putInternal(key, value, null); }
    public void putRef(String key, Object reference) { putInternal(key, 1, reference); }

    private void putInternal(String key, int value, Object reference) {
        int bucketIndex = hash(key);

        for (MapNode node = buckets[bucketIndex]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                node.value = value;
                if (reference != null) node.reference = reference;
                return;
            }
        }

        if ((size + 1.0) / buckets.length >= 0.75) {
            resize();
            bucketIndex = hash(key);
        }

        buckets[bucketIndex] = new MapNode(key, value, reference, buckets[bucketIndex]);
        size++;
    }

    public int get(String key) {
        int bucketIndex = hash(key);
        for (MapNode node = buckets[bucketIndex]; node != null; node = node.next)
            if (node.key.equals(key)) return node.value;
        return 0;
    }

    public Object getRef(String key) {
        int bucketIndex = hash(key);
        for (MapNode node = buckets[bucketIndex]; node != null; node = node.next)
            if (node.key.equals(key)) return node.reference;
        return null;
    }

    public int size() { return size; }

    public StrList keys() {
        StrList list = new StrList();
        for (MapNode bucket : buckets)
            for (MapNode node = bucket; node != null; node = node.next) list.add(node.key);
        return list;
    }

    private void resize() {
        MapNode[] old = buckets;
        buckets = new MapNode[old.length * 2];
        size = 0;
        for (MapNode bucket : old)
            for (MapNode node = bucket; node != null; node = node.next)
                putInternal(node.key, node.value, node.reference);
    }
}

class TrieNode {
    boolean isEnd;
    char[] chars = new char[2];
    TrieNode[] children = new TrieNode[2];
    int count;

    TrieNode findChild(char c) {
        for (int i = 0; i < count; i++) if (chars[i] == c) return children[i];
        return null;
    }

    TrieNode getOrCreateChild(char c) {
        for (int i = 0; i < count; i++) {
            if (chars[i] == c) return children[i];
            if (chars[i] > c) {
                insertAt(i, c);
                return children[i];
            }
        }
        insertAt(count, c);
        return children[count - 1];
    }

    private void insertAt(int idx, char c) {
        if (count == chars.length) {
            char[] newChars = new char[chars.length * 2];
            TrieNode[] newChildren = new TrieNode[chars.length * 2];
            System.arraycopy(chars, 0, newChars, 0, count);
            System.arraycopy(children, 0, newChildren, 0, count);
            chars = newChars; children = newChildren;
        }
        for (int i = count; i > idx; i--) {
            chars[i] = chars[i - 1];
            children[i] = children[i - 1];
        }
        chars[idx] = c;
        children[idx] = new TrieNode();
        count++;
    }
}

class Trie {
    private TrieNode root = new TrieNode();
    private int wordCount;

    public void insert(String word) {
        if (word == null || word.isEmpty()) return;
        TrieNode current = root;
        for (int i = 0; i < word.length(); i++) current = current.getOrCreateChild(word.charAt(i));
        if (!current.isEnd) {
            current.isEnd = true;
            wordCount++;
        }
    }

    public int size() { return wordCount; }

    public StrList getWordsWithPrefix(String prefix) {
        StrList results = new StrList();
        TrieNode current = root;
        if (prefix != null && !prefix.isEmpty()) {
            for (int i = 0; i < prefix.length(); i++) {
                current = current.findChild(prefix.charAt(i));
                if (current == null) return results;
            }
        }
        collect(current, new StringBuilder(prefix == null ? "" : prefix), results);
        return results;
    }

    // Visit children in sorted order so results are alphabetically sorted.
    private void collect(TrieNode node, StringBuilder word, StrList results) {
        if (node.isEnd) results.add(word.toString());
        for (int i = 0; i < node.count; i++) {
            word.append(node.chars[i]);
            collect(node.children[i], word, results);
            word.setLength(word.length() - 1);
        }
    }
}

class WordCount {
    String word; int count;

    WordCount(String word, int count) {
        this.word = word; this.count = count;
    }
}