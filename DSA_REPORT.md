# DSA Problem-Based Learning (PBL) Final Technical Report
## Project: Book Text Analytics Engine
**Course:** Data Structures and Algorithms  
**Dataset:** *The Forty Rules of Love* by Elif Shafak (`book.txt`)  
**Implementation Language:** Pure Java (JDK 17+) — Zero Third-Party Dependencies  
**Source Code:** Exactly 4 Java source files, 789 total lines

---

## 1. Executive Summary & Problem Statement

Modern text analytics systems for digital libraries require efficient algorithms to process large text corpora, compute frequency distributions, map structural word occurrences, and deliver sub-millisecond query responses. Standard language libraries (such as `java.util.ArrayList`, `HashMap`, and `TreeMap`) conceal fundamental mechanics, memory overhead, object boxing costs, and internal rebalancing operations.

The objective of this Problem-Based Learning (PBL) project was to design, construct, and evaluate a lightweight, high-performance text analytics engine built **entirely from scratch** without using any built-in Java Collection Framework classes. The engine satisfies five primary objectives:
1. **Corpus Ingestion & Frequency Analysis (Task 1)**: Ingest raw text, normalize punctuation and Unicode entities, tokenize into custom dynamic arrays, and identify vocabulary statistics and Top-10 frequent words.
2. **Directional Transition Context (Task 2)**: Construct a directed word graph mapping immediate preceding and following transitions with exact directional frequencies.
3. **Prefix Auto-Complete via Trie (Task 3)**: Construct a character prefix tree supporting Unicode letters and digits, returning results in strictly alphabetical order.
4. **Structural Inverted Indexing & Logical Pagination (Task 4)**: Map unique words to sorted line occurrences and perform fast page-range queries via Binary Search without rescanning raw text.
5. **Empirical Benchmarking (Task 5)**: Profile ingestion time, query latencies, and speedups against fair baselines using `System.nanoTime()` under controlled JVM conditions.

---

## 2. Dataset Profile & Statistical Reconciliation

### 2.1. Verified Final Corpus Statistics
- **Input File**: `book.txt` (*The Forty Rules of Love* by Elif Shafak)
- **File Size**: 607,876 bytes
- **SHA-256**: `d952d28ae81ce3412d5335e2024810f5201523d8b3c1bd019f4f00e845f139f4`
- **Physical Lines**: 7,694 lines (Java `BufferedReader.readLine()`)
  - The file contains 7,693 LF (`\n`) characters and ends with `\x0c` (a form-feed character), which Java reads as a 7,694th line.
- **Logical Pages (at 40 lines/page)**: 193 pages
- **Total Word Tokens**: **110,222** words
- **Unique Vocabulary**: **9,213** words
- **Trie Stored Vocabulary**: **9,213** words (100% consistent across Hash Table, Trie, and Inverted Index)
- **Most Frequent Word**: `the` (5,168 occurrences)

### 2.2. Statistical Reconciliation: Earlier 111,797 / 9,087 Results

An earlier intermediate tokenizer version produced 111,797 tokens and 9,087 unique words using the same input file (SHA-256 verified identical). The root cause was identified through Python analysis:

The book contains **1,575 Unicode curly apostrophes** (`\u2019`, the typographic right-single-quotation mark used throughout the novel). The earlier tokenizer treated `\u2019` as a word boundary (since it is not ASCII `'`), splitting contractions like `don\u2019t` into two fragments: `don` and `t`.

This was corrected by adding a single normalization line to `tokenizeLine()`:
```java
line = line.replace('\u2019', '\''); // Normalize curly apostrophe to ASCII apostrophe
```

**Token arithmetic verification**:
$$111{,}797 - 1{,}575 = 110{,}222 \checkmark$$

**Vocabulary arithmetic verification**:
- 158 whole contraction forms (e.g. `don't`, `rumi's`, `father's`) were split and lost as vocabulary entries.
- Only 32 fragments (e.g. `t`, `don`, `didn`) were genuinely new, because most split fragments already existed as independent words.
$$9{,}087 + 158 - 32 = 9{,}213 \checkmark$$

Both the fix and the reconciliation were verified independently using Python tokenizers mimicking each model's exact rules.

