from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


OUTPUT = "捷粤科技订单与提成管理系统_系统功能确认文档.docx"


PROJECT_NAME = "捷粤科技订单与提成管理系统"


MODULES = [
    {
        "name": "登录与角色权限",
        "purpose": "用于区分不同岗位人员的使用范围，确保用户登录后只看到自己可使用的功能和数据。",
        "flow": [
            "用户打开系统登录页。",
            "输入账号和密码，点击登录。",
            "系统根据用户角色展示对应菜单。",
            "用户完成操作后可点击退出登录。",
        ],
        "features": [
            "支持管理员、销售员、销售组长、仓库等角色。",
            "管理员可查看全部核心菜单。",
            "销售员只查看授权范围内的订单和资料。",
            "退出登录后需要重新登录才能继续使用系统。",
        ],
        "screenshot": "登录页、登录成功后的用户信息和菜单显示。",
    },
    {
        "name": "首页工作台",
        "purpose": "用于让管理人员和业务人员快速了解当前订单处理情况，进入系统后优先看到待处理事项。",
        "flow": [
            "用户登录系统后进入首页。",
            "查看待处理订单行、待订货、待开票、本月提成等指标。",
            "查看最近订单行，了解近期订单处理状态。",
            "根据需要点击左侧菜单进入具体业务模块。",
        ],
        "features": [
            "展示待处理订单行数量。",
            "展示待订货和待开票数量。",
            "展示本月提成金额。",
            "展示最近订单行，便于快速追踪业务进度。",
            "首页数据会按照当前登录人的权限范围展示。",
        ],
        "screenshot": "首页指标卡片和最近订单行列表。",
    },
    {
        "name": "客户基础资料",
        "purpose": "用于统一维护客户信息，为后续订单导入、订单归属、销售组统计提供基础数据。",
        "flow": [
            "进入客户基础资料菜单。",
            "查看已有客户列表。",
            "按客户名称或客户编号查询。",
            "新增或编辑客户资料。",
            "维护客户别名、所属销售组和启用状态。",
        ],
        "features": [
            "维护客户编号、客户名称、客户别名、客户部门、订购人、采购联系人、销售组、状态和备注。",
            "客户别名可用于订单导入时识别客户。",
            "停用客户不作为新订单导入的有效客户。",
            "支持客户资料查询、新增、编辑。",
        ],
        "screenshot": "客户资料列表、客户新增或编辑表单。",
    },
    {
        "name": "供应商资料",
        "purpose": "用于统一维护供应商信息，方便 SKU 默认供应商、订单成本来源和后续采购统计使用。",
        "flow": [
            "进入供应商资料菜单。",
            "查看供应商列表。",
            "按供应商名称或联系人查询。",
            "新增或编辑供应商资料。",
            "维护合作状态和备注。",
        ],
        "features": [
            "维护供应商名称、联系人、联系方式、主营品类、合作状态和备注。",
            "供应商可被 SKU 或订单行引用。",
            "停用供应商不建议作为新订单的默认供应商。",
            "支持供应商资料查询、新增、编辑。",
        ],
        "screenshot": "供应商资料列表、供应商新增或编辑表单。",
    },
    {
        "name": "SKU资料",
        "purpose": "用于维护商品资料和客户料号对应关系，减少订单导入后的人工补充工作。",
        "flow": [
            "进入 SKU资料菜单。",
            "查看或查询 SKU 列表。",
            "新增或编辑 SKU 信息。",
            "维护客户、商品ID、客户料号、商品名称、型号、品牌、单位、默认担当、默认供应商、价格等信息。",
            "需要批量初始化时，可使用 SKU Excel 导入。",
        ],
        "features": [
            "支持按客户、商品ID、客户料号查询。",
            "支持维护默认担当和默认供应商。",
            "支持维护成本价和销售价。",
            "支持 SKU 批量导入，并返回成功数量、失败数量和错误原因。",
            "订单导入时可根据 SKU 自动带出商品信息。",
        ],
        "screenshot": "SKU 列表、SKU 编辑表单、SKU 导入结果提示。",
    },
    {
        "name": "订单导入与订单管理",
        "purpose": "用于把客户 Excel 订单模板导入系统，并以订单行为核心进行后续处理和查询。",
        "flow": [
            "进入订单管理菜单。",
            "下载标准订单导入模板。",
            "按模板整理 Excel 后上传导入。",
            "系统按每一行 Excel 生成一条订单行。",
            "系统按客户、日期、担当或销售组归集为订单组。",
            "用户可按客户、商品ID、状态查询订单行。",
        ],
        "features": [
            "支持标准订单模板导入。",
            "支持旧销售组模板过渡导入。",
            "一行 Excel 对应一条订单行，后续采购、收发货、开票、提成都围绕订单行处理。",
            "订单组用于归集查看和汇总，不替代订单行。",
            "导入失败行会返回错误原因，成功行不受失败行影响。",
            "订单行列表展示下单日期、客户、PO编号、商品ID、商品名称、数量、担当、状态和操作入口。",
        ],
        "screenshot": "订单管理列表、订单组汇总、导入按钮和导入结果提示。",
    },
    {
        "name": "订单行详情、状态流转与附件",
        "purpose": "用于查看订单行完整信息，维护订单处理状态，记录关键变更和相关附件。",
        "flow": [
            "在订单管理列表点击查看。",
            "打开订单行详情窗口。",
            "查看客户、PO、商品、数量、价格、担当、供应商、状态等信息。",
            "根据业务进度更新状态。",
            "上传合同、回单、报价单、送货凭证等附件。",
            "查看操作日志了解历史修改记录。",
        ],
        "features": [
            "支持状态：待订货、已订货、已到货、已送货、待开票、已开票、已结算。",
            "状态变更会影响首页待办和订单组汇总状态。",
            "关键字段修改会记录操作人、时间、字段、修改前值、修改后值。",
            "支持附件上传、下载和删除。",
            "成本、毛利等敏感字段按角色控制显示和编辑。",
        ],
        "screenshot": "订单行详情弹窗、状态更新区域、操作日志和附件区域。",
    },
    {
        "name": "开票导入与匹配",
        "purpose": "用于把开票清单导入系统，并自动匹配对应订单行，减少人工核对。",
        "flow": [
            "准备开票 Excel 清单。",
            "进入系统开票导入入口。",
            "上传开票 Excel。",
            "系统按客户、PO、商品ID、数量等信息匹配订单行。",
            "匹配成功后更新订单行开票日期、开票金额和开票状态。",
            "匹配失败或存在多条候选时进入错误清单。",
        ],
        "features": [
            "支持开票清单导入。",
            "支持自动匹配订单行。",
            "支持记录匹配失败原因。",
            "已匹配开票的订单行可参与提成结算。",
        ],
        "screenshot": "开票导入结果、订单行开票状态变化。",
    },
    {
        "name": "提成规则与提成结算",
        "purpose": "用于按照客户确认的提成规则，对已开票订单进行月度提成计算和结果留存。",
        "flow": [
            "进入提成结算菜单。",
            "维护或查看提成规则。",
            "选择需要结算的月份。",
            "点击计算提成。",
            "系统生成结算批次，并展示汇总和明细。",
            "确认后可导出提成明细。",
        ],
        "features": [
            "支持维护提成规则名称、受益人、比例、生效日期和版本。",
            "仅已开票且未结算的订单行参与结算。",
            "结算结果展示已开票金额、销售提成、客户返点等金额。",
            "结算结果保存规则快照，规则后续变化不影响历史结算。",
            "支持提成结算明细导出。",
        ],
        "screenshot": "提成规则列表、结算月份选择、结算汇总和明细。",
    },
    {
        "name": "Excel导出",
        "purpose": "用于将订单数据和提成数据导出为 Excel，方便线下核对、归档或发送给相关人员。",
        "flow": [
            "在订单管理或提成结算页面选择需要查看的数据。",
            "根据筛选条件查询数据。",
            "点击导出 Excel。",
            "系统生成 Excel 文件并下载。",
        ],
        "features": [
            "订单行可按当前筛选条件导出。",
            "提成结算明细可导出。",
            "导出结果与页面显示保持一致。",
            "无权限人员导出时不会包含成本、毛利等敏感字段。",
        ],
        "screenshot": "订单导出按钮、提成导出按钮、导出文件示例位置。",
    },
    {
        "name": "部署与演示数据",
        "purpose": "用于支持系统在本地或服务器环境运行，并提供演示数据方便客户试用和确认。",
        "flow": [
            "启动后端服务和前端页面。",
            "使用测试账号登录。",
            "查看已初始化的客户、供应商、SKU、订单和提成数据。",
            "按业务流程进行试用确认。",
        ],
        "features": [
            "提供前端和后端项目。",
            "提供 Docker 部署配置。",
            "提供客户、供应商、SKU、订单、提成等演示数据。",
            "支持后续接入正式数据库和客户真实数据。",
        ],
        "screenshot": "系统登录地址、演示数据首页效果。",
    },
]


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_width(cell, width_dxa):
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_w = tc_pr.first_child_found_in("w:tcW")
    if tc_w is None:
        tc_w = OxmlElement("w:tcW")
        tc_pr.append(tc_w)
    tc_w.set(qn("w:w"), str(width_dxa))
    tc_w.set(qn("w:type"), "dxa")


