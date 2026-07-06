from copy import deepcopy
from pathlib import Path
import re

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor
from docx.text.paragraph import Paragraph


SRC = Path(r"D:\vpn\docment\ServerTrunk\Y一派直驱\开发项目\3方案阶段\WMS对接\WMS对接接口操作手册.docx")
OUT = Path(r"D:\WorkGZJA\WMS对接接口操作手册_格式优化版.docx")

FONT_CN = "Microsoft YaHei"
FONT_CODE = "Consolas"
COLOR_TITLE = "0B2545"
COLOR_H1 = "1F4D78"
COLOR_H2 = "2E74B5"
COLOR_MUTED = "64748B"
COLOR_BORDER = "D9E2EC"
COLOR_CODE_BG = "F4F7FA"


def set_run_font(run, font_name=FONT_CN, size=None, bold=None, color=None):
    run.font.name = font_name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), font_name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if color:
        run.font.color.rgb = RGBColor.from_string(color)


def set_paragraph_shading(paragraph, fill):
    ppr = paragraph._p.get_or_add_pPr()
    shd = ppr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        ppr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_paragraph_border_bottom(paragraph, color=COLOR_BORDER, size="8", space="4"):
    ppr = paragraph._p.get_or_add_pPr()
    pbdr = ppr.find(qn("w:pBdr"))
    if pbdr is None:
        pbdr = OxmlElement("w:pBdr")
        ppr.append(pbdr)
    bottom = pbdr.find(qn("w:bottom"))
    if bottom is None:
        bottom = OxmlElement("w:bottom")
        pbdr.append(bottom)
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), size)
    bottom.set(qn("w:space"), space)
    bottom.set(qn("w:color"), color)


def clear_paragraph(paragraph):
    for child in list(paragraph._p):
        paragraph._p.remove(child)


def has_drawing(paragraph):
    return bool(paragraph._p.xpath(".//w:drawing"))


def insert_paragraph_after(paragraph, text="", style=None):
    new_p = OxmlElement("w:p")
    paragraph._p.addnext(new_p)
    new_para = Paragraph(new_p, paragraph._parent)
    if text:
        new_para.add_run(text)
    if style:
        new_para.style = style
    return new_para


def get_or_create_paragraph_style(doc, name):
    try:
        return doc.styles[name]
    except KeyError:
        return doc.styles.add_style(name, WD_STYLE_TYPE.PARAGRAPH)


def apply_document_styles(doc):
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.0)
    section.bottom_margin = Cm(2.0)
    section.left_margin = Cm(2.0)
    section.right_margin = Cm(2.0)
    section.header_distance = Cm(1.1)
    section.footer_distance = Cm(1.1)

    normal = doc.styles["Normal"]
    normal.font.name = FONT_CN
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), FONT_CN)
    normal.font.size = Pt(10.5)
    normal.font.color.rgb = RGBColor.from_string("1F2937")
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.25

    for style_name, size, color, before, after in [
        ("WMS Heading 1", 16, COLOR_H1, 18, 10),
        ("WMS Heading 2", 13, COLOR_H2, 14, 7),
        ("WMS Heading 3", 12, COLOR_H1, 10, 5),
    ]:
        style = get_or_create_paragraph_style(doc, style_name)
        style.font.name = FONT_CN
        style._element.rPr.rFonts.set(qn("w:eastAsia"), FONT_CN)
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor.from_string(color)
        style.paragraph_format.space_before = Pt(before)
        style.paragraph_format.space_after = Pt(after)
        style.paragraph_format.line_spacing = 1.25


def format_header_footer(doc):
    section = doc.sections[0]
    header = section.header.paragraphs[0]
    clear_paragraph(header)
    header.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = header.add_run("WMS对接接口操作手册")
    set_run_font(run, size=9, color=COLOR_MUTED)
    set_paragraph_border_bottom(header, color=COLOR_BORDER, size="4", space="2")

    footer = section.footer.paragraphs[0]
    clear_paragraph(footer)
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = footer.add_run("内部实施参考文件")
    set_run_font(run, size=9, color=COLOR_MUTED)


def is_code_line(text):
    stripped = text.strip()
    return (
        stripped.startswith('"fru3_')
        or stripped.startswith("fru3.")
        or bool(re.match(r"^[A-Za-z0-9_.]+Plugin$", stripped))
    )