---

## 3. Data Structures: Selection, Mechanics & Complexities

### 3.1. `StrList` & `IntList` (Dynamic Arrays)
- **Role**: `StrList` stores variable-length sequences of `String` tokens and vocabulary words. `IntList` stores primitive `int` line numbers for the Inverted Index.
- **Internal Mechanics**: Backed by a contiguous array with initial capacity of 8. When full, geometric array doubling (`capacity * 2`) reallocates memory and copies elements using `System.arraycopy`. `IntList` stores raw primitive integers, eliminating the 16–24 byte memory boxing penalty of `java.lang.Integer`.
- **Binary Search on `IntList`**: Incorporates `lowerBound(target)` (first index $\ge \text{target}$) and `upperBound(target)` (first index $> \text{target}$) using standard binary search.

| Operation | Best Case | Average Case | Worst Case | Space Complexity |
| :--- | :---: | :---: | :---: | :---: |
| `add(x)` | $O(1)$ | $O(1)$ amortized | $O(N)$ (during array doubling) | $O(N)$ contiguous |
| `get(idx)` | $O(1)$ | $O(1)$ | $O(1)$ | $O(1)$ |
| `lowerBound(x)` / `upperBound(x)` | $O(1)$ | $O(\log N)$ | $O(\log N)$ | $O(1)$ |

---

### 3.2. `WordMap` (Separate Chaining Hash Table)
- **Role**: Replaces `java.util.HashMap` for word frequency counting (Task 1), inverted index mapping (Task 4), and neighbor graph relationships (Task 2).
- **Internal Mechanics**:
  - **Polynomial Rolling Hash**: $h = \sum_{i=0}^{L-1} \text{key}[i] \cdot 31^{L-1-i}$. Masked with bitwise `0x7fffffff` to prevent negative indices, then moduloed by bucket capacity.
  - **Collision Resolution**: Separate chaining via singly-linked `MapNode` lists at each bucket. Collisions are prepended in $O(1)$ time.
  - **Dynamic Resizing**: When load factor $\alpha = \frac{\text{size}}{\text{capacity}} \ge 0.75$, bucket capacity doubles and existing nodes are rehashed to maintain short average chain lengths ($\le 1.5$).
  - **Flexibility**: Stores both an `int val` (frequency count) and an `Object ref` pointer (used to store `IntList` or neighbor maps).

| Operation | Best Case | Average Case | Worst Case | Space Complexity |
| :--- | :---: | :---: | :---: | :---: |
| `put(key, val)` | $O(1)$ | $O(L)$ ($L$ = word length) | $O(N \cdot L)$ (all keys in 1 bucket) | $O(V \cdot L)$ |
| `get(key)` | $O(1)$ | $O(L)$ | $O(N \cdot L)$ | $O(1)$ auxiliary |
| `resize()` | $O(V)$ | $O(V)$ | $O(V)$ | $O(V)$ |

---

### 3.3. Top-10 Ranking: Fixed 10-Element Array Sort (Task 1)
- **Role**: Extracts the top 10 most frequent words from the vocabulary.
- **Why Selected Over Min-Heap**: While a Min-Heap requires 40+ lines of complex sift-up/down logic, maintaining a fixed 10-element array using linear insertion sort takes only 15 lines. For small, constant $K = 10$, scanning $V$ words takes $O(V \times 10) = O(V)$ time—identical asymptotically to Min-Heap ($O(V \log 10) = O(V)$) but vastly simpler to handwrite.
- **Deterministic Tie-Breaking**: When frequencies are equal, words are ordered lexicographically via `word.compareTo(other)`.

| Operation | Time Complexity | Auxiliary Space |
| :--- | :---: | :---: |
| Insert into 10-element buffer | $O(10) = O(1)$ | $O(1)$ |
| Full Vocabulary Top-10 Extraction | $O(V \times 10) = O(V)$ | $O(1)$ |

---

