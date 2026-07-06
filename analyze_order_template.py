from pathlib import Path
import json

from openpyxl import load_workbook
from openpyxl.utils import get_column_letter


INPUT = Path(r"C:/Users/Administrator/Desktop/广州捷粤项目/订单管理系统格式(2).xlsx")
OUT = Path(r"D:/WorkGZJA/extracted_order_template/template_analysis.json")


def v(cell):
    value = cell.value
    if value is None:
        return ""
    return str(value).replace("\n", " ").strip()


def read_row(ws, row, start=2, end=None):
    end = end or ws.max_column
    result = []
    for col in range(start, end + 1):
        text = v(ws.cell(row, col))
        if text:
            result.append({"col": col, "letter": get_column_letter(col), "name": text})
    return result


def main():
    wb = load_workbook(INPUT, data_only=False)
    ws = wb.worksheets[1]
    target_headers = read_row(ws, 3, 2, 50)
    current_blocks = []
    for row in [10, 15, 21, 27, 34, 42, 48, 54]:
        current_blocks.append({
            "header_row": row,
            "headers": read_row(ws, row, 2, 50),
            "sample_row": read_row(ws, row + 1, 2, 50),
        })
    analysis = {
        "target_template": target_headers,
        "current_template_blocks": current_blocks,
    }
    OUT.write_text(json.dumps(analysis, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(analysis, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
