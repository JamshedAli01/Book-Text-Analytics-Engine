import sys

sys.stdout.reconfigure(encoding='utf-8')

# Model A: Pre-normalizes typographic chars before tokenizing (the old approach)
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
            if w:
                tokens.append(w)
            sb = []
    w = clean_word(''.join(sb))
    if w:
        tokens.append(w)
    return tokens

# Model B: Current Java tokenizer - no pre-normalization, only ASCII ' and -
def tokenize_b(line):
    tokens, sb = [], []
    for c in line:
        if c.isalpha() or c.isdigit() or c == '-' or c == "'":
            sb.append(c.lower())
        else:
            w = clean_word(''.join(sb))
            if w:
                tokens.append(w)
            sb = []
    w = clean_word(''.join(sb))
    if w:
        tokens.append(w)
    return tokens

freqA, freqB = {}, {}
total_a, total_b = 0, 0

with open('book.txt', 'r', encoding='utf-8') as f:
    for line in f:
        for tok in tokenize_a(line):
            freqA[tok] = freqA.get(tok, 0) + 1
            total_a += 1

with open('book.txt', 'r', encoding='utf-8') as f:
    for line in f:
        for tok in tokenize_b(line):
            freqB[tok] = freqB.get(tok, 0) + 1
            total_b += 1

print("=== MODEL A (pre-normalize curly apostrophes) ===")
print(f"  Total tokens   : {total_a}")
print(f"  Unique vocab   : {len(freqA)}")
print()
print("=== MODEL B (current Java tokenizer) ===")
print(f"  Total tokens   : {total_b}")
print(f"  Unique vocab   : {len(freqB)}")
print()
print(f"Token delta      : {total_b - total_a:+d}")
print(f"Vocab delta      : {len(freqB) - len(freqA):+d}")

# --- Vocabulary comparison ---
only_in_A = {w: freqA[w] for w in freqA if w not in freqB}
only_in_B = {w: freqB[w] for w in freqB if w not in freqA}
freq_changed = {w: (freqA[w], freqB[w]) for w in freqA if w in freqB and freqA[w] != freqB[w]}

print(f"\n=== VOCABULARY DIFFERENCES ===")
print(f"Words ONLY in A (vanish in B)   : {len(only_in_A)}")
print(f"Words ONLY in B (new in B)      : {len(only_in_B)}")
print(f"Words in both but freq changed  : {len(freq_changed)}")
print(f"\nNet vocab change = {len(only_in_B)} new - {len(only_in_A)} lost = {len(only_in_B) - len(only_in_A)}")

# Examples: words lost (in A, not in B) - these had apostrophes
print("\n--- Sample words ONLY in Model A (contractions merged by curly apostrophe) ---")
only_a_sorted = sorted(only_in_A.items(), key=lambda x: -x[1])
for w, f in only_a_sorted[:25]:
    print(f"  '{w}' (freq={f})")

# Examples: words new (in B, not in A) - fragments from split contractions
print("\n--- Sample words ONLY in Model B (fragments from split curly apostrophes) ---")
only_b_sorted = sorted(only_in_B.items(), key=lambda x: -x[1])
for w, f in only_b_sorted[:25]:
    print(f"  '{w}' (freq={f})")

# Reconstruct what split to what
print("\n--- Top 15 contractions split by Model B (curly apostrophe = delimiter) ---")
count = 0
with open('book.txt', 'r', encoding='utf-8') as f:
    seen = {}
    for line in f:
        for i, c in enumerate(line):
            if c == '\u2019':
                # Find surrounding word
                j = i - 1
                while j >= 0 and (line[j].isalpha() or line[j].isdigit()): j -= 1
                k = i + 1
                while k < len(line) and (line[k].isalpha() or line[k].isdigit()): k += 1
                fragment = line[j+1:k]
                if fragment and fragment not in seen:
                    seen[fragment] = 0
                seen[fragment] = seen.get(fragment, 0) + 1

seen_sorted = sorted(seen.items(), key=lambda x: -x[1])
for w, f in seen_sorted[:15]:
    left = w.split('\u2019')[0].lower().strip()
    right = w.split('\u2019')[1].lower().strip() if '\u2019' in w else ''
    if left and right:
        print(f"  '{w.lower()}' (x{f}) -> '{left}' + '{right}'")

# Token accounting
print(f"\n=== TOKEN ACCOUNTING ===")
# Each curly apostrophe in a contraction that is split creates 1 extra token
# because 1 merged token (e.g. don't) becomes 2 tokens (don + t)
# Count how many curly apostrophes actually split tokens
splits = 0
with open('book.txt', 'r', encoding='utf-8') as f:
    for line in f:
        # count u2019 that are flanked by letters/digits on both sides
        for i, c in enumerate(line):
            if c == '\u2019':
                left_ok = i > 0 and (line[i-1].isalpha() or line[i-1].isdigit())
                right_ok = i + 1 < len(line) and (line[i+1].isalpha() or line[i+1].isdigit())
                if left_ok and right_ok:
                    splits += 1

print(f"Curly apostrophes flanked by letters on both sides: {splits}")
print(f"Each such split adds +1 token => expected delta = +{splits}")
print(f"Actual delta = {total_b - total_a}")