def classify_heading(text):
    stripped = text.strip()
    if not stripped:
        return None
    if stripped == "WMS推送配置":
        return "title"
    if stripped.startswith("配置物料审核推送"):
        return "h1"
    if stripped.startswith("界面字段和按钮配置好之后"):
        return "h1"
    if stripped.startswith("能看到接口表示导入成功"):
        return "note"
    if stripped.startswith("6、"):
        return "h1"
    if stripped.startswith("7、"):
        return "h1"
    if stripped.startswith("需要每个单据上增加按钮"):
        return "h2"
    if stripped.startswith("每配置一个按钮"):
        return "h2"
    if stripped.startswith("效果如图"):
        return "caption_intro"
    return None


def format_paragraphs(doc):
    image_count = 0
    pending_caption_intro = None

    for idx, paragraph in enumerate(doc.paragraphs):
        text = paragraph.text.strip()
        paragraph_format = paragraph.paragraph_format
        paragraph_format.line_spacing = 1.25
        paragraph_format.space_after = Pt(6)

        if has_drawing(paragraph):
            image_count += 1
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
            paragraph_format.space_before = Pt(4)
            paragraph_format.space_after = Pt(4)
            if not pending_caption_intro:
                caption = insert_paragraph_after(paragraph, f"图 {image_count}：操作界面示意")
            else:
                caption = insert_paragraph_after(paragraph, f"图 {image_count}：{pending_caption_intro}")
                pending_caption_intro = None
            caption.alignment = WD_ALIGN_PARAGRAPH.CENTER
            caption.paragraph_format.space_after = Pt(8)
            caption_run = caption.runs[0]
            set_run_font(caption_run, size=8.5, color=COLOR_MUTED)
            continue

        if not text:
            paragraph_format.space_after = Pt(0)
            continue

        kind = classify_heading(text)

        if kind == "title":
            paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
            paragraph.style = get_or_create_paragraph_style(doc, "WMS Title")
            paragraph_format.space_before = Pt(0)
            paragraph_format.space_after = Pt(8)
            for run in paragraph.runs:
                set_run_font(run, FONT_CN, 22, True, COLOR_TITLE)
            set_paragraph_border_bottom(paragraph, color="2E74B5", size="12", space="6")
            continue

        if kind == "h1":
            paragraph.style = get_or_create_paragraph_style(doc, "WMS Heading 1")
            if text.startswith("6、"):
                paragraph.text = "6、开启详细日志"
            elif text.startswith("7、"):
                paragraph.text = "7、单据推送测试"
            for run in paragraph.runs:
                set_run_font(run, FONT_CN, 16, True, COLOR_H1)
            continue

        if kind == "h2":
            paragraph.style = get_or_create_paragraph_style(doc, "WMS Heading 2")
            for run in paragraph.runs:
                set_run_font(run, FONT_CN, 13, True, COLOR_H2)
            continue

        if kind == "caption_intro":
            pending_caption_intro = text.replace("：", "").strip()
            paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
            for run in paragraph.runs:
                set_run_font(run, FONT_CN, 10, True, COLOR_MUTED)
            continue

        if kind == "note":
            set_paragraph_shading(paragraph, "FFF7E6")
            paragraph.paragraph_format.left_indent = Cm(0.2)
            paragraph.paragraph_format.right_indent = Cm(0.2)
            for run in paragraph.runs:
                set_run_font(run, FONT_CN, 10, False, "7A5A00")
            continue

        if is_code_line(text):
            set_paragraph_shading(paragraph, COLOR_CODE_BG)
            paragraph.paragraph_format.left_indent = Cm(0.35)
            paragraph.paragraph_format.right_indent = Cm(0.2)
            paragraph.paragraph_format.space_before = Pt(1)
            paragraph.paragraph_format.space_after = Pt(1)
            for run in paragraph.runs:
                set_run_font(run, FONT_CODE, 9.2, False, "111827")
            continue

        for run in paragraph.runs:
            set_run_font(run, FONT_CN, 10.5, False, "1F2937")


def resize_images(doc):
    max_width = Inches(6.35)
    for shape in doc.inline_shapes:
        if shape.width > max_width:
            ratio = max_width / shape.width
            shape.width = max_width
            shape.height = int(shape.height * ratio)


def main():
    doc = Document(SRC)
    apply_document_styles(doc)
    format_header_footer(doc)
    format_paragraphs(doc)
    resize_images(doc)
    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
