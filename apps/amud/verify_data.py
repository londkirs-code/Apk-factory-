"""Verify installed titles, with their order and page boundaries, against StudyKit v4."""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).parent
assets = ROOT / "assets"
expected = json.loads((ROOT / "reference" / "catalog-checks.json").read_text())
books = json.loads((assets / "index.json").read_text())
assert len(books) == len(expected) == 37
for number, (book, source) in enumerate(zip(books, expected)):
    name, _, _, book_id, chapters, index = book
    titles = json.loads((assets / f"{number}.json").read_text())
    assert book_id == source["id"] and name == source["title_he"]
    assert len(titles) == len(index) == source["amud_count"]
    content = {}
    for (ref, count, perakim, status), headings in zip(index, titles):
        assert ref not in content and count == len(headings)
        assert all(isinstance(h, str) and h.strip() for h in headings)
        assert all(1 <= p <= len(chapters) for p in perakim)
        content[ref] = headings
    raw = json.dumps(content, ensure_ascii=False, separators=(",", ":")).encode()
    assert hashlib.sha256(raw).hexdigest() == source["content_digest"], name
    assert sum(map(len, titles)) == source["counted_tosafot"], name
print(sum(x["amud_count"] for x in expected), "pages,", sum(x["counted_tosafot"] for x in expected), "headings")
