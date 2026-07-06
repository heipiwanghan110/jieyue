from datetime import date
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT = Path("D:/WorkGZJA/捷粤科技订单与提成系统详细设计说明书.docx")


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_text(cell, text, bold=False, color="000000"):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    run = p.add_run(str(text))
    run.bold = bold
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(9)
    run.font.color.rgb = RGBColor.from_string(color)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def set_table_widths(table, widths):
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    for row in table.rows:
        for idx, width in enumerate(widths):
            if idx < len(row.cells):
                row.cells[idx].width = Inches(width)


def add_table(doc, headers, rows, widths=None):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    hdr = table.rows[0].cells
    for i, h in enumerate(headers):
        set_cell_text(hdr[i], h, bold=True, color="1F4D78")
        set_cell_shading(hdr[i], "F2F4F7")
    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            set_cell_text(cells[i], value)
    if widths:
        set_table_widths(table, widths)
    doc.add_paragraph()
    return table


def add_kv_table(doc, rows):
    add_table(doc, ["项目", "说明"], rows, widths=[1.7, 4.8])


def add_heading(doc, text, level=1):
    p = doc.add_heading(text, level=level)
    for run in p.runs:
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    return p


def add_para(doc, text, style=None, bold_label=None):
    p = doc.add_paragraph(style=style)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.1
    if bold_label:
        r = p.add_run(bold_label)
        r.bold = True
        r.font.name = "Microsoft YaHei"
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r = p.add_run(text)
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(10.5)
    return p


def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(4)
        r = p.add_run(item)
        r.font.name = "Microsoft YaHei"
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        r.font.size = Pt(10.5)


def setup_styles(doc):
    section = doc.sections[0]
    section.top_margin = Inches(1)
    section.bottom_margin = Inches(1)
    section.left_margin = Inches(1)
    section.right_margin = Inches(1)
    section.header_distance = Inches(0.492)
    section.footer_distance = Inches(0.492)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.1

    for name, size, color, before, after in [
        ("Heading 1", 16, "2E74B5", 16, 8),
        ("Heading 2", 13, "2E74B5", 12, 6),
        ("Heading 3", 12, "1F4D78", 8, 4),
    ]:
        st = styles[name]
        st.font.name = "Microsoft YaHei"
        st._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = RGBColor.from_string(color)
        st.paragraph_format.space_before = Pt(before)
        st.paragraph_format.space_after = Pt(after)


def add_footer(doc):
    section = doc.sections[0]
    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("广州捷粤科技订单与提成系统详细设计说明书")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(8)
    r.font.color.rgb = RGBColor(0x55, 0x55, 0x55)


def cover(doc):
    for _ in range(3):
        doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("广州捷粤科技有限公司")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(16)
    r.font.bold = True
    r.font.color.rgb = RGBColor.from_string("1F4D78")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("订单与提成管理系统")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(26)
    r.font.bold = True
    r.font.color.rgb = RGBColor.from_string("0B2545")

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("系统详细设计说明书")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(20)
    r.font.bold = True
    r.font.color.rgb = RGBColor.from_string("2E74B5")

    doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("面向 Java Web 定制开发 | 订单明细行驱动 | SKU 映射 | 开票匹配 | 提成返点自动计算")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(11)
    r.font.color.rgb = RGBColor.from_string("555555")

    doc.add_paragraph()
    add_kv_table(doc, [
        ("文档版本", "V1.0"),
        ("编制日期", "2026-06-09"),
        ("依据资料", "2026-05-29 客户会议纪要、2026-06-01 销售订单系统设计会议纪要、既有定制开发建议方案 V1"),
        ("适用范围", "作为需求评审、开发设计、测试验收和项目交付的详细依据"),
    ])
    doc.add_page_break()