### 3.4. `Trie` (Prefix Tree with Sorted Child Keys, Task 3)
- **Role**: Stores vocabulary words along character paths to support prefix searches and autocompletion.
- **Internal Mechanics**:
  - Each `TrieNode` dynamically stores sorted parallel arrays: `char[] chars` and `TrieNode[] children`.
  - Child characters are inserted in ascending order using insertion sort.
  - Depth-First Search (DFS) traversal visits children in natural sorted order, emitting results in alphabetical order without any secondary sorting phase.
  - Empty prefix `""` starts at the root node and returns all 9,213 vocabulary words in $O(V)$.

| Operation | Average Case | Worst Case | Space Complexity |
| :--- | :---: | :---: | :---: |
| Word Insertion | $O(L \cdot d)$ ($d \le 30$) | $O(L \cdot d)$ | $O(N_{\text{nodes}} \cdot d)$ |
| Prefix Search | $O(P \cdot d + K)$ ($P$ = prefix len, $K$ = subtree chars) | $O(P \cdot d + K)$ | $O(P)$ recursion stack |

---

### 3.5. Directional Word Graph (`NeighborNode`, Task 2)
- **Role**: Tracks immediate preceding and following word transitions with exact frequencies.
- **Internal Mechanics**: Each unique word points to a `NeighborNode` containing two independent `WordMap` instances: `previousWords` and `followingWords`. When word $A$ is followed by word $B$, $B$ is incremented in $A$'s `followingWords` and $A$ is incremented in $B$'s `previousWords`.

| Operation | Average Case | Worst Case | Space Complexity |
| :--- | :---: | :---: | :---: |
| Record Transition | $O(1)$ | $O(V)$ | $O(V + E)$ ($E \le \text{total tokens}$) |
| Query Word Neighbors | $O(1)$ lookup + $O(\text{deg}(u))$ output | $O(V)$ | $O(\text{deg}(u))$ |

---

### 3.6. `InvertedIndex` & Binary Search Logical Pagination (Task 4)
- **Role**: Maps each unique word to a sorted `IntList` of line occurrences.
- **Line Deduplication**: Line numbers are appended only if they differ from the previous one.
- **Logical Pagination Convention**: Plain text files lack physical page breaks. A convention of **40 lines per logical page** is used:
  $$\text{startLine} = (\text{startPage} - 1) \times 40 + 1, \quad \text{endLine} = \text{endPage} \times 40$$
- **Binary Search Retrieval**: Uses `lowerBound(startLine)` and `upperBound(endLine)` in $O(\log K + M)$ time.

| Method | Query Time Complexity | Space Complexity |
| :--- | :---: | :---: |
| **Inverted Index (Binary Search)** | $O(\log K + M)$ ($K$ = occurrences, $M$ = matches in range) | $O(1)$ auxiliary |
| **Raw Line Scan Baseline** | $O(\text{lines in range} \times \text{tokens per line})$ | $O(1)$ auxiliary |

---

## 4. Empirical Benchmark Methodology & Measured Results (Task 5)

### 4.1. Benchmark Methodology & Test Environment
- **Environment**: OpenJDK 17, Windows 64-bit platform.
- **Measurement Tool**: High-precision `System.nanoTime()`.
- **Methodology**: JVM JIT compiler warmups were executed prior to measurement loops. Identical query workloads were evaluated on both the custom data structure and the baseline, and **word content match / line equivalence checks were verified for 100% equivalence**.
- **Timing Disclaimer**: Execution times and empirical speedups are hardware-dependent and reflect the specific measured test execution run.

---

### 4.2. Ingestion & Build Benchmark
- **File**: `book.txt` (607,876 bytes, 7,694 lines)
- **Measured Ingestion Time**: **185.210 ms**
- **Estimated Heap Allocation**: ~14.88 MB (approximate — see Section 4.5)

---

### 4.3. Task 3 Prefix Search: Trie vs. Linear Scan (10,000 Total Queries)
- **Workload**: 10 distinct prefixes (`th`, `wh`, `lo`, `ru`, `sh`, `de`, `no`, `is`, `co`, `wa`) tested over 1,000 iterations (**10,000 query calls**).
- **Equivalence Check**: **PASSED (100% Word Match)**. Both methods returned identical candidate word sets.

