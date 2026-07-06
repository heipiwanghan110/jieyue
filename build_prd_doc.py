from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT = Path("D:/WorkGZJA/捷粤科技订单与提成管理系统_PRD.docx")


def font(run, size=10.5, bold=False, color="000000"):
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.bold = bold
    run.font.color.rgb = RGBColor.from_string(color)


def shade(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell(cell_obj, text, bold=False):
    cell_obj.text = ""
    p = cell_obj.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    r = p.add_run(str(text))
    font(r, 9, bold, "1F4D78" if bold else "000000")
    cell_obj.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def table(doc, headers, rows, widths=None):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    for i, h in enumerate(headers):
        set_cell(t.rows[0].cells[i], h, True)
        shade(t.rows[0].cells[i], "F2F4F7")
    for row in rows:
        cells = t.add_row().cells
        for i, value in enumerate(row):
            set_cell(cells[i], value)
    if widths:
        t.autofit = False
        for row in t.rows:
            for i, width in enumerate(widths):
                if i < len(row.cells):
                    row.cells[i].width = Inches(width)
    doc.add_paragraph()
    return t


def heading(doc, text, level=1):
    p = doc.add_heading(text, level=level)
    for r in p.runs:
        font(r, 16 if level == 1 else 13 if level == 2 else 12, True, "2E74B5" if level < 3 else "1F4D78")


def para(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.1
    r = p.add_run(text)
    font(r)


def bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(4)
        r = p.add_run(item)
        font(r)


def setup(doc):
    sec = doc.sections[0]
    sec.top_margin = Inches(1)
    sec.bottom_margin = Inches(1)
    sec.left_margin = Inches(1)
    sec.right_margin = Inches(1)
    normal = doc.styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)


def cover(doc):
    doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("捷粤科技订单与提成管理系统")
    font(r, 24, True, "0B2545")
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("产品需求文档 PRD")
    font(r, 20, True, "2E74B5")
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("基于会议纪要、客户Excel模板与高保真HTML原型整理")
    font(r, 11, False, "555555")
    doc.add_paragraph()
    table(doc, ["项目", "内容"], [
        ("版本", "V1.0"),
        ("日期", "2026-06-09"),
        ("产品定位", "轻量化订单台账、SKU映射、供应商/客户基础资料、订单状态、开票与提成结算系统。"),
        ("参考原型", "D:/WorkGZJA/prototype/index.html"),
        ("适用对象", "客户确认需求、产品设计、开发排期、测试验收。"),
    ], widths=[1.5, 5.0])
    doc.add_page_break()


def build():
    doc = Document()
    setup(doc)
    cover(doc)

    heading(doc, "一、项目背景", 1)
    para(doc, "客户当前主要依赖外贸系统导出的 Excel 和各销售组自有模板维护订单、商品、价格、供应商、开票和提成信息。不同销售组模板字段不一致，提成与毛利计算依赖人工公式，敏感信息难以按销售组和角色隔离。")
    bullets(doc, [
        "系统不做重型 ERP，一期目标是把 Excel 台账结构化、权限化、可查询和可计算。",
        "客户 Excel 的一行数据就是最小业务记录，系统应以订单行为核心。",
        "客户+日期+担当/销售组形成订单组，仅用于归集查看、汇总和批量操作。",
        "一期原型包含：首页、订单管理、SKU资料、供应商资料、客户基础资料、提成结算。"
    ])

    heading(doc, "二、产品目标与范围", 1)
    table(doc, ["目标", "说明"], [
        ("统一订单台账", "用标准模板导入订单行，兼容历史销售组模板，减少多套 Excel 混用。"),
        ("降低人工计算", "销售金额、成本金额、毛利、提成等由系统自动计算。"),
        ("提高查询效率", "按客户、商品ID、PO、担当、状态、开票状态等快速筛选。"),
        ("基础资料沉淀", "沉淀客户、供应商、SKU、客户料号与商品ID映射。"),
        ("敏感数据隔离", "销售组只能看本组数据，提成、返点、毛利等字段按权限显示。"),
    ], widths=[1.6, 4.9])
    table(doc, ["一期包含", "一期暂不包含"], [
        ("订单标准模板导入、订单行管理、SKU资料、供应商资料、客户基础资料、提成结算、基础报表导出。", "完整库存模块、财务系统对接、移动端、复杂审批流、大屏BI、自动回款核销。"),
    ], widths=[3.2, 3.3])

    heading(doc, "三、用户角色", 1)
    table(doc, ["角色", "核心诉求", "主要权限"], [
        ("管理员/负责人", "查看全局数据，维护基础资料，计算和导出提成。", "全量订单、客户、供应商、SKU、提成结算、系统设置。"),
        ("销售组长", "查看本组订单，跟进待办，分配或调整担当。", "本组订单行、订单组、部分报表。"),
        ("销售员/担当", "维护本人订单行、供应商、成本和状态。", "本人或授权订单行，不能查看敏感返点。"),
        ("仓库/执行人员", "确认到货、送货等执行状态。", "待到货、待送货订单行。"),
        ("财务", "查看开票、结算和提成汇总。", "开票状态、提成结算、导出。"),
    ], widths=[1.2, 2.4, 2.9])

    heading(doc, "四、核心业务对象", 1)
    table(doc, ["对象", "定义", "关键说明"], [
        ("订单组", "按客户+日期+担当/销售组归集订单行形成的轻量头信息。", "用于展示和汇总，不作为采购、开票、回款、提成的唯一依据。"),
        ("订单行", "Excel 每一行导入后形成的系统最小业务记录。", "承载商品、数量、价格、成本、供应商、状态、开票和提成。"),
        ("SKU", "内部商品资料及客户商品ID/客户料号映射。", "用于自动带出名称、型号、品牌、单位、供应商和价格。"),
        ("供应商", "采购来源和联系人资料。", "用于成本价维护、采购金额统计和订单行供应商选择。"),
        ("客户", "客户公司、部门、订购人、采购联系人资料。", "用于订单导入匹配、权限和报表。"),
        ("提成结算", "按已开票订单行和提成规则计算月度提成。", "支持导出 Excel。"),
    ], widths=[1.2, 2.5, 2.8])

    heading(doc, "五、功能需求", 1)
    heading(doc, "5.1 首页", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("指标卡片", "展示待处理订单行、待订货、待开票、本月提成。", "进入首页可看到核心待办和金额指标。"),
        ("最近订单行", "展示最近导入或最近处理的订单行。", "列表包含客户、PO、商品ID、商品名称、担当、现况、金额。"),
        ("订单组说明", "在页面中提示订单组与订单行的关系。", "用户能理解订单组只用于归集，业务处理在订单行。"),
    ], widths=[1.4, 3.0, 2.1])

    heading(doc, "5.2 订单管理", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("Excel导入", "支持标准模板导入订单行；旧模板可作为历史导入或过渡兼容。", "导入成功生成订单行，并按客户+日期+担当/销售组归集订单组。"),
        ("筛选查询", "按客户、商品ID、状态查询，后续可扩展 PO、担当、开票状态。", "输入条件后返回匹配订单行。"),
        ("订单行列表", "展示下单日期、客户、PO、商品ID、商品名称、数量、担当、状态、操作。", "列表字段准确，状态用标签展示。"),
        ("状态维护", "订单行支持待订货、已到货、已送货、待开票等状态。", "状态变更后首页待办同步变化。"),
        ("模板下载", "提供标准 Excel 模板下载。", "下载模板字段与客户“以后的模板”保持一致或映射一致。"),
    ], widths=[1.3, 3.3, 1.9])

    heading(doc, "5.3 SKU资料", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("SKU查询", "按客户、商品ID、客户料号查询。", "可快速定位商品映射。"),
        ("新增SKU", "维护商品ID、客户料号、商品名称、型号、品牌、单位、默认供应商、成本价、销售价。", "新增后订单导入可自动匹配。"),
        ("导入SKU", "支持批量导入客户提供的 6000+ SKU。", "导入失败行有错误提示。"),
        ("价格维护", "成本价和销售价可从 SKU 带出到订单行。", "新订单使用最新有效价格，历史订单不自动覆盖。"),
    ], widths=[1.3, 3.3, 1.9])

    heading(doc, "5.4 供应商资料", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("供应商查询", "按供应商名称、联系人查询。", "可查看供应商列表。"),
        ("新增供应商", "维护供应商、联系人、联系方式、主营品类、合作状态、备注。", "新增后可在订单行和 SKU 默认供应商中选择。"),
        ("供应商价格", "一期可先维护默认成本价，后续扩展价格历史。", "订单行可带出默认成本。"),
    ], widths=[1.3, 3.3, 1.9])

    heading(doc, "5.5 客户基础资料", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("客户查询", "按客户名称、客户编号查询。", "可查看客户、部门、订购人和客户采购。"),
        ("新增客户", "维护客户编号、客户名称、客户部门、客户订购人、客户采购、所属销售组、状态。", "订单导入时可匹配客户。"),
        ("客户别名", "建议预留客户别名或外贸系统名称字段。", "不同模板中的客户名称可映射到同一客户。"),
    ], widths=[1.3, 3.3, 1.9])

    heading(doc, "5.6 提成结算", 2)
    table(doc, ["功能", "需求说明", "验收标准"], [
        ("月份选择", "按结算月份查看或计算提成。", "可切换月份。"),
        ("计算提成", "按已开票订单行、担当、提成比例计算提成金额。", "计算结果与测试样例一致。"),
        ("汇总展示", "展示已开票金额、销售提成、客户返点。", "汇总金额等于明细合计。"),
        ("明细列表", "展示担当、客户、已开票金额、提成比例、提成金额、状态。", "明细可导出 Excel。"),
    ], widths=[1.3, 3.3, 1.9])

    heading(doc, "六、字段与模板规则", 1)
    table(doc, ["字段组", "字段示例", "处理规则"], [
        ("客户与PO", "客户、客户订购部门、客户订购人、PO编号1/2/3。", "从导入模板读取，作为查询和开票匹配关键字段。"),
        ("商品信息", "客户料号Code、商品ID、客户描述、商品名称、商品型号、品牌。", "商品ID优先匹配SKU；缺失时使用客户料号/客户物品编码匹配。"),
        ("销售金额", "销售未税单价/总价、销售含税单价/总价。", "缺失项按税率换算，保留含税和未税口径。"),
        ("成本金额", "成本未税单价/总价、成本含税单价/总价。", "由供应商/SKU带出，授权人员可改。"),
        ("责任状态", "担当、现况。", "担当用于数据权限和提成；现况映射订单行状态。"),
        ("附件供应商", "附件、供应商、供应商联系人、供应商联系方式。", "附件上传保存，供应商从资料库选择。"),
        ("计算字段", "毛利、毛利率、提成、净利润。", "系统后台计算，不依赖 Excel 原公式。"),
    ], widths=[1.3, 2.7, 2.5])

    heading(doc, "七、权限与数据范围", 1)
    bullets(doc, [
        "销售组之间数据隔离，销售组长只能查看本组数据。",
        "销售员只能查看本人或授权订单行。",
        "客户返点、提成规则、毛利、净利润等敏感字段按角色控制。",
        "导出 Excel 必须沿用同一权限规则，不能绕过字段权限。",
        "价格、成本、提成计算、状态修改、附件上传等关键操作需要记录日志。"
    ])

    heading(doc, "八、非功能需求", 1)
    table(doc, ["类别", "需求"], [
        ("易用性", "页面尽量贴近 Excel 台账习惯，列表、筛选、导入、导出为高频入口。"),
        ("性能", "常规查询 3 秒内返回；单次导入 5000 行以内可接受异步处理。"),
        ("兼容性", "支持 Chrome、Edge 最新版桌面浏览器。"),
        ("安全", "登录鉴权、角色权限、数据范围、敏感字段控制。"),
        ("可维护", "模板字段、状态字典、税率、提成比例尽量配置化。"),
        ("备份", "数据库和上传附件需定期备份。"),
    ], widths=[1.3, 5.2])

    heading(doc, "九、验收标准", 1)
    table(doc, ["验收项", "标准"], [
        ("原型页面", "首页、订单管理、SKU资料、供应商资料、客户基础资料、提成结算页面可访问、可切换。"),
        ("订单导入", "标准模板导入后，每行生成一条订单行，并正确归集订单组。"),
        ("SKU匹配", "商品ID或客户料号可匹配 SKU 并带出商品资料。"),
        ("基础资料", "客户、供应商、SKU 可新增、查询、编辑。"),
        ("状态", "订单行状态展示和变更正确。"),
        ("提成", "按月份计算并展示提成汇总和明细。"),
        ("权限", "不同角色看到的数据范围和敏感字段不同。"),
        ("导出", "订单和提成结果可导出 Excel。"),
    ], widths=[1.4, 5.1])

    heading(doc, "十、待确认事项", 1)
    table(doc, ["优先级", "问题", "影响"], [
        ("高", "采购组是否等同销售组，还是独立字段？", "影响订单组归集和权限。"),
        ("高", "担当是否就是销售员/订单负责人？", "影响提成和数据范围。"),
        ("高", "现况的固定状态值有哪些？", "影响状态流转和待办统计。"),
        ("高", "商品ID缺失时是否允许用客户料号/客户物品编码匹配 SKU？", "影响导入成功率。"),
        ("高", "税率是否统一 13%，还是按订单行不同？", "影响金额、毛利和提成。"),
        ("高", "销售提成1-5 是对象、比例还是金额？", "影响提成规则设计。"),
        ("中", "税赋、房租、工资、其他支出是否一期参与净利润？", "影响净利润模块范围。"),
        ("中", "上线后是否强制统一使用标准模板？", "影响是否长期维护旧模板兼容。"),
    ], widths=[0.8, 3.7, 2.0])

    heading(doc, "十一、原型文件", 1)
    table(doc, ["文件", "路径"], [
        ("HTML原型", "D:/WorkGZJA/prototype/index.html"),
        ("样式文件", "D:/WorkGZJA/prototype/styles.css"),
        ("交互脚本", "D:/WorkGZJA/prototype/script.js"),
        ("本地访问", "http://127.0.0.1:8765/"),
    ], widths=[1.5, 5.0])

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build()
