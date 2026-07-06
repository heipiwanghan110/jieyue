from pathlib import Path

from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn


BASE = Path(r"D:\WorkGZJA")
DOCX = BASE / "捷粤科技订单与提成管理系统_系统功能确认文档.docx"
OUT = BASE / "捷粤科技订单与提成管理系统_系统功能确认文档_含截图.docx"
SHOT_DIR = BASE / "customer_confirmation_screenshots"

SCREENSHOTS = [
    ("01-login.png", "登录界面：展示账号、密码输入框和登录入口，用于确认用户进入系统前的身份校验方式。"),
    ("02-dashboard.png", "首页工作台：展示待处理订单、待订货、待开票、本月提成和最近订单行，便于管理人员快速了解业务进展。"),
    ("03-customers.png", "客户基础资料：展示客户编号、客户名称、客户别名、部门、订购人、采购联系人等维护内容。"),
    ("04-suppliers.png", "供应商资料：展示供应商名称、联系人、联系方式和默认采购信息，便于采购资料统一维护。"),
    ("05-sku.png", "SKU资料：展示客户商品ID、客户料号、内部SKU、默认供应商及价格信息，支持订单导入时匹配商品资料。"),
    ("06-orders.png", "订单管理：展示订单导入、查询、订单组归集和订单行台账，客户Excel每行进入系统后形成一条订单行。"),
    ("07-order-detail.png", "订单行详情：展示单条订单行的基础信息、供应商、状态维护、备注和附件区域，用于跟进订货、到货、送货等过程。"),
    ("08-invoice-status.png", "开票相关状态：展示订单行处于待开票等状态时的详情，后续可围绕该订单行进行开票匹配和结算处理。"),
    ("09-commission.png", "提成结算：展示结算月份、已开票金额、销售提成、客户返点和提成明细，支持计算和导出。"),
    ("10-export.png", "Excel导出：展示订单管理页面中的下载模板、导出Excel、导入Excel入口，方便客户确认数据导入导出位置。"),
    ("11-running-system.png", "系统运行首页：展示系统已正常运行并加载演示数据，可作为部署和试用环境确认界面。"),
]


def shade_cell(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_text(cell, text, bold=False, color="111827", size=9.5):
    cell.text = ""
    paragraph = cell.paragraphs[0]
    run = paragraph.add_run(text)
    run.bold = bold
    run.font.name = "Microsoft YaHei"
    run.font.size = Pt(size)
    run.font.color.rgb = RGBColor.from_string(color)
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    return paragraph


def insert_screenshot(cell, image_path, caption):
    cell.text = ""

    title = cell.paragraphs[0]
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title_run = title.add_run("【界面截图】")
    title_run.bold = True
    title_run.font.name = "Microsoft YaHei"
    title_run.font.size = Pt(10)
    title_run.font.color.rgb = RGBColor.from_string("1F4E79")
    title_run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    image_para = cell.add_paragraph()
    image_para.alignment = WD_ALIGN_PARAGRAPH.CENTER
    image_para.add_run().add_picture(str(image_path), width=Inches(5.8))

    caption_para = cell.add_paragraph()
    caption_para.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption_run = caption_para.add_run(caption)
    caption_run.font.name = "Microsoft YaHei"
    caption_run.font.size = Pt(8.5)
    caption_run.font.color.rgb = RGBColor.from_string("4B5563")
    caption_run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    shade_cell(cell, "F8FAFC")


def main():
    doc = Document(DOCX)

    screenshot_cells = []
    for table in doc.tables:
        for row in table.rows:
            for cell in row.cells:
                if "【界面截图】" in cell.text:
                    screenshot_cells.append(cell)

    if len(screenshot_cells) != len(SCREENSHOTS):
        raise RuntimeError(f"截图占位数量不匹配：文档 {len(screenshot_cells)} 个，截图 {len(SCREENSHOTS)} 张")

    for cell, (filename, caption) in zip(screenshot_cells, SCREENSHOTS):
        image_path = SHOT_DIR / filename
        if not image_path.exists():
            raise FileNotFoundError(image_path)
        insert_screenshot(cell, image_path, caption)

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
