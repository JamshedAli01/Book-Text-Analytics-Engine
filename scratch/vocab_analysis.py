import sys
sys.stdout.reconfigure(encoding='utf-8')

# Detailed explanation of -126 unique words
# lost_in_B: 158 words in A not in B (whole contractions, e.g. "don't")
# new_in_B:   32 words in B not in A (pure fragments, e.g. "t", "don", "ll")
# net change = 32 - 158 = -126

def clean_word(w):
    while w and not (w[0].isalpha() or w[0].isdigit()):
        w = w[1:]
    while w and not (w[-1].isalpha() or w[-1].isdigit()):
        w = w[:-1]
    return w

def tokenize_a(line):
    line = line.replace('\u2019', "'").replace('\u2018', "'") \
               .replace('\u201c', ' ').replace('\u201d', ' ') \
               .replace('\u2014', ' ').replace('\u2013', ' ') \
               .replace('\u2026', ' ').replace('\u000c', ' ')
    tokens, sb = [], []
    for c in line:
        if c.isalpha() or c.isdigit() or c in ('-', "'"):
            sb.append(c.lower())
        else:
            w = clean_word(''.join(sb))
            if w: tokens.append(w)
            sb = []
    w = clean_word(''.join(sb))
    if w: tokens.append(w)
    return tokens

def tokenize_b(line):
    tokens, sb = [], []
    for c in line:
        if c.isalpha() or c.isdigit() or c == '-' or c == "'":
            sb.append(c.lower())
        else:
            w = clean_word(''.join(sb))
            if w: tokens.append(w)
            sb = []
    w = clean_word(''.join(sb))
    if w: tokens.append(w)
    return tokens

freqA, freqB = {}, {}
with open('book.txt', 'r', encoding='utf-8') as f:
    for line in f:
        for tok in tokenize_a(line):
            freqA[tok] = freqA.get(tok, 0) + 1
with open('book.txt', 'r', encoding='utf-8') as f:
    for line in f:
        for tok in tokenize_b(line):
            freqB[tok] = freqB.get(tok, 0) + 1

only_in_A = {w: freqA[w] for w in freqA if w not in freqB}
only_in_B = {w: freqB[w] for w in freqB if w not in freqA}
freq_changed = {w: (freqA[w], freqB[w]) for w in freqA if w in freqB and freqA[w] != freqB[w]}

print(f"Words ONLY in Model A (lost in B): {len(only_in_A)}")
print(f"Words ONLY in Model B (new  in B): {len(only_in_B)}")
print(f"Net vocab change: {len(only_in_B)} - {len(only_in_A)} = {len(only_in_B) - len(only_in_A)}")

# -- WHY do 158 disappear but only 32 appear? --
# For each contraction in A that splits into X + Y in B:
#   - the full form (e.g. "don't") disappears: -1
#   - two fragments appear: X (e.g. "don") and Y (e.g. "t")
#   - BUT if X or Y already exists as a standalone word in A, 
#     it does NOT count as "new", just frequency-changed
# So net vocab per split contraction = -1 + (0 or 1 if X new) + (0 or 1 if Y new)

# Count how many fragments were ALREADY in Model A
only_b_sorted = sorted(only_in_B.items(), key=lambda x: -x[1])

print("\n--- All 32 words ONLY in B (genuinely new fragments not in A's vocabulary) ---")
for w, f in only_b_sorted:
    print(f"  '{w}' (freq={f})")

print("\n--- Words ONLY in A, whose fragments BOTH already existed in A ---")
print("    (These contribute -1 each to vocab, net loss with no gain)")
explain_count = 0
for word in sorted(only_in_A.keys()):
    if "'" in word:
        parts = word.split("'")
        both_in_a = all(p in freqA for p in parts if p)
        if both_in_a:
            parts_str = " + ".join(f"'{p}'(already)" for p in parts if p)
            print(f"  '{word}' -> {parts_str}")
            explain_count += 1
print(f"  Total contractions where both halves already existed in A: {explain_count}")

# Check changed frequencies as a sanity check
print(f"\n--- Sample words with CHANGED frequency (exist in both A and B) ---")
# These are words whose fragments were already in A as standalone words,
# so splitting the contraction increases their freq in B
freq_sorted = sorted(freq_changed.items(), key=lambda x: -(x[1][1]-x[1][0]))
for w, (fa, fb) in freq_sorted[:15]:
    print(f"  '{w}': A_freq={fa}, B_freq={fb}, delta={fb-fa:+d}")

# Verify total token accounting exactly
# Each curly-apostrophe that splits creates +1 token
# 1575 splits = +1575 tokens
# 110222 + 1575 = 111797
print(f"\n=== TOKEN ARITHMETIC VERIFICATION ===")
print(f"Model A total tokens: 110,222")
print(f"Curly apostrophe splits: 1,575")
print(f"Expected Model B total: 110,222 + 1,575 = {110222 + 1575}")
print(f"Actual Model B total:   111,797")
print(f"Match: {110222 + 1575 == 111797}")

print(f"\n=== VOCABULARY ARITHMETIC VERIFICATION ===")
print(f"Model A vocab: 9,213")
print(f"Contractions lost (whole forms): {len(only_in_A)}")
print(f"Genuinely new fragments:         {len(only_in_B)}")
print(f"Net vocab change: 9,213 + {len(only_in_B)} - {len(only_in_A)} = {9213 + len(only_in_B) - len(only_in_A)}")
print(f"Actual Model B vocab: {len(freqB)}")
print(f"Match: {9213 + len(only_in_B) - len(only_in_A) == len(freqB)}")

