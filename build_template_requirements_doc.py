from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT = Path("D:/WorkGZJA/基于客户Excel初始模板的需求补充说明.docx")


def set_font(run, size=10.5, bold=False, color="000000"):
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


def cell(cell, text, bold=False):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    r = p.add_run(str(text))
    set_font(r, 9, bold, "1F4D78" if bold else "000000")
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def table(doc, headers, rows, widths=None):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    for i, h in enumerate(headers):
        cell(t.rows[0].cells[i], h, True)
        shade(t.rows[0].cells[i], "F2F4F7")
    for row in rows:
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cell(cells[i], v)
    if widths:
        t.autofit = False
        for row in t.rows:
            for i, w in enumerate(widths):
                if i < len(row.cells):
                    row.cells[i].width = Inches(w)
    doc.add_paragraph()
    return t


def h(doc, text, level=1):
    p = doc.add_heading(text, level=level)
    for r in p.runs:
        set_font(r, 16 if level == 1 else 13 if level == 2 else 12, True, "2E74B5" if level < 3 else "1F4D78")
    return p


def p(doc, text):
    para = doc.add_paragraph()
    para.paragraph_format.space_after = Pt(6)
    para.paragraph_format.line_spacing = 1.1
    r = para.add_run(text)
    set_font(r)
    return para


def bullets(doc, items):
    for item in items:
        para = doc.add_paragraph(style="List Bullet")
        para.paragraph_format.space_after = Pt(4)
        r = para.add_run(item)
        set_font(r)


def setup(doc):
    sec = doc.sections[0]
    sec.top_margin = Inches(1)
    sec.bottom_margin = Inches(1)
    sec.left_margin = Inches(1)
    sec.right_margin = Inches(1)
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)