def build():
    doc = Document()
    setup_styles(doc)
    add_footer(doc)
    cover(doc)

    add_heading(doc, "一、文档目标与设计结论", 1)
    add_para(doc, "本说明书在会议纪要和既有方案基础上，将客户需求转化为可开发、可测试、可验收的系统详细设计。系统定位为轻量化 Java Web 应用，不建设重型 ERP，不做完整库存、移动端和财务系统深度对接，一期重点解决订单结构化、SKU 映射、订单状态跟踪、开票匹配、提成/返点计算、权限隔离与报表导出。")
    add_bullets(doc, [
        "核心数据粒度：客户现有外贸系统导出的 Excel 中“一行数据”就是最小业务记录，系统以“订单行”为采购、收发货、开票、回款和提成计算的核心。",
        "核心归集方式：在订单行之上增加“销售订单组/订单头”，按客户 + 日期 + 销售/销售组归集，用于查询、展示、批量操作和汇总，不作为唯一业务单据依据。",
        "核心业务入口：客户系统导出的 Excel 订单清单，经标准模板导入后生成销售订单组及订单行。",
        "核心自动化：通过 SKU、价格、供应商、提成规则等基础资料自动带出订单字段，减少手工 Excel 计算。",
        "核心风控：销售组之间数据隔离，客户返点金额和返点规则仅授权角色可见。",
        "核心技术路线：Java Spring Boot + MySQL，采用前后端分离或轻量模板渲染均可，建议优先前后端分离以便后续扩展。"
    ])
    add_table(doc, ["设计原则", "落地说明"], [
        ("贴近 Excel 使用习惯", "列表、筛选、导入、导出是高频入口，页面结构尽量接近客户现有台账，避免复杂审批流。"),
        ("订单组轻量化", "客户+日期+销售/销售组只负责归集和批量管理，不能替代原始 Excel 行，也不能强制要求同组内所有行同步采购、到货、开票或回款。"),
        ("行级管理", "销售人员、供应商、价格、状态、开票、回款、提成都绑定到订单行，支持同一订单组内不同物料归属不同人员、供应商和执行进度。"),
        ("先标准后例外", "优先从 SKU、价格、供应商、规则库带出默认值，允许授权人员在订单行上手工修正并记录变更。"),
        ("敏感信息最小可见", "返点对象、返点比例、返点金额、提成汇总结果按角色和数据范围严格控制。"),
        ("可验证交付", "每个模块均定义输入、处理规则、异常处理和验收标准，便于客户用真实样例验证。"),
    ], widths=[1.7, 4.8])

    add_heading(doc, "二、业务范围与边界", 1)
    add_heading(doc, "2.1 一期建设范围", 2)
    add_table(doc, ["模块", "范围说明", "关键交付"], [
        ("基础资料", "客户、供应商、销售组、人员、SKU、价格、提成/返点规则维护。", "基础资料页面、批量导入导出模板、校验规则。"),
        ("订单导入", "按标准 Excel 导入客户订单行，按客户+日期+销售/销售组归集为销售订单组。", "导入页面、导入结果、失败原因清单。"),
        ("订单管理", "查询、筛选、编辑订单组与订单行，维护销售人员、供应商、采购价、销售价、备注等字段。", "订单组列表、订单行详情、行级编辑。"),
        ("状态跟踪", "订单行支持订货、到货、送货三阶段状态，首页显示待办数量。", "状态按钮、待办视图、状态变更日志。"),
        ("开票匹配", "导入客户开票清单，按组合键匹配订单明细并标记已开票。", "开票导入、匹配结果、异常清单。"),
        ("提成返点", "基于不含税金额、SKU 规则、订单行归属计算内部提成和外部返点。", "月度计算、明细表、汇总表、导出。"),
        ("报表导出", "销售组业绩、订单状态、客户分布、提成返点明细与汇总。", "结构化表格报表、Excel 导出。"),
        ("权限管理", "角色、菜单、数据范围、敏感字段显示控制。", "角色配置、权限矩阵、登录鉴权。"),
    ], widths=[1.1, 3.4, 2.0])
    add_heading(doc, "2.2 一期不包含范围", 2)
    add_bullets(doc, [
        "不建设移动端 App 或小程序；一期仅支持桌面浏览器访问。",
        "不建设完整库存模块；仓库只确认到货、送货状态，不记录完整出入库流水和库存余额。",
        "不对接财务系统、客户系统 API 或电子发票平台；一期采用 Excel 导入和导出。",
        "不建设复杂审批流、大屏 BI、自动付款、自动回款核销；相关能力可作为二期扩展。",
        "不自动解决客户开票数据缺少唯一键的问题；系统提供组合匹配和异常清单，必要时人工确认。"
    ])

    add_heading(doc, "2.3 订单组与订单行建模原则", 2)
    add_para(doc, "根据会议纪要和客户现状，客户当前外贸系统导出的 Excel 没有严格订单头概念，业务人员实际按行维护。为兼顾页面管理和后续功能扩展，系统采用“订单组 + 订单行”的双层模型：订单组负责看得清，订单行负责算得准。")
    add_table(doc, ["层级", "生成方式", "业务定位", "后续功能影响"], [
        ("导入批次", "每次 Excel 上传生成一个批次。", "追踪来源文件、导入人、成功/失败行和错误原因。", "便于回溯问题、重新导入和批量撤销。"),
        ("销售订单组/订单头", "按客户 + 日期 + 销售/销售组归集订单行。", "用于列表展示、批量查询、汇总金额、汇总状态和批量操作。", "不作为采购、收发货、开票、回款、提成的唯一依据。"),
        ("销售订单行", "Excel 每一行生成一条订单行。", "最小业务记录，承载 PO、商品、SKU、数量、价格、销售员、供应商和状态。", "采购、到货、送货、开票、回款、提成均以订单行为核心。"),
    ], widths=[1.4, 1.8, 2.0, 1.3])
    add_bullets(doc, [
        "同一个订单组内的不同订单行，可以有不同 SKU、供应商、采购价、销售员、到货时间、送货时间、发票和回款状态。",
        "订单组状态只能由订单行汇总得出，例如部分已送货、部分已开票、部分已回款，不能反向强制覆盖全部订单行。",
        "如果后续建设采购模块，应从订单行生成采购需求；可按供应商再归集采购单，但源头仍追溯到订单行。",
        "如果后续建设回款模块，建议采用订单行 -> 发票明细 -> 回款记录的链路，支持一张发票对应多行、一笔回款对应多张发票。"
    ])

    add_heading(doc, "三、总体技术架构", 1)
    add_heading(doc, "3.1 推荐技术栈", 2)
    add_table(doc, ["层级", "推荐技术", "说明"], [
        ("前端", "Vue 3 + Element Plus / React + Ant Design", "以表格、筛选、弹窗、导入导出为主，组件库可显著提升交付效率。"),
        ("后端", "Java 17 + Spring Boot 3.x", "提供 REST API、业务服务、权限控制、任务处理和文件导入导出。"),
        ("持久层", "MyBatis-Plus 或 Spring Data JPA", "客户数据字段较多且需复杂查询，MyBatis-Plus 更利于定制 SQL 和报表。"),
        ("数据库", "MySQL 8.0", "适合中小型业务系统，支持事务、索引、视图和常规备份。"),
        ("缓存/任务", "Redis、Spring Scheduler（可选）", "一期可不用 Redis；若并发导入或异步任务增加，可引入。"),
        ("文件处理", "EasyExcel / Apache POI", "用于订单、SKU、开票、报表的 Excel 导入导出。"),
        ("安全", "Spring Security + JWT / Session", "小团队内网系统可用 Session；若前后端分离建议 JWT + 刷新机制。"),
        ("部署", "Nginx + Spring Boot Jar + MySQL", "单机云服务器即可承载一期，定期备份数据库和上传文件。"),
    ], widths=[1.1, 2.1, 3.3])
    add_heading(doc, "3.2 逻辑架构", 2)
    add_para(doc, "系统采用分层架构：表现层负责页面交互和 Excel 文件上传下载；接口层负责参数校验、鉴权和统一响应；业务层承载订单归集、SKU 匹配、价格带出、状态流转、开票匹配、提成计算等规则；数据层负责主数据、订单、规则、日志和报表查询。")
    add_table(doc, ["架构层", "职责", "关键对象"], [
        ("表现层", "订单列表、基础资料维护、导入导出、报表查询。", "Vue/React 页面、表单、表格、弹窗、文件上传。"),
        ("接口层", "登录认证、权限校验、参数校验、分页排序、统一异常。", "Controller、DTO、VO、GlobalExceptionHandler。"),
        ("业务层", "执行核心规则和事务控制。", "OrderService、SkuService、InvoiceService、CommissionService。"),
        ("数据层", "数据库访问、报表 SQL、批量写入。", "Mapper/Repository、Entity、Query Object。"),
        ("支撑层", "操作日志、导入批次、文件存储、系统配置。", "AuditLog、ImportBatch、FileStorage、Dict。"),
    ], widths=[1.2, 2.7, 2.6])

    add_heading(doc, "四、角色权限设计", 1)
    add_para(doc, "权限模型采用 RBAC + 数据范围 + 字段级敏感控制。角色决定功能入口，数据范围决定可访问哪些销售组/订单，字段级控制决定是否可查看返点、提成、毛利等敏感金额。")
    add_table(doc, ["角色", "典型用户", "数据范围", "主要权限", "敏感字段"], [
        ("管理员/负责人", "危总或指定管理员", "全公司", "基础资料、价格、规则、开票导入、提成计算、报表导出、用户权限。", "全部可见"),
        ("财务", "财务人员", "授权范围或全公司", "查看订单金额、开票状态、提成汇总，导出财务相关报表。", "提成可见；返点按授权可见"),
        ("销售组长", "各销售组负责人", "本销售组", "查看本组订单、分配销售人员、查看本组业绩统计。", "返点金额默认不可见"),
        ("销售员", "业务人员", "本人或授权订单行", "查看/维护本人订单行、确认订货、维护供应商和采购成本。", "返点金额不可见"),
        ("仓库", "仓库人员", "待到货/待送货明细", "确认到货、确认送货、查看待办清单。", "提成返点不可见"),
    ], widths=[1.0, 1.1, 1.0, 2.4, 1.0])
    add_bullets(doc, [
        "数据隔离：销售组长和销售员查询订单时，后端必须自动追加销售组或人员范围条件，不能仅依赖前端隐藏。",
        "字段脱敏：无权用户查询订单明细时，返点对象、返点比例、返点金额字段返回空值或脱敏文本。",
        "导出控制：报表导出沿用同一权限规则，不允许通过导出绕过页面字段控制。",
        "操作审计：价格修改、规则修改、开票导入、提成重算、状态回退等关键动作必须写入操作日志。"
    ])

    add_heading(doc, "五、核心业务流程设计", 1)
    add_heading(doc, "5.1 订单导入与归集流程", 2)
    add_table(doc, ["步骤", "处理规则", "异常处理"], [
        ("上传 Excel", "用户选择标准订单模板上传，系统生成导入批次号。", "文件格式不正确、缺少必填列时整批拒绝。"),
        ("字段校验", "校验客户、销售组、PO 编号、商品 ID/物料号、数量、单价等字段。", "行级错误进入失败清单，允许下载修正。"),
        ("订单组归集", "按下单日期 + 客户 + 销售/销售组生成或合并销售订单组。", "该归集只用于管理和展示，不改变“一行数据一条订单行”的业务事实。"),
        ("订单行生成", "Excel 每行客户物料生成一条订单行，保留 PO1、PO2、商品 ID、物料号等识别字段。", "疑似重复行标记预警，允许授权人员确认。"),
        ("SKU 匹配", "按客户 + 商品 ID，或客户 + 物料号匹配内部 SKU。", "未匹配进入异常清单，可手工绑定后重新匹配。"),
        ("默认值带出", "带出 SKU、名称、规格、品牌、销售人员、供应商、采购价、销售价、提成规则。", "缺失价格或供应商时允许暂存，但状态标记为待完善。"),
    ], widths=[1.1, 3.3, 2.1])

    add_heading(doc, "5.2 订单状态流程", 2)
    add_para(doc, "状态流转以订单行为单位。销售订单组状态由订单行汇总得到，例如所有行均已送货则订单组为已送货，部分行已送货则订单组为部分送货。系统不得通过订单组状态直接覆盖全部订单行，避免影响部分采购、部分到货、部分开票和部分回款场景。")
    add_table(doc, ["状态", "触发角色", "入口", "说明"], [
        ("待分配", "管理员/销售组长", "导入后自动产生", "缺少销售人员、SKU 或关键规则时进入待分配。"),
        ("待订货", "销售员", "订单明细操作按钮", "销售确认供应商和采购成本后点击订货。"),
        ("已订货/待到货", "销售员", "订货确认", "表示已向供应商执行采购或确认采购安排。"),
        ("已到货/待送货", "仓库", "到货确认", "仓库收到货物后确认到货。"),
        ("已送货", "仓库", "送货确认", "货物已安排送达客户。"),
        ("已开票", "管理员/财务", "开票导入匹配", "客户开票清单匹配成功后标记。"),
        ("已结算", "管理员/财务", "月度提成结算", "提成/返点计算完成并确认。"),
    ], widths=[1.2, 1.1, 1.5, 2.7])

    add_heading(doc, "5.3 开票匹配与提成触发", 2)
    add_para(doc, "客户开票信息当前缺少稳定唯一键，因此一期采用组合键匹配：客户 + PO 编号 1 + PO 编号 2 + 商品 ID + 数量。若仍存在重复，系统输出候选明细，由授权人员确认；会议纪要中提到“随机匹配任意一条不影响最终结算”的情况，可作为低风险重复场景的备选策略，但建议保留人工确认入口。")
    add_bullets(doc, [
        "开票清单导入后，系统先进行字段和金额校验，再匹配订单明细行。",
        "匹配成功的明细行写入发票号、开票日期、开票金额、开票批次和匹配方式。",
        "匹配失败、数量不一致、金额差异超阈值、重复候选等情况进入异常清单。",
        "提成和返点仅对已开票且未结算的订单明细行参与月度计算。",
        "月度结算确认后锁定计算结果；如需调整，必须通过重算申请或管理员操作并记录日志。"
    ])

    add_heading(doc, "六、数据模型详细设计", 1)
    add_para(doc, "以下为一期推荐的核心数据库表。字段命名采用英文下划线，金额字段建议统一使用 DECIMAL(18, 4)，比例字段使用 DECIMAL(10, 6)，日期使用 DATE，时间戳使用 DATETIME。所有业务表建议包含 id、created_by、created_at、updated_by、updated_at、deleted_flag 或 status 等审计字段。")
    add_table(doc, ["表名", "中文名", "用途"], [
        ("sys_user", "用户表", "登录账号、姓名、手机、状态、所属销售组。"),
        ("sys_role", "角色表", "管理员、财务、销售组长、销售员、仓库等角色。"),
        ("sys_user_role", "用户角色表", "用户与角色多对多关系。"),
        ("sys_permission", "权限表", "菜单、按钮、接口权限。"),
        ("biz_customer", "客户表", "客户名称、客户编码、所属行业、状态。"),
        ("biz_supplier", "供应商表", "供应商名称、联系方式、状态。"),
        ("biz_sales_group", "销售组表", "销售组名称、组长、数据范围。"),
        ("biz_sku", "SKU 表", "内部 SKU、客户、商品 ID、物料号、名称、规格、品牌。"),
        ("biz_sku_supplier_price", "SKU 供应商价格表", "供应商、采购价、销售价、生效日期、默认标记。"),
        ("biz_commission_rule", "提成返点规则表", "SKU、内部提成率、外部返点对象、比例/固定金额、生效区间。"),
        ("ord_order_group", "销售订单组/订单头表", "按客户+日期+销售/销售组归集后的轻量订单头，用于展示、汇总和批量操作。"),
        ("ord_order_line", "订单行表", "Excel 原始行映射，承载物料、SKU、销售人员、供应商、价格、状态、毛利、开票和回款状态。"),
        ("fin_invoice_import", "开票导入批次表", "开票文件、导入人、导入时间、成功失败数量。"),
        ("fin_invoice_line", "开票明细表", "发票号、客户、PO、商品 ID、数量、金额、匹配结果。"),
        ("fin_commission_settlement", "月度结算批次表", "月份、结算状态、确认人、确认时间。"),
        ("fin_commission_detail", "提成返点明细表", "订单行、对象类型、对象名称、比例、金额、结算批次。"),
        ("sys_import_error", "导入错误表", "批次、行号、字段、错误原因、原始值。"),
        ("sys_audit_log", "操作日志表", "操作人、模块、动作、前后值、IP、时间。"),
    ], widths=[1.8, 1.5, 3.2])

    add_heading(doc, "6.1 订单组关键字段", 2)
    add_table(doc, ["字段", "类型建议", "说明", "来源"], [
        ("group_no", "VARCHAR(50)", "销售订单组编号，系统生成。", "系统生成"),
        ("order_date", "DATE", "归集日期，通常取客户下单日期或导入业务日期。", "导入/系统"),
        ("customer_id", "BIGINT", "客户。", "导入匹配"),
        ("sales_group_id", "BIGINT", "销售组。", "导入/用户选择"),
        ("sales_user_id", "BIGINT", "销售人员；若同组内多销售，可为空并由订单行承载。", "导入/汇总"),
        ("line_count", "INT", "订单行数量。", "系统汇总"),
        ("total_amount", "DECIMAL(18,4)", "订单组销售金额汇总。", "系统汇总"),
        ("summary_status", "VARCHAR(30)", "汇总状态，如部分到货、部分开票、已完成。", "系统汇总"),
        ("import_batch_id", "BIGINT", "来源导入批次。", "系统生成"),
    ], widths=[1.7, 1.4, 2.3, 1.1])

    add_heading(doc, "6.2 订单行关键字段", 2)
    add_table(doc, ["字段", "类型建议", "说明", "来源"], [
        ("order_group_id", "BIGINT", "所属销售订单组。", "系统生成"),
        ("line_no", "INT", "订单组内行号。", "系统生成"),
        ("customer_dept", "VARCHAR(100)", "客户部门。", "导入"),
        ("buyer_name", "VARCHAR(100)", "订购人/需求人。", "导入"),
        ("po_no_1", "VARCHAR(100)", "主 PO 编号。", "导入"),
        ("po_no_2", "VARCHAR(100)", "子 PO/SEQ 编号。", "导入"),
        ("customer_material_no", "VARCHAR(100)", "客户物料号，可为空。", "导入"),
        ("customer_product_id", "VARCHAR(100)", "客户商品 ID，建议必填。", "导入"),
        ("sku_id", "BIGINT", "内部 SKU。", "系统匹配/手工绑定"),
        ("product_name", "VARCHAR(255)", "内部标准品名。", "SKU 带出/手工"),
        ("spec_model", "VARCHAR(255)", "规格型号。", "SKU 带出/手工"),
        ("brand", "VARCHAR(100)", "品牌。", "SKU 带出/手工"),
        ("quantity", "DECIMAL(18,4)", "数量。", "导入"),
        ("sale_price_tax_included", "DECIMAL(18,4)", "含税销售单价。", "导入/价格表"),
        ("purchase_price_tax_included", "DECIMAL(18,4)", "含税采购单价。", "价格表/手工"),
        ("tax_rate", "DECIMAL(10,6)", "税率，默认按系统配置。", "系统配置"),
        ("sales_user_id", "BIGINT", "负责销售人员，绑定到行。", "SKU 带出/分配"),
        ("supplier_id", "BIGINT", "供应商。", "SKU 价格表/手工"),
        ("line_status", "VARCHAR(30)", "订货/到货/送货状态。", "状态流转"),
        ("invoice_status", "VARCHAR(30)", "未开票/已开票/已结算。", "开票导入/结算"),
        ("payment_status", "VARCHAR(30)", "未回款/部分回款/已回款，预留回款模块使用。", "系统/后续模块"),
        ("gross_profit_amount", "DECIMAL(18,4)", "毛利金额。", "系统计算"),
        ("gross_profit_rate", "DECIMAL(10,6)", "毛利率。", "系统计算"),
    ], widths=[1.7, 1.4, 2.3, 1.1])

    add_heading(doc, "七、核心计算规则", 1)
    add_heading(doc, "7.1 金额与毛利", 2)
    add_para(doc, "系统需同时支持含税与不含税口径。若导入单价为含税价，则不含税金额 = 含税金额 / (1 + 税率)。若客户最终确认模板提供不含税价，则公式需按字段口径调整。")
    add_table(doc, ["项目", "公式"], [
        ("销售含税金额", "销售含税单价 × 数量"),
        ("采购含税金额", "采购含税单价 × 数量"),
        ("销售不含税金额", "销售含税金额 ÷ (1 + 税率)"),
        ("采购不含税金额", "采购含税金额 ÷ (1 + 税率)"),
        ("含税毛利", "销售含税金额 - 采购含税金额"),
        ("未税毛利", "销售不含税金额 - 采购不含税金额"),
        ("含税毛利率", "含税毛利 ÷ 销售含税金额"),
        ("未税毛利率", "未税毛利 ÷ 销售不含税金额"),
    ], widths=[1.8, 4.7])

    add_heading(doc, "7.2 提成与返点", 2)
    add_para(doc, "内部销售提成和外部客户返点统一抽象为“分润规则”。规则可以按 SKU 配置默认值，订单行生成时带出规则快照；后续 SKU 规则变化默认只影响新订单，不回写历史订单。")
    add_table(doc, ["规则项", "设计说明"], [
        ("计算基础", "默认按已开票订单明细行的不含税销售金额计算。"),
        ("内部提成", "提成金额 = 不含税销售金额 × 内部提成率；对象通常为订单行销售人员。"),
        ("外部返点", "返点金额 = 不含税销售金额 × 返点率，或按固定金额配置；对象为客户侧相关人员或客户账户。"),
        ("多人分润", "单个订单行最多支持 5 个分润对象，包含内部提成和外部返点。"),
        ("规则快照", "订单行保存规则版本、比例和对象快照，避免后续规则调整影响历史可追溯性。"),
        ("结算锁定", "月度结算确认后生成 fin_commission_detail，锁定结果，后续调整需生成冲正或重算记录。"),
        ("权限控制", "销售员不可见外部返点对象和金额；管理员/负责人可见全部。"),
    ], widths=[1.5, 5.0])

    add_heading(doc, "八、接口与页面设计", 1)
    add_heading(doc, "8.1 后端 REST API 分组", 2)
    add_table(doc, ["接口分组", "示例接口", "说明"], [
        ("认证权限", "POST /api/auth/login、GET /api/me、GET /api/menus", "登录、当前用户、菜单权限。"),
        ("基础资料", "/api/customers、/api/suppliers、/api/sales-groups、/api/users", "客户、供应商、销售组、人员维护。"),
        ("SKU", "/api/skus、POST /api/skus/import、GET /api/skus/template", "SKU 查询、维护、导入、模板下载。"),
        ("价格", "/api/sku-prices、POST /api/sku-prices/import", "采购价、销售价、供应商价格维护。"),
        ("订单", "/api/order-groups、/api/order-lines、POST /api/orders/import", "订单组查询、订单行详情、订单导入、行级编辑。"),
        ("状态", "POST /api/order-lines/{id}/confirm-order、confirm-arrival、confirm-delivery", "订货、到货、送货确认。"),
        ("开票", "POST /api/invoices/import、GET /api/invoices/match-results", "开票导入、匹配结果、异常清单。"),
        ("提成", "POST /api/settlements/calculate、POST /api/settlements/{id}/confirm", "月度计算、确认、导出。"),
        ("报表", "/api/reports/sales、/api/reports/status、/api/reports/commission", "销售、状态、提成返点报表。"),
        ("日志", "/api/audit-logs、/api/import-errors", "操作日志、导入错误。"),
    ], widths=[1.3, 2.8, 2.4])

    add_heading(doc, "8.2 主要页面", 2)
    add_table(doc, ["页面", "核心组件", "关键交互"], [
        ("首页工作台", "待分配、待订货、待到货、待送货卡片；快捷筛选入口。", "点击卡片跳转订单明细列表并自动带入筛选条件。"),
        ("订单导入", "模板下载、文件上传、导入预览、错误下载。", "导入前校验字段，导入后展示成功/失败数量。"),
        ("订单组列表", "按客户、日期、销售/销售组归集展示；显示行数、金额和汇总状态。", "用于快速查看和批量进入，不作为唯一业务处理单据。"),
        ("订单行列表", "多条件筛选、列配置、导出、批量操作。", "按客户、销售组、销售员、状态、日期、开票状态、回款状态筛选。"),
        ("订单组详情", "订单组信息、订单行表格、状态记录、操作日志。", "行级编辑销售人员、供应商、价格、备注；订单组仅做汇总。"),
        ("SKU 管理", "SKU 列表、导入、客户商品 ID/物料号映射。", "输入商品 ID 自动查找 SKU；未匹配可新增。"),
        ("价格管理", "供应商价格、标准采购价、标准销售价、生效日期。", "新增价格后仅影响新订单，历史订单保留快照。"),
        ("开票导入", "开票 Excel 上传、匹配结果、异常处理。", "失败记录可导出，重复候选可人工选择。"),
        ("提成结算", "月份选择、计算、结果预览、确认、导出。", "确认前可重算；确认后锁定并写日志。"),
        ("权限管理", "用户、角色、菜单、数据范围。", "按销售组配置数据权限，敏感字段按角色控制。"),
    ], widths=[1.4, 2.6, 2.5])

    add_heading(doc, "九、导入导出设计", 1)
    add_para(doc, "导入功能是本系统成功落地的关键。所有导入均采用“模板下载 -> 用户填写/整理 -> 上传校验 -> 预览结果 -> 确认入库 -> 错误导出”的统一模式。")
    add_table(doc, ["导入类型", "必填字段", "校验重点", "入库策略"], [
        ("订单导入", "下单日期、销售/销售组、客户、PO、商品 ID或物料号、数量、单价。", "销售组客户存在、数量金额合法、商品标识至少一个存在。", "按行入库，再按客户+日期+销售/销售组生成订单组；失败行不影响成功行。"),
        ("SKU 导入", "客户、商品 ID、SKU、名称、规格、品牌。", "客户+商品 ID 唯一；允许一物多码。", "存在则更新，不存在则新增，记录导入批次。"),
        ("价格导入", "SKU、供应商、采购价、销售价、生效日期。", "价格非负、生效日期合法、供应商存在。", "新增价格版本，默认不覆盖历史订单。"),
        ("开票导入", "客户、PO1、PO2、商品 ID、数量、开票日期、开票金额、发票号。", "组合键匹配、金额差异、重复候选。", "匹配成功写回订单行，失败进入异常清单。"),
        ("规则导入", "SKU、对象类型、对象名称、比例/固定金额、生效日期。", "对象存在、比例范围、最多 5 个对象。", "生成规则版本，订单创建时取有效版本。"),
    ], widths=[1.2, 2.0, 2.0, 1.3])

    add_heading(doc, "十、非功能设计", 1)
    add_table(doc, ["类别", "设计要求"], [
        ("性能", "常规列表查询 3 秒内响应；单次导入 5000 行以内建议 1 分钟内完成，超过时采用异步批次。"),
        ("数据量", "一期按 6000+ SKU、每日订单导入、3-5 年历史数据设计索引和归档策略。"),
        ("安全", "登录鉴权、密码加密存储、接口权限校验、数据范围控制、敏感字段脱敏。"),
        ("审计", "价格、规则、状态、开票、结算、权限变更必须记录操作日志和前后值。"),
        ("备份", "MySQL 每日自动备份，保留最近 7 天日备份、最近 4 周周备份；上传文件按批次留存。"),
        ("可维护", "导入模板、字典、税率、状态枚举、提成规则尽量配置化；代码中避免硬编码客户字段。"),
        ("兼容", "支持 Chrome、Edge 最新稳定版；页面按桌面端 1366px 以上宽度设计。"),
        ("异常恢复", "导入过程使用事务或批次状态，失败可重新导入；结算重算需保留历史记录。"),
    ], widths=[1.3, 5.2])

    add_heading(doc, "十一、测试与验收设计", 1)
    add_para(doc, "验收建议使用客户提供的真实模板、至少 5 行完整样例数据、SKU 初始化表、价格与供应商表、提成/返点规则表、权限清单和报表样式。测试用例需覆盖正常路径、边界数据和异常数据。")
    add_table(doc, ["验收项", "验收标准"], [
        ("订单导入", "标准模板可成功导入；失败行提示准确；Excel 每行生成一条订单行；同日同客户同销售/销售组归集为同一订单组。"),
        ("SKU 匹配", "输入客户商品 ID 或物料号可自动匹配 SKU；未匹配项进入异常清单并可手工绑定。"),
        ("价格带出", "新订单按最新有效价格带出采购价、销售价、供应商；历史订单不被新价格反向修改。"),
        ("状态流转", "销售员可确认订货；仓库可确认到货和送货；首页待办数量按订单明细行统计。"),
        ("订单组汇总", "订单组状态、金额、行数由订单行汇总得出；部分到货、部分开票、部分回款场景显示准确。"),
        ("开票匹配", "开票清单可按组合键匹配明细；重复、失败、金额差异可输出异常清单。"),
        ("提成返点", "已开票明细可按不含税金额和规则计算内部提成、客户返点；结果可按月导出。"),
        ("权限隔离", "销售组只能查看本组数据；销售员不能查看返点金额；管理员可查看全量。"),
        ("报表导出", "销售组业绩、订单状态、客户订单分布、提成明细/汇总可按条件导出 Excel。"),
    ], widths=[1.5, 5.0])

    add_heading(doc, "十二、部署运维建议", 1)
    add_bullets(doc, [
        "服务器建议：2 核 4G 内存起步，40G 以上系统盘，按附件和导入文件增长另配数据盘或对象存储。",
        "部署结构：Nginx 负责静态资源和反向代理，Spring Boot 以 Jar 方式运行，MySQL 单实例部署。",
        "环境划分：至少提供测试环境和生产环境；客户真实数据先在测试环境完成导入验证。",
        "配置管理：数据库连接、文件目录、税率默认值、导入批次大小、JWT/Session 密钥通过配置文件管理。",
        "日志管理：应用日志按天滚动，保留 30 天；关键业务日志入库长期保留。",
        "数据备份：上线前导入初始 SKU 和价格后立即备份；生产每日自动备份并定期验证恢复。"
    ])

    add_heading(doc, "十三、风险与待确认事项", 1)
    add_table(doc, ["风险/待确认", "影响", "建议处理"], [
        ("客户 Excel 字段最终格式未定", "影响导入模板、字段映射和验收用例。", "上线前冻结标准模板，每列标注来源：系统带出/手工填写/下拉选择。"),
        ("开票数据缺少唯一键", "可能导致匹配重复或匹配失败。", "采用组合键+异常清单+人工确认，推动客户增加稳定标识。"),
        ("SKU 一物多码且持续新增", "影响 SKU 唯一性和价格带出准确性。", "以客户+商品 ID 作为主要匹配维度，保留备注和变更记录。"),
        ("提成返点规则可能变化", "影响历史计算追溯。", "使用规则版本和订单行规则快照，结算后锁定。"),
        ("敏感金额权限边界", "若规则不清，可能产生信息泄露或业务争议。", "客户需提供角色权限清单，开发按字段级权限实现。"),
        ("价格口径含税/未税未完全确认", "影响毛利率和提成计算。", "在模板中明确价格是否含税，系统保留税率字段和双口径计算。"),
        ("报表样式未完全提供", "影响最终导出格式。", "先交付标准结构化报表，客户提供样表后做格式微调。"),
    ], widths=[1.8, 2.0, 2.7])

    add_heading(doc, "十四、后续扩展建议", 1)
    add_bullets(doc, [
        "客户系统接口对接：若客户系统支持 API，可由 Excel 导入升级为接口拉取。",
        "轻量库存模块：在仓库确认到货/送货基础上扩展入库、出库、库存余额、盘点。",
        "财务系统对接：对接发票、收款、凭证或应收账款系统，减少人工核对。",
        "移动端查看：为销售和仓库提供移动端待办查看与状态确认。",
        "BI 分析：在结构化数据稳定后建设客户、SKU、销售组、毛利趋势等多维分析。"
    ])

    add_heading(doc, "十五、附录：建议项目里程碑", 1)
    add_table(doc, ["阶段", "周期建议", "主要工作", "输出物"], [
        ("需求确认", "2-3 个工作日", "确认模板、字段来源、权限、报表、样例数据。", "确认版需求清单、导入模板、验收样例。"),
        ("原型与详细设计", "3-5 个工作日", "页面原型、数据库设计、接口清单、计算规则确认。", "原型、详细设计说明书、字段字典。"),
        ("系统开发", "15-30 个工作日", "基础资料、订单导入、状态、开票、提成、报表、权限。", "测试环境系统、功能说明。"),
        ("联调测试", "5-10 个工作日", "使用客户真实样例测试导入、匹配、提成、权限和报表。", "测试问题清单、修复记录。"),
        ("上线培训", "2-3 个工作日", "初始数据导入、关键用户培训、上线支持。", "生产系统、操作说明、验收确认。"),
    ], widths=[1.0, 1.1, 2.8, 1.6])

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build()
