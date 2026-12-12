import java.util.Scanner;

public class Main {
    private static final TextAnalyzer analyzer = new TextAnalyzer();
    private static String currentBook = "book.txt";

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--test")) {
            runTests();
            return;
        }

        if (!analyzer.loadBook(currentBook)) {
            System.out.println("[ERROR] Could not load book: " + currentBook);
            return;
        }

        if (args.length > 0 && args[0].equals("--benchmark")) {
            Benchmark.runAll(analyzer, currentBook);
            return;
        }

        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.println("\n========================================");
            System.out.println("       BOOK TEXT ANALYTICS ENGINE       ");
            System.out.println("========================================");
            System.out.println("1. Load Book Dataset");
            System.out.println("2. Task 1: Word Count & Top 10 Frequent Words");
            System.out.println("3. Task 2: Neighboring Words Analysis");
            System.out.println("4. Task 3: Prefix Auto-Complete (Trie)");
            System.out.println("5. Task 4: Inverted Index Page Range Search");
            System.out.println("6. Task 5: Performance Benchmarks");
            System.out.println("7. Run Automated Edge-Case Test Suite");
            System.out.println("0. Exit");
            System.out.print("Enter choice (0-7): ");

            String choice = scanner.nextLine().trim();
            if (choice.equals("0")) { System.out.println("Exiting. Goodbye!"); break; }

            switch (choice) {
                case "1" -> {
                    System.out.print("Enter book file path (press Enter for 'book.txt'): ");
                    String path = scanner.nextLine().trim();
                    if (path.isEmpty()) path = "book.txt";
                    if (analyzer.loadBook(path)) {
                        currentBook = path;
                        System.out.printf("[SUCCESS] Ingested %,d words (%d unique) across %,d lines.%n",
                                analyzer.getTotalWords(), analyzer.getUniqueWords(), analyzer.totalLines);
                    } else System.out.println("[ERROR] Failed to load file: " + path);
                }
                case "2" -> {
                    System.out.println("\n--- TASK 1: WORD COUNT & TOP 10 FREQUENT WORDS ---");
                    System.out.printf("Total Tokens Parsed   : %,d words%n", analyzer.getTotalWords());
                    System.out.printf("Unique Vocabulary     : %,d words%n", analyzer.getUniqueWords());
                    System.out.println("\nTop 10 Most Frequent Words:");
                    WordCount[] top = analyzer.getTop10Words();
                    for (int i = 0; i < top.length && top[i] != null; i++) {
                        System.out.printf("%2d. %-15s : %,d%n", i + 1, top[i].word, top[i].count);
                    }
                }
                case "3" -> {
                    System.out.println("\n--- TASK 2: NEIGHBORING WORDS ANALYSIS ---");
                    System.out.print("Enter target word: ");
                    String word = scanner.nextLine().trim();
                    WordCount[] prevWords = analyzer.getNeighbors(word, false);
                    WordCount[] nextWords = analyzer.getNeighbors(word, true);
                    System.out.printf("Preceding words to '%s' (%d distinct):%n",
                            word, prevWords.length);
                    printNeighbors(prevWords, "<-");
                    System.out.printf("Following words to '%s' (%d distinct):%n",
                            word, nextWords.length);
                    printNeighbors(nextWords, "->");
                }
                case "4" -> {
                    System.out.println("\n--- TASK 3: PREFIX AUTO-COMPLETE (TRIE) ---");
                    System.out.print("Enter prefix (or press Enter for complete vocabulary): ");
                    String prefix = scanner.nextLine().trim();
                    StrList matches = analyzer.getWordsWithPrefix(prefix);
                    System.out.printf("Found %,d words with prefix '%s':%n", matches.size(), prefix);
                    for (int i = 0; i < matches.size(); i++)
                        System.out.printf("  %d. %s%n", i + 1, matches.get(i));
                }
                case "5" -> {
                    System.out.println("\n--- TASK 4: INVERTED INDEX PAGE RANGE SEARCH ---");
                    System.out.print("Enter word to locate: ");
                    String word = scanner.nextLine().trim();
                    int[] pages = readPageRange(scanner);
                    if (pages == null) break;
                    int startPage = pages[0];
                    int endPage = pages[1];
                    IntList matchingLines = analyzer.searchInPageRange(word, startPage, endPage);
                    System.out.printf("Found %,d matching lines on pages %d-%d (lines %d-%d):%n",
                            matchingLines.size(), startPage, endPage,
                            (startPage - 1) * TextAnalyzer.LINES_PER_PAGE + 1,
                            endPage * TextAnalyzer.LINES_PER_PAGE);
                    for (int i = 0; i < matchingLines.size(); i++) {
                        int line = matchingLines.get(i);
                        System.out.printf("  Line %d (Page %d)%n", line, (line - 1) / 40 + 1);
                    }
                }
                case "6" -> Benchmark.runAll(analyzer, currentBook);
                case "7" -> runTests();
                default -> System.out.println("[ERROR] Invalid selection.");
            }
        }
    }

    private static void runTests() {
        System.out.println("\n========================================================");
        System.out.println("          AUTOMATED EDGE-CASE TEST SUITE                ");
        System.out.println("========================================================");
        int passed = 0;

        passed += test(!new TextAnalyzer().loadBook("non_existent.xyz"), "01", "Missing file handled safely");
        passed += test(analyzer.tokenizeLine("   \t  \n  ").size() == 0, "02", "Whitespace-only yields 0 tokens");
        StrList norm = analyzer.tokenizeLine("Love LOVE love!");
        passed += test(norm.size() == 3 && norm.get(0).equals("love"), "03", "Case and punctuation normalized");
        StrList trk = analyzer.tokenizeLine("Aşk Şems Mevlânâ");
        passed += test(trk.size() == 3 && trk.get(0).equals("aşk"), "04", "Unicode Turkish letters preserved");
        StrList dig = analyzer.tokenizeLine("40 rules in 1244 A.D.");
        passed += test(dig.contains("40") && dig.contains("1244"), "05", "Digit tokens preserved");

        Trie t = new Trie();
        t.insert("apple"); t.insert("apply"); t.insert("banana");
        passed += test(t.getWordsWithPrefix("").size() == 3, "06", "Empty prefix returns entire vocabulary");
        passed += test(t.getWordsWithPrefix("zebra").size() == 0, "07", "Missing prefix returns empty list");
        StrList tOrder = t.getWordsWithPrefix("app");
        passed += test(tOrder.size() == 2 && tOrder.get(0).equals("apple"), "08", "Trie outputs alphabetical order");

        WordMap map = new WordMap();
        for (int i = 0; i < 200; i++) map.put("key" + i, i);
        passed += test(map.size() == 200 && map.get("key199") == 199, "09", "WordMap handles 200 keys and resizes");

        IntList il = new IntList();
        il.add(5); il.add(5); il.add(10);
        passed += test(il.lowerBound(5) == 0 && il.upperBound(5) == 2, "10", "Binary search lower/upperBound verified");
        passed += test(analyzer.searchInPageRange("love", 10, 5).size() == 0, "11", "Invalid page range (start > end)");
        passed += test(analyzer.getFrequency(null) == 0, "12", "Null frequency query handled safely");
        passed += test(analyzer.getNeighbors(null, true).length == 0, "13", "Null neighbor query handled safely");
        passed += test(analyzer.searchInPageRange("love", Integer.MAX_VALUE, Integer.MAX_VALUE).size() == 0,
                "14", "Out-of-book range handled safely");

        System.out.println("--------------------------------------------------------");
        System.out.printf("RESULT: %d / 14 TESTS PASSED (%.1f%% Success Rate)%n",
                passed, (passed * 100.0) / 14);
        System.out.println("========================================================\n");
    }

    private static void printNeighbors(WordCount[] neighbors, String arrow) {
        for (int index = 0; index < neighbors.length; index++) {
            System.out.printf("  %s %-15s : %,d times%n",
                    arrow, neighbors[index].word, neighbors[index].count);
        }
    }

    private static int[] readPageRange(Scanner scanner) {
        try {
            System.out.print("Start Page: ");
            int startPage = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("End Page: ");
            int endPage = Integer.parseInt(scanner.nextLine().trim());
            if (startPage < 1 || endPage < 1 || startPage > endPage) {
                System.out.println("[ERROR] Enter positive pages with Start Page <= End Page.");
                return null;
            }
            return new int[] {startPage, endPage};
        } catch (NumberFormatException e) {
            System.out.println("[ERROR] Pages must be whole numbers.");
            return null;
        }
    }

    private static int test(boolean condition, String id, String desc) {
        System.out.printf("[%s %s] %s%n", condition ? "PASS" : "FAIL", id, desc);
        return condition ? 1 : 0;
    }
}
