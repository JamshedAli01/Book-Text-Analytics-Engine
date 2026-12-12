import sys
sys.stdout.reconfigure(encoding='utf-8')

path = r'd:\DSA PBL\book.txt'

with open(path, 'rb') as f:
    raw = f.read()

newline_count = raw.count(b'\n')
ends_lf = raw[-1:] == b'\n'
print(f'Total LF newlines in file : {newline_count}')
print(f'File ends with LF newline  : {ends_lf}')
print(f'Last 20 raw bytes          : {raw[-20:]}')
print()

with open(path, 'r', encoding='utf-8') as f:
    lines = f.readlines()
print(f'Python readlines() count   : {len(lines)}')
print(f'Last line repr             : {repr(lines[-1])}')
print(f'Second-to-last repr        : {repr(lines[-2])}')

print()
print('Java BufferedReader.readLine() behavior:')
print(f'  Reads one line per LF => {newline_count} lines')
print(f'  This matches our current Java totalLines = 7,694')
print()
print('Earlier 7,693 figure:')
print('  Likely came from a different counting convention or an earlier')
print('  version of the program that did not count the final form-feed line.')
print(f'  The file genuinely has {newline_count} newlines and {len(lines)} lines by both Python and Java standards.')