def set_table_geometry(table, widths):
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl = table._tbl
    tbl_pr = tbl.tblPr
    tbl_w = tbl_pr.first_child_found_in("w:tblW")
    if tbl_w is None:
        tbl_w = OxmlElement("w:tblW")
        tbl_pr.append(tbl_w)
    tbl_w.set(qn("w:w"), str(sum(widths)))
    tbl_w.set(qn("w:type"), "dxa")

    tbl_ind = tbl_pr.first_child_found_in("w:tblInd")
    if tbl_ind is None:
        tbl_ind = OxmlElement("w:tblInd")
        tbl_pr.append(tbl_ind)
    tbl_ind.set(qn("w:w"), "120")
    tbl_ind.set(qn("w:type"), "dxa")

    grid = tbl.tblGrid
    for child in list(grid):
        grid.remove(child)
    for width in widths:
        grid_col = OxmlElement("w:gridCol")
        grid_col.set(qn("w:w"), str(width))
        grid.append(grid_col)

    for row in table.rows:
        for idx, cell in enumerate(row.cells):
            set_cell_width(cell, widths[idx])
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER


def set_cell_text(cell, text, bold=False, color=None):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    run = p.add_run(text)
    run.bold = bold
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(10)
    if color:
        run.font.color.rgb = RGBColor.from_string(color)


