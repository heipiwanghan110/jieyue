from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT_DOCX = Path("D:/WorkGZJA/捷粤科技订单与提成管理系统_PRD_中文版.docx")
OUT_MD = Path("D:/WorkGZJA/捷粤科技订单与提成管理系统_PRD_中文版.md")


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


def add_table(doc, headers, rows, widths=None):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    for i, header in enumerate(headers):
        c = table.rows[0].cells[i]
        c.text = ""
        p = c.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(header)
        set_font(run, 9, True, "1F4D78")
        shade(c, "F2F4F7")
        c.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            cells[i].text = ""
            p = cells[i].paragraphs[0]
            p.paragraph_format.space_after = Pt(0)
            run = p.add_run(str(value))
            set_font(run, 9)
            cells[i].vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    if widths:
        table.autofit = False
        for row in table.rows:
            for i, width in enumerate(widths):
                if i < len(row.cells):
                    row.cells[i].width = Inches(width)
    doc.add_paragraph()


def heading(doc, text, level=1):
    p = doc.add_heading(text, level=level)
    for run in p.runs:
        set_font(run, 16 if level == 1 else 13, True, "2E74B5" if level == 1 else "1F4D78")


def para(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.1
    run = p.add_run(text)
    set_font(run)


def bullet(doc, text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run(text)
    set_font(run)


def numbered(doc, idx, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run(f"{idx}. {text}")
    set_font(run)


sections = {
    "problem": [
        "客户目前依赖外贸系统导出的 Excel 和各销售组自有模板维护订单、商品、供应商、成本、开票、提成和利润信息。各销售组模板字段不统一，客户侧没有强订单头概念，一行数据就是一条最小业务记录。现有方式导致订单状态分散、SKU/客户料号/商品ID映射困难、成本和毛利依赖人工公式、提成返点计算耗时、销售组之间敏感信息难以隔离。",
        "客户希望建设一个轻量化 Java Web 系统，在不引入重型 ERP 的前提下，将现有 Excel 台账结构化、权限化、可导入导出、可跟踪状态并可自动计算提成。系统需要贴近现有 Excel 使用习惯，同时为后续采购、收发货、开票、回款等功能扩展预留清晰的数据基础。"
    ],
    "solution": [
        "建设“捷粤科技订单与提成管理系统”。系统以订单行为业务核心，以销售订单组作为轻量归集层。客户 Excel 每一行导入后形成一条订单行；系统按客户、日期、担当/销售组归集为订单组，用于查询、汇总和批量操作，但采购、收发货、开票、回款和提成都继续以订单行为核心。",
        "一期产品围绕六个核心页面交付：首页、订单管理、SKU资料、供应商资料、客户基础资料、提成结算。系统支持标准 Excel 模板导入、旧销售组模板过渡兼容、SKU 匹配、客户和供应商基础资料维护、订单状态跟进、提成结算与 Excel 导出。"
    ],
}

stories = [
    "作为管理员，我希望可以登录系统，以便安全管理公司订单和提成数据。",
    "作为管理员，我希望首页展示待处理订单行、待订货、待开票和本月提成，以便快速掌握当前业务情况。",
    "作为管理员，我希望首页展示最近订单行，以便快速查看新导入或最近变更的记录。",
    "作为管理员，我希望系统明确说明订单组与订单行的关系，以便用户不会误解业务模型。",
    "作为销售组长，我希望只能查看本销售组的订单行，以便隔离其他销售组的敏感数据。",
    "作为销售员，我希望只能查看本人负责或被授权的订单行，以便聚焦自己的待办。",
    "作为销售员，我希望按客户、商品ID和状态查询订单行，以便快速找到需要处理的记录。",
    "作为销售员，我希望可以导入客户 Excel 订单，以便减少逐条手工录入。",
    "作为管理员，我希望 Excel 每一行都生成一条订单行，以便保留客户现有业务粒度。",
    "作为管理员，我希望订单行按客户、日期、担当/销售组归集为订单组，以便列表更容易查看。",
    "作为管理员，我希望可以下载标准导入模板，以便各销售组逐步统一数据格式。",
    "作为管理员，我希望系统在迁移期支持旧销售组模板导入，以便历史数据和过渡数据能够进入系统。",
    "作为管理员，我希望导入错误按行显示原因，以便用户快速修正 Excel 数据。",
    "作为销售员，我希望系统按客户和商品ID匹配 SKU，以便自动带出商品资料。",
    "作为销售员，我希望商品ID缺失时可以按客户料号匹配 SKU，以便处理不完整的客户导出数据。",
    "作为管理员，我希望 SKU 资料包含商品ID、客户料号、名称、型号、品牌、单位、默认供应商、成本价和销售价，以便订单导入时自动补全。",
    "作为管理员，我希望可以批量导入 SKU 数据，以便快速初始化 6000+ SKU。",
    "作为销售员，我希望订单列表展示商品名称、数量、担当、状态和金额，以便像 Excel 一样直观查看。",
    "作为销售员，我希望可以更新订单行状态，以便跟踪订货、到货、送货、开票和结算进度。",
    "作为仓库人员，我希望可以确认订单行到货和送货状态，以便不建设完整库存模块也能跟踪执行进度。",
    "作为管理员，我希望订单组状态由订单行汇总得出，以便准确表达部分到货、部分开票和部分回款场景。",
    "作为销售员，我希望可以给订单行上传附件，以便保存合同、回单、报价单或送货凭证。",
    "作为管理员，我希望客户资料包含客户编号、名称、别名、部门、订购人、采购联系人、销售组和状态，以便导入匹配和报表统计。",
    "作为管理员，我希望支持客户别名，以便不同模板中的客户名称可以映射到同一客户。",
    "作为管理员，我希望供应商资料包含名称、联系人、联系方式、主营品类、合作状态和备注，以便复用采购信息。",
    "作为销售员，我希望订单行可以从 SKU 或供应商资料带出供应商和成本价，以便减少人工录入。",
    "作为授权用户，我希望可以手动调整订单行供应商或成本价，以便处理例外情况。",
    "作为财务人员，我希望可以导入开票数据并匹配订单行，以便基于已开票记录计算提成。",
    "作为财务人员，我希望系统输出开票匹配失败记录，以便处理 PO 或商品ID不一致的问题。",
    "作为管理员，我希望按月计算已开票订单行的销售提成，以便自动生成提成结算结果。",
    "作为管理员，我希望提成结算页面展示已开票金额、销售提成和客户返点汇总，以便快速审核结果。",
    "作为财务人员，我希望提成明细按担当、客户、已开票金额、提成比例和提成金额展示，以便核对发放。",
    "作为管理员，我希望提成规则最多支持五个分润对象，以便覆盖当前模板中的销售提成1-5。",
    "作为管理员，我希望提成规则支持版本管理，以便规则调整不影响历史结算。",
    "作为管理员，我希望销售金额、成本金额、毛利、毛利率、提成和净利润由系统计算，以便不再依赖 Excel 公式。",
    "作为管理员，我希望税率可以配置，以便处理 1.13 或其他税率口径。",
    "作为销售组长，我希望可以按客户、销售组、状态和月份查看报表，以便分析销售情况。",
    "作为财务人员，我希望订单和提成数据可以导出 Excel，以便沿用现有对账习惯。",
    "作为管理员，我希望导出的 Excel 也遵循权限规则，以便用户不能绕过页面查看敏感字段。",
    "作为管理员，我希望关键操作有日志，以便追溯导入、编辑、状态变更、价格修改、提成计算和附件上传。",
    "作为管理员，我希望按角色控制菜单权限，以便不同岗位只看到相关模块。",
    "作为管理员，我希望按字段控制毛利、净利、提成和返点可见性，以便保护敏感信息。",
    "作为实施人员，我希望系统提供 Docker 部署配置，以便测试和生产环境部署一致。",
    "作为测试人员，我希望基于客户 Excel 样例完成端到端测试，以便验证导入、SKU匹配、状态、开票和提成流程。",
    "作为客户负责人，我希望看到与最终导航一致的高保真原型，以便业务团队确认范围。"
]

implementation_decisions = [
    "后端采用 Java 17、Spring Boot、Maven 和 MySQL 8。",
    "前端采用简洁企业后台布局，一级菜单包含：首页、订单管理、SKU资料、供应商资料、客户基础资料、提成结算。",
    "订单模型采用“销售订单组 + 订单行”的双层结构。订单组是归集层，订单行是业务事实和计算依据。",
    "Excel 每一行导入后形成一条订单行，避免后续采购、送货、开票、回款和提成被人为订单头限制。",
    "订单组按客户、下单日期、担当/销售组生成，只用于展示、汇总和批量操作。",
    "订单组的行数、金额和汇总状态全部由订单行计算得出。",
    "导入模块优先支持客户整理的“以后的模板”，旧销售组模板作为迁移或过渡兼容能力。",
    "系统保存导入批次和导入错误，方便用户修正失败行后重新导入。",
    "SKU 匹配模块提供稳定接口：输入客户、商品ID、客户料号和别名，返回匹配的 SKU 或明确的未匹配原因。",
    "金额计算模块根据数量、税率、销售价、成本价计算含税/未税总价、毛利和毛利率。",
    "提成计算模块根据已开票订单行和生效规则快照生成结算汇总和明细。",
    "提成规则需要版本管理，并在结算结果中保留规则快照。",
    "销售提成1-5 不在数据库中硬编码为五个固定字段，而是用提成明细表表达；导出时可展开为 1-5 列。",
    "客户资料需要包含客户编号、客户名称、客户别名、客户部门、订购人、采购联系人、销售组、状态和备注。",
    "供应商资料需要包含供应商名称、联系人、联系方式、主营品类、合作状态和备注。",
    "SKU 可以关联默认供应商、默认担当、成本价、销售价和状态。",
    "订单行状态使用可配置字典，初始包含：待订货、已订货、已到货、已送货、待开票、已开票、已结算。",
    "Excel 中的“现况”字段需要映射到订单行状态，未知状态进入异常或映射流程。",
    "订单行支持附件上传，用于保存合同、回单、报价单、送货凭证等文件。",
    "开票匹配一期采用客户、PO字段、商品ID和数量组合匹配；未匹配和重复匹配进入异常清单。",
    "回款一期作为预留状态字段，不建设完整回款核销模块，除非客户进一步确认。",
    "权限采用 RBAC + 数据范围 + 字段级权限。数据范围控制订单可见性，字段级权限保护毛利、净利、提成、返点等敏感信息。",
    "导入、编辑、状态变更、成本修改、提成计算、附件上传、权限变更等关键操作都需要记录操作日志。",
    "交互风格贴近 Excel：筛选、表格、导入、导出和简单编辑弹窗是主要操作方式。",
    "提供 Docker 部署配置，保证本地、测试、生产环境一致；一期不引入 Redis。"
]

testing_decisions = [
    "测试应验证外部行为和业务结果，不测试内部实现细节。",
    "导入测试使用客户真实或脱敏 Excel 样例，验证订单行、订单组、错误行和 SKU 匹配结果。",
    "SKU 匹配测试覆盖商品ID精确匹配、客户料号兜底匹配、重复匹配、未匹配和停用 SKU。",
    "金额测试覆盖含税/未税换算、行总价、毛利、毛利率、缺失值和非标准税率。",
    "状态测试覆盖合法状态流转、未知现况映射、订单组混合状态汇总。",
    "权限测试覆盖销售组数据隔离、本人订单可见、敏感字段接口不可返回、导出不可绕过权限。",
    "提成测试覆盖按月计算、规则版本、多分润对象、比例/固定金额、结算锁定。",
    "开票匹配测试覆盖匹配成功、未匹配、重复候选、数量不一致和 PO 差异。",
    "导出测试覆盖当前筛选条件、字段权限和汇总金额一致性。",
    "端到端冒烟测试覆盖登录、客户新增、供应商新增、SKU新增、订单导入、状态更新、开票标记、提成计算和导出。"
]

out_of_scope = [
    "完整 ERP 采购流程，包括采购审批、采购单生命周期和供应商结算。",
    "完整库存模块，包括入库、出库、库存余额、盘点和库存估值。",
    "与客户外贸系统 API 自动对接。",
    "与财务、发票平台或银行回款系统自动对接。",
    "移动端 App 或小程序。",
    "复杂 BI 大屏和高级图表分析。",
    "自动回款分摊和完整应收账款核销。",
    "长期把所有旧销售组 Excel 模板作为一等输入格式维护；旧模板仅用于迁移或过渡，除非另行确认。",
    "税赋、房租、工资、其他支出参与净利润计算，除非客户确认费用分摊规则。"
]

notes = [
    "当前 HTML/CSS 原型路径为 D:/WorkGZJA/prototype/index.html。",
    "客户 Excel 文件《订单管理系统格式(2).xlsx》表明，上方“以后的模板”应作为标准导入模板。",
    "当前最重要的待确认风险包括：采购组含义、担当含义、现况枚举、税率规则、商品ID缺失时的匹配规则、销售提成1-5字段含义。",
    "系统应优先采用可配置模板和可配置规则，避免把 Excel 公式硬编码到系统里。",
    "当前工作区未配置 issue tracker，因此本 PRD 作为本地文档生成。"
]


def build_markdown():
    lines = [
        "# 捷粤科技订单与提成管理系统 PRD（中文版）",
        "",
        "## 问题陈述",
        "",
    ]
    for item in sections["problem"]:
        lines += [item, ""]
    lines += ["## 解决方案", ""]
    for item in sections["solution"]:
        lines += [item, ""]
    lines += ["## 用户故事", ""]
    for idx, story in enumerate(stories, 1):
        lines.append(f"{idx}. {story}")
    lines += ["", "## 实施决策", ""]
    lines.extend(f"- {item}" for item in implementation_decisions)
    lines += ["", "## 测试决策", ""]
    lines.extend(f"- {item}" for item in testing_decisions)
    lines += ["", "## 不在范围内", ""]
    lines.extend(f"- {item}" for item in out_of_scope)
    lines += ["", "## 补充说明", ""]
    lines.extend(f"- {item}" for item in notes)
    OUT_MD.write_text("\n".join(lines), encoding="utf-8")


def build_docx():
    doc = Document()
    sec = doc.sections[0]
    sec.top_margin = Inches(1)
    sec.bottom_margin = Inches(1)
    sec.left_margin = Inches(1)
    sec.right_margin = Inches(1)
    normal = doc.styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("捷粤科技订单与提成管理系统 PRD（中文版）")
    set_font(r, 22, True, "0B2545")
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("汇总会议纪要、Excel模板、详细设计、HTML原型与Issues")
    set_font(r, 10.5, False, "555555")
    add_table(doc, ["项目", "内容"], [
        ("版本", "V2.0 中文版"),
        ("日期", "2026-06-09"),
        ("原型", "D:/WorkGZJA/prototype/index.html"),
        ("说明", "本文件为中文 PRD，本地生成，未发布到 issue tracker。"),
    ], widths=[1.5, 5.0])

    heading(doc, "问题陈述", 1)
    for item in sections["problem"]:
        para(doc, item)
    heading(doc, "解决方案", 1)
    for item in sections["solution"]:
        para(doc, item)
    heading(doc, "用户故事", 1)
    for idx, story in enumerate(stories, 1):
        numbered(doc, idx, story)
    heading(doc, "实施决策", 1)
    for item in implementation_decisions:
        bullet(doc, item)
    heading(doc, "测试决策", 1)
    for item in testing_decisions:
        bullet(doc, item)
    heading(doc, "不在范围内", 1)
    for item in out_of_scope:
        bullet(doc, item)
    heading(doc, "补充说明", 1)
    for item in notes:
        bullet(doc, item)
    doc.save(OUT_DOCX)


if __name__ == "__main__":
    build_markdown()
    build_docx()
    print(OUT_DOCX)
    print(OUT_MD)
