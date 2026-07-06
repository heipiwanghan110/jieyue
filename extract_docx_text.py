from pathlib import Path
import sys

from docx import Document


def iter_block_text(doc: Document):
    for para in doc.paragraphs:
        text = para.text.strip()
        if text:
            yield text

    for table_index, table in enumerate(doc.tables, start=1):
        yield f"\n[表格 {table_index}]"
        for row in table.rows:
            cells = [cell.text.strip().replace("\n", " / ") for cell in row.cells]
            if any(cells):
                yield " | ".join(cells)


def main():
    out_dir = Path(sys.argv[1])
    out_dir.mkdir(parents=True, exist_ok=True)
    for raw_path in sys.argv[2:]:
        path = Path(raw_path)
        doc = Document(path)
        text = "\n".join(iter_block_text(doc))
        target = out_dir / f"{path.stem}.txt"
        target.write_text(text, encoding="utf-8")
        print(f"{path} -> {target} ({len(text)} chars)")


if __name__ == "__main__":
    main()