def add_heading(doc, text, level=1):
    p = doc.add_paragraph(style=f"Heading {level}")
    run = p.add_run(text)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    return p


def add_body(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.10
    run = p.add_run(text)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(11)
    return p


def add_bullet(doc, text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run(text)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(10.5)
    return p


def add_number(doc, text):
    p = doc.add_paragraph(style="List Number")
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run(text)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(10.5)
    return p


def add_info_table(doc, rows):
    table = doc.add_table(rows=len(rows), cols=2)
    table.style = "Table Grid"
    set_table_geometry(table, [2500, 6860])
    for row_idx, (label, value) in enumerate(rows):
        set_cell_text(table.cell(row_idx, 0), label, bold=True, color="1F4D78")
        set_cell_text(table.cell(row_idx, 1), value)
        set_cell_shading(table.cell(row_idx, 0), "F2F4F7")
    doc.add_paragraph()
    return table


def add_screenshot_placeholder(doc, caption):
    table = doc.add_table(rows=2, cols=1)
    table.style = "Table Grid"
    set_table_geometry(table, [9360])
    cell = table.cell(0, 0)
    set_cell_shading(cell, "F8FAFC")
    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(18)
    p.paragraph_format.space_after = Pt(18)
    run = p.add_run("【界面截图】")
    run.bold = True
    run.font.size = Pt(16)
    run.font.color.rgb = RGBColor(31, 77, 120)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    desc = table.cell(1, 0)
    set_cell_shading(desc, "FFFFFF")
    set_cell_text(desc, f"截图说明：{caption}")
    doc.add_paragraph()


def add_confirmation_row(doc, module_name):
    table = doc.add_table(rows=2, cols=4)
    table.style = "Table Grid"
    set_table_geometry(table, [2200, 2500, 2300, 2360])
    headers = ["确认模块", "确认结果", "客户意见", "确认人/日期"]
    for idx, header in enumerate(headers):
        set_cell_text(table.cell(0, idx), header, bold=True, color="1F4D78")
        set_cell_shading(table.cell(0, idx), "F2F4F7")
    values = [module_name, "□ 符合  □ 需调整", "", ""]
    for idx, value in enumerate(values):
        set_cell_text(table.cell(1, idx), value)
    doc.add_paragraph()


def apply_styles(doc):
    section = doc.sections[0]
    section.top_margin = Cm(2.54)
    section.bottom_margin = Cm(2.54)
    section.left_margin = Cm(2.54)
    section.right_margin = Cm(2.54)
    section.header_distance = Cm(1.25)
    section.footer_distance = Cm(1.25)

    normal = doc.styles["Normal"]
    normal.font.name = "Calibri"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(11)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.10

    for style_name, size, color, before, after in [
        ("Heading 1", 16, "2E74B5", 16, 8),
        ("Heading 2", 13, "2E74B5", 12, 6),
        ("Heading 3", 12, "1F4D78", 8, 4),
    ]:
        style = doc.styles[style_name]
        style.font.name = "Calibri"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        style.font.size = Pt(size)
        style.font.color.rgb = RGBColor.from_string(color)
        style.font.bold = True
        style.paragraph_format.space_before = Pt(before)
        style.paragraph_format.space_after = Pt(after)


def build_doc():
    doc = Document()
    apply_styles(doc)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title.paragraph_format.space_after = Pt(6)
    run = title.add_run("系统功能确认文档")
    run.bold = True
    run.font.size = Pt(24)
    run.font.color.rgb = RGBColor(11, 37, 69)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    subtitle.paragraph_format.space_after = Pt(18)
    run = subtitle.add_run(PROJECT_NAME)
    run.font.size = Pt(14)
    run.font.color.rgb = RGBColor(31, 77, 120)
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    add_info_table(doc, [
        ("项目名称", PROJECT_NAME),
        ("文档用途", "供客户对系统功能范围、操作流程和页面展示进行确认。"),
        ("确认对象", "系统菜单、功能模块、操作流程、数据展示和导入导出范围。"),
        ("确认方式", "客户逐项查看功能说明和界面截图后，在确认栏填写意见并签字确认。"),
    ])

    add_heading(doc, "一、确认说明", 1)
    add_body(doc, "本文档用于对捷粤科技订单与提成管理系统当前功能进行确认。文档按照客户日常使用系统的菜单和业务流程拆分功能模块，说明每个模块的用途、主要操作流程和核心功能点。")
    add_body(doc, "请客户结合系统演示页面逐项核对。如功能符合预期，可在对应确认栏勾选“符合”；如需调整，请在客户意见中写明调整内容。")

    add_heading(doc, "二、功能模块清单", 1)
    table = doc.add_table(rows=1, cols=4)
    table.style = "Table Grid"
    set_table_geometry(table, [900, 2400, 4560, 1500])
    for idx, header in enumerate(["序号", "模块名称", "主要用途", "是否确认"]):
        set_cell_text(table.cell(0, idx), header, bold=True, color="1F4D78")
        set_cell_shading(table.cell(0, idx), "F2F4F7")
    for idx, module in enumerate(MODULES, start=1):
        row = table.add_row()
        values = [str(idx), module["name"], module["purpose"], "□ 是  □ 否"]
        for col, value in enumerate(values):
            set_cell_text(row.cells[col], value)
    doc.add_page_break()

    add_heading(doc, "三、功能模块确认明细", 1)
    for idx, module in enumerate(MODULES, start=1):
        add_heading(doc, f"{idx}. {module['name']}", 2)
        add_heading(doc, "模块用途", 3)
        add_body(doc, module["purpose"])

        add_heading(doc, "操作流程", 3)
        for step in module["flow"]:
            add_number(doc, step)

        add_heading(doc, "核心功能点", 3)
        for feature in module["features"]:
            add_bullet(doc, feature)

        add_screenshot_placeholder(doc, module["screenshot"])
        add_heading(doc, "模块确认栏", 3)
        add_confirmation_row(doc, module["name"])

    doc.add_page_break()
    add_heading(doc, "四、整体确认意见", 1)
    add_body(doc, "请客户根据系统演示和本文档说明填写整体确认意见。若存在需调整事项，请列明模块名称、调整内容和优先级。")

    table = doc.add_table(rows=5, cols=2)
    table.style = "Table Grid"
    set_table_geometry(table, [2200, 7160])
    rows = [
        ("确认意见", "□ 功能符合当前阶段需求，可进入下一步实施/试运行。\n□ 功能基本符合需求，需按下方意见调整后确认。\n□ 功能暂不符合需求，需重新评估范围。"),
        ("需调整事项", "\n\n\n"),
        ("客户单位", ""),
        ("客户代表签字", ""),
        ("确认日期", "______年____月____日"),
    ]
    for idx, (label, value) in enumerate(rows):
        set_cell_text(table.cell(idx, 0), label, bold=True, color="1F4D78")
        set_cell_shading(table.cell(idx, 0), "F2F4F7")
        set_cell_text(table.cell(idx, 1), value)

    add_body(doc, "说明：客户签字确认后，本文档可作为当前阶段系统功能范围和后续优化沟通的依据。")

    footer = doc.sections[0].footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    footer.text = f"{PROJECT_NAME} | 系统功能确认文档"

    doc.save(OUTPUT)


if __name__ == "__main__":
    build_doc()