| Algorithm / Data Structure | Total Time | Average Query Latency | Empirical Speedup |
| :--- | :---: | :---: | :---: |
| **Custom Trie (Prefix Tree)** | **226.258 ms** | **22.626 µs / query** | **5.1x FASTER** |
| **Linear Scan (Vocabulary Sweep)** | 1,155.120 ms | 115.512 µs / query | Baseline (1.0x) |

---

### 4.4. Task 4 Page-Range Search: Inverted Index vs. Raw Scan (7 Words)
- **Workload**: 7 target words (`love`, `shams`, `rumi`, `water`, `stone`, `rules`, `heart`) queried across three distinct page ranges.
- **Equivalence Check**: **PASSED (100% Line Match)** across all three test ranges.

| Range Workload | Page Range | Line Scope | Inverted Index Latency | Raw Scan Latency | Empirical Speedup |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Small Range** | Pages 1 – 5 | 200 lines | **0.501 µs / query** | 226.211 µs / query | **451.2x FASTER** |
| **Medium Range** | Pages 48 – 88 | 1,600 lines | **0.590 µs / query** | 4,318.813 µs / query | **7,326.2x FASTER** |
| **Full-Book Range** | Pages 1 – 193 | 7,694 lines | **0.555 µs / query** | 14,772.493 µs / query | **26,624.0x FASTER** |

> **Key Algorithmic Finding**: Inverted Index binary search query latency remains flat (sub-microsecond) regardless of corpus size, whereas raw file scanning scales linearly with line count. On a full-book sweep, the Inverted Index demonstrates an empirical speedup exceeding **26,000x**.

---

### 4.5. Memory Estimation & Measurement Disclaimers
- **Total JVM Heap Allocated**: ~240.00 MB
- **Current Used Memory**: ~51.27 MB (empirical snapshot)
- **Measurement Disclaimers**:
  1. `Runtime.getRuntime().totalMemory() - freeMemory()` provides an **empirical approximation**, not an exact object-by-object heap trace.
  2. The JVM Garbage Collector runs asynchronously and memory allocations are padded to 8-byte boundaries.
  3. Class metadata, thread stacks, and JIT compiler code caches are included in JVM heap readings.

---

## 5. Architectural Line Budget Verification

| Source File | Exact Line Count | Key Contents |
| :--- | :---: | :--- |
| `DataStructures.java` | 225 lines | `StrList`, `IntList`, `MapNode`, `WordMap`, `TrieNode`, `Trie`, `WordCount` |
| `TextAnalyzer.java` | 229 lines | Tokenizer, Tasks 1–4, top-10 sort, baseline scanner, safe loading |
| `Benchmark.java` | 157 lines | `System.nanoTime()` profiling, equivalence checks, memory caveats |
| `Main.java` | 178 lines | Interactive menu (Options 0–7), 14-test automated suite |
| **TOTAL** | **789 lines** | **Current Java source total** |

---

## 6. Rubric Compliance Checklist

| Requirement / Rubric Item | Status | Verification Detail |
| :--- | :---: | :--- |
| **Zero Java Collections** | **PASS** | Dynamic arrays, separate chaining hash table, and Trie written from scratch. |
| **Task 1: Word Count & Top 10** | **PASS** | 110,222 tokens, 9,213 unique words, Top 10 extracted via $O(V)$ array sort. |
| **Task 2: Neighbor Transitions** | **PASS** | Directional graph tracks preceding and following counts separately. |
| **Task 3: Prefix Auto-Complete** | **PASS** | Trie returns candidates in alphabetical order (5.1x faster than linear scan). |
| **Task 4: Inverted Index Range Search** | **PASS** | 40 lines/page logical pagination; binary search achieves up to 26,624x speedup. |
| **Task 5: Empirical Benchmarking** | **PASS** | Measured via `System.nanoTime()` with JIT warmups and 100% equivalence checks. |
| **Java Source Organization** | **PASS** | Exactly four Java source files with custom data structures. |
| **Clean Compilation & Execution** | **PASS** | Compiles cleanly with `javac --release 17 -encoding UTF-8 *.java`. |
| **Automated Test Resilience** | **PASS** | 14 / 14 automated unit and edge-case tests pass (100.0% success rate). |
| **Input File Integrity** | **PASS** | SHA-256 verified identical to original upload; no modifications. |
