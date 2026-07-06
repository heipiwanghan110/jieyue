from pathlib import Path
from docx import Document


DOC = Path("D:/WorkGZJA/捷粤科技订单与提成系统详细设计说明书.docx")


def main():
    doc = Document(DOC)
    headings = [p.text.strip() for p in doc.paragraphs if p.style.name.startswith("Heading") and p.text.strip()]
    non_empty = [p.text.strip() for p in doc.paragraphs if p.text.strip()]
    print(f"file={DOC}")
    print(f"paragraphs={len(doc.paragraphs)}")
    print(f"non_empty_paragraphs={len(non_empty)}")
    print(f"tables={len(doc.tables)}")
    print("headings:")
    for h in headings:
        print(f"- {h}")

    required = [
        "一、文档目标与设计结论",
        "三、总体技术架构",
        "四、角色权限设计",
        "五、核心业务流程设计",
        "六、数据模型详细设计",
        "七、核心计算规则",
        "八、接口与页面设计",
        "十一、测试与验收设计",
        "十三、风险与待确认事项",
    ]
    missing = [x for x in required if x not in headings]
    if missing:
        raise SystemExit(f"missing headings: {missing}")
    if len(doc.tables) < 15:
        raise SystemExit("table count lower than expected")
    print("audit=ok")


if __name__ == "__main__":
    main()