def build():
    doc = Document()
    setup(doc)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = title.add_run("基于客户Excel初始模板的需求补充说明")
    set_font(r, 22, True, "0B2545")
    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = subtitle.add_run("适用于广州捷粤科技订单与提成管理系统需求澄清与开发设计补充")
    set_font(r, 11, False, "555555")
    table(doc, ["项目", "说明"], [
        ("依据文件", "订单管理系统格式(2).xlsx；第二页 Sheet3 中“以后的模板”和“各销售组目前模板”。"),
        ("整理日期", "2026-06-09"),
        ("结论定位", "上方“以后的模板”应作为上线后的标准订单行模板；下方各组旧模板作为初始化/历史数据迁移或过渡兼容依据。"),
    ], widths=[1.4, 5.1])

    h(doc, "一、核心结论", 1)
    bullets(doc, [
        "客户现有模板进一步证明：当前业务没有强订单头概念，Excel 每一行就是最小业务记录。系统应继续采用“销售订单组 + 订单行”的双层模型。",
        "客户整理的“以后的模板”字段覆盖较完整，应作为系统标准导入模板、订单行字段和导出格式的重要依据。",
        "各销售组目前模板差异较大，字段名、PO拆分、商品标识、价格口径、发票/送货/结算日期均不统一，不建议长期保留多模板并行录入。",
        "系统需要支持模板字段映射和列别名识别，至少用于初始数据导入、历史数据迁移和过渡期兼容。",
        "价格、毛利、提成、净利润等公式列应由系统后台计算，不建议继续依赖 Excel 公式人工维护。"
    ])

    h(doc, "二、标准模板字段分组", 1)
    table(doc, ["字段组", "字段", "系统处理建议"], [
        ("基础识别", "NO、下单日期、开票日期、采购组、客户", "NO 系统生成；日期和客户来自导入或选择；采购组需确认是否等同销售组/采购开发人员。"),
        ("客户信息", "客户订购部门、客户订购人、客户采购", "作为订单行客户侧联系人信息保存，可用于筛选和报表。"),
        ("PO信息", "PO编号1、PO编号2、PO编号3", "作为订单行关键识别字段，支持开票匹配和客户原始单据追溯。"),
        ("商品标识", "客户料号Code、商品ID、客户描述、商品名称、商品型号、品牌", "客户料号和商品ID用于匹配 SKU；名称、型号、品牌可由 SKU 带出，也允许导入覆盖或补充。"),
        ("数量单位", "订单数量、单位", "订单数量为行级计算基础；单位进入字典或文本字段。"),
        ("销售金额", "销售未税单价、销售未税总价、销售含税单价、销售含税总价", "建议系统同时保存含税/未税口径；缺失时按税率自动换算。"),
        ("责任与状态", "担当、现况", "担当映射销售员/责任人；现况映射订单行状态或待办状态。"),
        ("成本金额", "成本未税单价、成本未税总价、成本含税单价、成本含税总价", "由供应商价格库带出，可由授权人员手工调整；系统自动计算总价。"),
        ("附件供应商", "附件、供应商、供应商联系人、供应商联系方式", "附件需要系统上传保存；供应商信息从供应商库选择或带出。"),
        ("毛利", "未税毛利润率、未税毛利润、含税毛利润", "系统后台自动计算，用于权限控制和报表。"),
        ("提成", "销售提成1-销售提成5", "对应最多 5 个分润对象或提成项，建议拆为规则表和明细表，而非固定 5 个金额列。"),
        ("费用净利", "税赋金额、房租、工资、其他支出、未税净利润、含税净利润、净利润率", "若一期需要净利润，则需确认费用分摊规则；否则建议先预留字段，报表阶段再启用。"),
    ], widths=[1.3, 2.6, 2.6])

    h(doc, "三、旧模板差异与导入影响", 1)
    table(doc, ["旧模板类型", "主要字段特点", "对系统的影响"], [
        ("模板A：PO/SEQ/客户PO结构", "包含 po编号、PO_SEQ、客户PO编号、PO日期、商品ID、Spec/Name/Model/Maker、订货人、担当、现况、订单金额、采购开发人员、开票单位、识别码。", "需要支持 PO 多段拆分；Spec/Name/Model/Maker 可映射到客户描述、商品名称、商品型号、品牌；识别码需确认用途。"),
        ("模板B：订单编号/Work Order/Q-Code结构", "包含下单日期、订单编号、Work Order、Q-Code、商品ID、商品名称、商品型号、数量、销售未税价、订货单号、含税/未税成本、利润。", "Work Order、Q-Code 可作为扩展字段保存；订货单号可能对应采购单号或供应商订单号。"),
        ("模板C：客户编号/事业场结构", "包含客户编号、事业场、下单日期、订购编号、订购商品编号、订单编号、商品ID、价格和成本。", "事业场可能实际是客户名称/客户组织，需要映射到客户或客户部门；订购编号和订购商品编号应进入 PO 字段。"),
        ("模板D：采购单号PO/Item结构", "包含 PO日期、采购单号PO、项次Item、料号、商品型号、系统回复货期、SDP交期、送货日期、发票日期。", "商品ID可能缺失，需要允许客户料号/料号匹配 SKU；送货日期、发票日期可直接形成状态和开票信息。"),
        ("模板E：客户物品编码/税率结构", "包含订单号、行号、客户物品编码、名称、品牌、型号、单位、含税/未税行金额、税率、开票日、进价、GM、送货、备注。", "税率并非固定写成 1.13 倍，系统需支持订单行税率；订单号+行号可作为唯一匹配键。"),
        ("模板F：交货/结算年月结构", "包含系统交货日期、邀请者/订购者、订购部门、入库HUB、订货日期、订货数量、结算年月。", "需预留交货日期、订货日期、订货数量、结算年月字段；回款/结算模块后续可使用。"),
    ], widths=[1.4, 2.9, 2.2])

    h(doc, "四、对需求和设计的补充调整", 1)
    table(doc, ["需求点", "补充后的设计口径"], [
        ("标准模板策略", "上线后只推荐使用“以后的模板”作为标准订单导入模板；旧模板只做历史导入、初始化导入或短期兼容。"),
        ("模板映射", "系统应提供模板类型或字段映射配置，支持同义字段识别，如商品ID/Q-Code/料号/客户物品编码等。"),
        ("订单模型", "Excel 每一行进入订单行；按客户+日期+担当/销售组归集为订单组；采购、收发货、开票、回款、提成仍以订单行为核心。"),
        ("SKU 匹配", "优先按客户+商品ID匹配；商品ID缺失时按客户料号/料号/客户物品编码匹配；无法匹配进入异常清单。"),
        ("PO 规则", "保留 PO编号1、PO编号2、PO编号3，并兼容订单号、行号、订购编号、采购单号PO、Item 等来源字段。"),
        ("状态字段", "“现况”应映射为订单行状态或待办状态；旧模板中的送货日期、发票日期、开票年月、结算年月可反向推导送货/开票/结算状态。"),
        ("成本与供应商", "成本字段既可能来自人工填写，也可能来自供应商价格库；系统上线后建议从供应商库带出，授权人员可改。"),
        ("附件", "目标模板明确有附件列，系统应支持订单行附件上传，如订购合同、回单、报价单、送货凭证等。"),
        ("利润计算", "毛利、毛利率、净利润相关字段由后台公式计算；公式需从模板中的 1.13 税率写法升级为可配置税率。"),
        ("费用分摊", "税赋、房租、工资、其他支出若要参与净利润，需要确认按订单行、订单组、月份、销售组还是全公司分摊。"),
        ("提成字段", "销售提成1-5 不建议作为固定列写死，建议拆成提成规则和提成明细，导出时可展开成 1-5 列。"),
        ("权限隔离", "目标模板备注要求“各自担当，销售组只能看到各自的”，需按担当/销售组做数据范围控制，并控制毛利、净利、提成等敏感字段。"),
    ], widths=[1.4, 5.1])

    h(doc, "五、建议的字段来源分类", 1)
    table(doc, ["来源类型", "字段举例", "系统要求"], [
        ("客户/外贸系统导入", "下单日期、开票日期、客户、客户部门、客户订购人、PO、商品ID、客户料号、数量、销售价、送货日期、发票日期。", "导入时校验必填、日期格式、金额格式；保留原始值用于追溯。"),
        ("系统基础资料带出", "商品名称、商品型号、品牌、单位、供应商、供应商联系人、供应商联系方式、默认成本价、默认销售员。", "由 SKU 库、供应商库、价格库维护并带出。"),
        ("人工选择/维护", "担当、现况、供应商、成本价、附件、备注、订货单号。", "授权人员可编辑，并记录操作日志。"),
        ("后台公式计算", "销售总价、成本总价、毛利润、毛利润率、提成、税赋、净利润、净利润率。", "使用统一公式和税率配置，禁止依赖导入文件中的 Excel 公式作为最终计算依据。"),
        ("后续模块生成", "订货日期、订货数量、到货日期、送货日期、开票状态、结算年月、回款状态。", "一期可导入或手工维护，后续由采购、仓库、开票、回款模块自动生成。"),
    ], widths=[1.5, 3.0, 2.0])

    h(doc, "六、需要进一步确认的问题", 1)
    table(doc, ["优先级", "问题", "为什么要确认"], [
        ("高", "目标模板中的“采购组”是否等同销售组、采购开发人员，还是一个独立组织字段？", "影响订单组归集、权限范围和报表维度。"),
        ("高", "目标模板中的“担当”是否就是销售员/订单负责人？是否一个订单行只允许一个担当？", "影响数据权限、待办、提成对象和订单组归集。"),
        ("高", "“现况”的枚举值有哪些？例如库存、待订货、已订货、到货、送货、已开票等是否统一？", "影响状态流转和首页待办统计。"),
        ("高", "商品ID 是否一定有？没有商品ID时，客户料号Code/料号/客户物品编码能否作为 SKU 匹配主键？", "影响 SKU 初始化和导入成功率。"),
        ("高", "销售价、成本价是否统一按 13% 税率换算？模板里既有 1.13，也有 1.129900803 等税率。", "影响所有毛利、净利和提成计算。"),
        ("高", "销售提成1-5 是金额、比例、人员，还是“对象+比例/金额”的组合？", "影响提成规则表和提成明细表设计。"),
        ("中", "税赋金额、房租、工资、其他支出是否一期就要计算？如果要，按什么维度分摊？", "影响净利润模块是否纳入一期，以及计算复杂度。"),
        ("中", "附件列需要上传哪些文件类型？合同、报价单、送货单、回单、发票附件是否都要保存？", "影响文件模块和存储容量。"),
        ("中", "旧模板中的 Work Order、Q-Code、识别码、入库HUB、结算年月分别是否需要保留为可查询字段？", "影响扩展字段和筛选条件。"),
        ("中", "上线后是否强制所有销售组使用标准模板，旧模板只做一次性导入？", "影响导入开发复杂度和后续维护成本。"),
    ], widths=[0.8, 3.5, 2.2])

    h(doc, "七、对开发优先级的建议", 1)
    bullets(doc, [
        "第一优先级：标准模板导入、字段校验、订单行生成、订单组归集、SKU 匹配、价格/成本计算。",
        "第二优先级：旧模板兼容导入，用于初始化和历史数据迁移；建议按模板类型配置，不做完全自动猜列。",
        "第三优先级：附件、状态待办、供应商库、提成规则、毛利/净利报表。",
        "第四优先级：费用分摊、净利润、回款结算、复杂报表和多模板长期维护。"
    ])

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build()
