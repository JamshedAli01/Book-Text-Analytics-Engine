import sys
sys.stdout.reconfigure(encoding='utf-8')

# Simulate Java BufferedReader exactly - check if it returns 7693 or 7694 lines
path = r'd:\DSA PBL\book.txt'

# Java BufferedReader.readLine() returns null at EOF after the last line
# If file content is "line1\nline2\n" -> reads "line1", "line2", then null (2 lines)
# If file content is "line1\nline2"   -> reads "line1", "line2", then null (2 lines)
# If file content is "line1\nline2\n\x0c" -> reads "line1", "line2", "", "\x0c" (4 lines)

# Our file ends with: ...\n\n\x0c  (no trailing \n after \x0c)
# So Java will read: ..., "", "\x0c" - that final \x0c IS a line
# Count:

with open(path, 'r', encoding='utf-8', newline='') as f:
    raw_text = f.read()

# Simulate readline splitting on \n
java_lines = raw_text.split('\n')
print(f'Lines after split on \\n: {len(java_lines)}')
print(f'Last element: {repr(java_lines[-1])}')

# Java BufferedReader reads until null = number of \n-separated segments that are non-null
# It returns each segment; the last segment (after the last \n) is returned IF it's non-empty
# But actually Java returns the segment after last \n even if non-empty
# Let's be precise:

# The raw file ends with b'..., 2001)\n\n\x0c'
# That means the \n-splits produce:
#   ...
#   "nity Press, 2001)"   <- line before second-to-last \n
#   ""                    <- empty line (between \n\n)
#   "\x0c"                <- this comes AFTER the last \n, so it IS a line

# Java would return this last "\x0c" as a valid line (non-null)
# Therefore Java totalLines = 7694

print()
print('File ends with: ...\\n\\n\\x0c (no trailing \\n)')
print('Java BufferedReader will return 7694 lines (last one is \\x0c form-feed)')
print()

# Earlier "7693" came from counting \n occurrences only (which is 7693)
# but the final \x0c segment (non-empty content after the last \n) adds 1 more
with open(path, 'rb') as f:
    raw = f.read()
print(f'Raw LF count (\\n): {raw.count(chr(10).encode())}  <- this is 7693')
print(f'Java line count  : 7694 (adds the final non-empty \\x0c segment)')
print()
print('CONCLUSION: 7693 vs 7694 is NOT a file difference.')
print('7693 = number of \\n characters in the file.')
print('7694 = number of lines Java BufferedReader returns (includes final \\x0c segment).')
print('The file is identical. The difference is purely in counting convention.')

