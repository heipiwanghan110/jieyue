from pathlib import Path
import json

from openpyxl import load_workbook


INPUT = Path(r"C:/Users/Administrator/Desktop/广州捷粤项目/订单管理系统格式(2).xlsx")
OUT_DIR = Path(r"D:/WorkGZJA/extracted_order_template")


def cell_value(v):
    if v is None:
        return ""
    return str(v).strip()


def sheet_snapshot(ws):
    merged = [str(rng) for rng in ws.merged_cells.ranges]
    rows = []
    for r in range(1, ws.max_row + 1):
        vals = [cell_value(ws.cell(r, c).value) for c in range(1, ws.max_column + 1)]
        if any(vals):
            rows.append({"row": r, "values": vals})
    return {
        "title": ws.title,
        "max_row": ws.max_row,
        "max_column": ws.max_column,
        "merged_cells": merged,
        "rows": rows,
    }


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    wb = load_workbook(INPUT, data_only=False)
    summary = {
        "file": str(INPUT),
        "sheets": [
            {
                "index": idx + 1,
                "title": ws.title,
                "max_row": ws.max_row,
                "max_column": ws.max_column,
                "merged_cells": [str(rng) for rng in ws.merged_cells.ranges],
            }
            for idx, ws in enumerate(wb.worksheets)
        ],
    }
    (OUT_DIR / "workbook_summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    for idx, ws in enumerate(wb.worksheets, start=1):
        snap = sheet_snapshot(ws)
        (OUT_DIR / f"sheet_{idx}_{ws.title}.json").write_text(json.dumps(snap, ensure_ascii=False, indent=2), encoding="utf-8")
        lines = [f"# Sheet {idx}: {ws.title}", f"rows={ws.max_row}, cols={ws.max_column}", ""]
        if snap["merged_cells"]:
            lines.append("Merged cells:")
            lines.extend(f"- {x}" for x in snap["merged_cells"])
            lines.append("")
        for row in snap["rows"]:
            compact = " | ".join(row["values"]).rstrip(" |")
            lines.append(f"{row['row']}: {compact}")
        (OUT_DIR / f"sheet_{idx}_{ws.title}.txt").write_text("\n".join(lines), encoding="utf-8")
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
