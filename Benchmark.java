class Benchmark {
    public static void runAll(TextAnalyzer analyzer, String bookPath) {
        System.out.println("\n========================================================");
        System.out.println("     PERFORMANCE BENCHMARK & COMPLEXITY PROFILING       ");
        System.out.println("========================================================");

        System.out.println("\n--- 1. BOOK INGESTION & DATA STRUCTURE BUILD ---");
        System.gc();
        long memBefore = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long startIngest = System.nanoTime();
        TextAnalyzer fresh = new TextAnalyzer();
        if (!fresh.loadBook(bookPath)) {
            System.out.println("[ERROR] Could not load book for benchmarking.");
            return;
        }
        long ingestTimeNs = System.nanoTime() - startIngest;
        System.gc();
        long memAfter = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        System.out.printf("Tokens Ingested       : %,d words%n", fresh.getTotalWords());
        System.out.printf("Unique Vocabulary     : %,d words%n", fresh.getUniqueWords());
        System.out.printf("Trie Vocabulary Size  : %,d words%n", fresh.trie.size());
        System.out.printf("Physical Lines        : %,d lines%n", fresh.totalLines);
        System.out.printf("Total Build Time      : %.3f ms%n", ingestTimeNs / 1_000_000.0);
        System.out.printf("Estimated Heap Growth : ~%.2f MB (approximate)%n",
                Math.max(0, memAfter - memBefore) / (1024.0 * 1024.0));

        System.out.println("\n--- 2. PREFIX SEARCH: TRIE vs. LINEAR SCAN (Task 3) ---");
        String[] prefixes = {"th", "wh", "lo", "ru", "sh", "de", "no", "is", "co", "wa"};
        StrList vocab = analyzer.freqMap.keys();

        boolean prefixResultsMatch = true;
        for (String prefix : prefixes) {
            StrList trieWords = analyzer.getWordsWithPrefix(prefix);
            StrList scannedWords = scanVocabularyForPrefix(vocab, prefix);

            if (trieWords.size() != scannedWords.size()) { prefixResultsMatch = false; break; }

            for (int i = 0; i < trieWords.size(); i++) {
                if (!scannedWords.contains(trieWords.get(i))) {
                    prefixResultsMatch = false; break;
                }
            }
            if (!prefixResultsMatch) break;
        }

        int pIters = 1000;
        for (int i = 0; i < 300; i++) {
            for (String prefix : prefixes) {
                analyzer.getWordsWithPrefix(prefix);
                scanVocabularyForPrefix(vocab, prefix);
            }
        }

        int rounds = 5;
        long trieTotal = 0;
        long scanTotal = 0;

        for (int round = 0; round < rounds; round++) {
            long startTrie = System.nanoTime();
            for (int i = 0; i < pIters; i++)
                for (String prefix : prefixes) analyzer.getWordsWithPrefix(prefix);
            trieTotal += System.nanoTime() - startTrie;

            long startScan = System.nanoTime();
            for (int i = 0; i < pIters; i++)
                for (String prefix : prefixes) scanVocabularyForPrefix(vocab, prefix);
            scanTotal += System.nanoTime() - startScan;
        }

        long trieDuration = trieTotal / rounds;
        long scanDuration = scanTotal / rounds;

        int totalCalls = prefixes.length * pIters;
        System.out.printf("Total Queries Tested  : %,d calls%n", totalCalls);
        System.out.printf("Word Content Match    : %s%n",
                prefixResultsMatch ? "PASSED (100% equivalence)" : "FAILED");
        System.out.printf("Trie Search Time      : %.3f ms (avg: %.3f µs/query)%n",
                trieDuration / 1e6, (trieDuration / (double) totalCalls) / 1000.0);
        System.out.printf("Linear Scan Time      : %.3f ms (avg: %.3f µs/query)%n",
                scanDuration / 1e6, (scanDuration / (double) totalCalls) / 1000.0);
        
        double speedup = (double) scanDuration / Math.max(1, trieDuration);

        if (speedup >= 1.0) {
            System.out.printf("Trie Speedup: %.2fx faster%n", speedup);
        } else {
            System.out.printf("Linear Scan Speedup: %.2fx faster%n",
                1.0 / speedup);
        }

        System.out.println("\n--- 3. RANGE RETRIEVAL: INVERTED INDEX vs. RAW SCAN (Task 4) ---");
        String[] words = {"love", "shams", "rumi", "water", "stone", "rules", "heart"};
        runRangeTest("Small Range", analyzer, words, 1, 5, 500);
        runRangeTest("Medium Range", analyzer, words, 48, 88, 200);
        runRangeTest("Full-Book Range", analyzer, words, 1, 193, 50);

        System.out.println("\n--- 4. MEMORY ESTIMATION & LIMITATIONS ---");
        long total = Runtime.getRuntime().totalMemory(), free = Runtime.getRuntime().freeMemory();
        System.out.printf("Total JVM Heap Memory : ~%.2f MB%n", total / (1024.0 * 1024.0));
        System.out.printf("Current Used Memory   : ~%.2f MB (estimate)%n", (total - free) / (1024.0 * 1024.0));
        System.out.println("[NOTE] Memory measured via Runtime.getRuntime() is an empirical approximation.");
        System.out.println("[NOTE] Garbage collection timing and JVM object alignment affect memory estimates.");
        System.out.println("========================================================\n");
    }

    private static void runRangeTest(String label, TextAnalyzer analyzer, String[] words,
            int startPage, int endPage, int iterations) {
        boolean resultsMatch = true;
        for (String word : words) {
            IntList indexedLines = analyzer.searchInPageRange(word, startPage, endPage);
            IntList scannedLines = analyzer.rawSearchInPageRange(word, startPage, endPage);
            if (indexedLines.size() != scannedLines.size()) {
                resultsMatch = false;
                continue;
            }
            for (int i = 0; i < indexedLines.size(); i++) {
                if (indexedLines.get(i) != scannedLines.get(i)) {
                    resultsMatch = false; break;
                }
            }
        }

        long startInv = System.nanoTime();
        for (int i = 0; i < iterations; i++)
            for (String word : words) analyzer.searchInPageRange(word, startPage, endPage);
        long invTime = System.nanoTime() - startInv;

        long startRaw = System.nanoTime();
        for (int i = 0; i < iterations; i++)
            for (String word : words) analyzer.rawSearchInPageRange(word, startPage, endPage);
        long rawTime = System.nanoTime() - startRaw;

        int calls = words.length * iterations;
        System.out.printf(">> %s (Pages %d-%d):%n", label, startPage, endPage);
        System.out.printf("   Equivalence Check  : %s%n",
                resultsMatch ? "PASSED (100% Match)" : "FAILED");
        System.out.printf("   Inverted Index     : %.3f ms (avg: %.3f µs/query)%n", invTime / 1e6, (invTime / (double) calls) / 1000.0);
        System.out.printf("   Raw Line Scan      : %.3f ms (avg: %.3f µs/query)%n", rawTime / 1e6, (rawTime / (double) calls) / 1000.0);
        double speedup = (double) rawTime / Math.max(1, invTime);

        if (speedup >= 1.0) {
            System.out.printf("   Inverted Index Speedup: %.2fx faster%n", speedup);
        } else {
            System.out.printf("   Raw Scan Speedup: %.2fx faster%n", 1.0 / speedup);
        }
    }

    private static StrList scanVocabularyForPrefix(StrList vocabulary, String prefix) {
        StrList matches = new StrList();
        for (int i = 0; i < vocabulary.size(); i++) {
            String word = vocabulary.get(i);
            if (word.startsWith(prefix)) matches.add(word);
        }
        return matches;
    }
}
