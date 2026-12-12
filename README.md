<div align="center">

# 📚 Book Text Analytics Engine

### 🧠 Data Structures & Algorithms Project-Based Learning Assignment

**Third Semester · Java 17 · Console Application**

Explore a book's vocabulary with custom-built data structures — no Java collection classes in the core analysis.

</div>

---

## 🌟 About the project

This project was developed as a **third-semester DSA Project-Based Learning (PBL) assignment**. It reads a plain-text book and turns it into a small searchable corpus. The aim is to apply data-structure and algorithm concepts to a practical problem, and to make the implementation straightforward to run, inspect, and explain.

The analysis uses custom dynamic arrays, a hash table, a trie, and an inverted index. The included `book.txt` dataset is *The Forty Rules of Love*. Plain-text pages are not available in the source file, so page searches use a documented convention of **40 lines per logical page**.

## ✨ Features

| Feature | What it does | Main technique |
| --- | --- | --- |
| Word statistics | Counts tokens and unique words; shows the top 10 | Custom hash table and fixed-size sorted array |
| Word neighbors | Lists words that occur immediately before or after a query | Directional neighbor maps |
| Prefix autocomplete | Finds vocabulary words matching a prefix in alphabetical order | Trie with sorted children |
| Page-range search | Finds the lines containing a word within a page range | Inverted index and binary search |
| Performance benchmarks | Compares selected custom-structure queries with scan-based baselines | `System.nanoTime()` |
| Automated checks | Runs 14 built-in edge-case checks | Test option in the application |

## 🧩 Data structures in the implementation

- **`StrList` and `IntList`** — resizable arrays for strings and primitive integers.
- **`WordMap`** — a hash table using separate chaining and resizing.
- **`Trie`** — stores vocabulary prefixes and visits children in sorted order.
- **Neighbor maps** — maintain separate preceding-word and following-word counts.
- **Inverted index** — maps each word to the sorted line numbers where it occurs. A line is recorded once per word, even if that word repeats on the line.

The application code avoids Java Collection Framework types such as `ArrayList` and `HashMap` for these core structures. Standard Java APIs are still used for file input, strings, and console interaction.

## 📂 Project layout

```text
.
├── Main.java             # Interactive menu, command-line modes, built-in checks
├── TextAnalyzer.java     # Book loading, tokenization, and analysis operations
├── DataStructures.java   # Custom lists, hash table, trie, and word-count model
├── Benchmark.java        # Timing comparisons and equivalence checks
├── book.txt              # Input text dataset
├── DSA_REPORT.md         # Technical report and analysis
├── PBL_Report_Output.txt # Sample analysis output
├── .gitignore            # Ignore rules for generated files
└── .vscode/              # VS Code launch and build configuration
```

## ⚙️ Requirements

- **JDK 17 or later**
- A terminal, or Visual Studio Code (optional)
- No third-party libraries or build tools

## 🚀 Build and run

Run these commands from the project directory:

```bash
# Compile the Java sources with UTF-8 input/output support
javac --release 17 -encoding UTF-8 *.java

# Start the interactive menu
java -Dfile.encoding=UTF-8 Main
```

The application loads `book.txt` when it starts. To analyze a different text file, choose **1. Load Book Dataset** from the menu and enter its path.

### 💻 Command-line modes

```bash
# Run the built-in checks
java -Dfile.encoding=UTF-8 Main --test

# Run the benchmark suite
java -Dfile.encoding=UTF-8 Main --benchmark
```

In Visual Studio Code, use **Run and Debug** (or press **F5**) with the included launch configuration.

## 🎛️ Menu guide

| Option | Action |
| --- | --- |
| 1 | Load `book.txt` or another text file |
| 2 | Display token count, vocabulary size, and the 10 most frequent words |
| 3 | Query preceding and following words |
| 4 | Search the vocabulary by prefix |
| 5 | Find matching lines within a logical page range |
| 6 | Run performance benchmarks |
| 7 | Run the built-in checks |
| 0 | Exit |

## 📊 Algorithms and complexity

Let **V** be the vocabulary size, **K** the number of indexed occurrences for a queried word, **M** the number of matches returned, **P** the prefix length, **d** the maximum number of children per trie node, and **S** the number of trie nodes visited while collecting matches.

| Operation | Expected time | Notes |
| --- | --- | --- |
| Hash-table lookup / update | O(1) average | O(V) worst case with severe collisions |
| Dynamic-array append | O(1) amortized | O(N) when resizing |
| Top-10 extraction | O(V) | Keeps at most 10 entries while scanning vocabulary |
| Trie prefix lookup | O(P · d + S) | Child lookup scans sorted child arrays; traversal produces alphabetical results |
| Inverted-index page-range search | O(log K + M) | Binary-searches the occurrence list, then returns matches |

These are algorithmic estimates; actual timing depends on the dataset and runtime environment. Benchmark results are empirical and are not guarantees of speedup.

## 📖 Dataset notes

The included dataset has **7,694 physical lines**. The report records **110,222 tokens**, **9,213 unique words**, and **193 logical pages** at 40 lines per page. These counts depend on the implementation's tokenization rules, including lowercasing and retaining letters, digits, internal hyphens, and apostrophes.

## 🎓 Learning outcomes

This assignment demonstrates how to:

- implement dynamic arrays and a separate-chaining hash table;
- model word transitions with directional maps;
- build a trie for prefix queries;
- use an inverted index and binary search for range retrieval;
- compare custom algorithms with simple baselines; and
- explain time/space trade-offs using a real text dataset.
