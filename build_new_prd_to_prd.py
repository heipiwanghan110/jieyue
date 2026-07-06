from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT_DOCX = Path("D:/WorkGZJA/捷粤科技订单与提成管理系统_PRD_新版.docx")
OUT_MD = Path("D:/WorkGZJA/捷粤科技订单与提成管理系统_PRD_新版.md")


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
        cell = table.rows[0].cells[i]
        cell.text = ""
        p = cell.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(header)
        set_font(run, 9, True, "1F4D78")
        shade(cell, "F2F4F7")
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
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


prd = {
    "problem": [
        "客户目前依赖外贸系统导出的 Excel 和各销售组自有模板维护订单、商品、供应商、成本、开票、提成和利润信息。各销售组模板字段不统一，客户侧没有强订单头概念，一行数据就是一条最小业务记录。现有方式导致订单状态分散、SKU/客户料号/商品ID映射困难、成本和毛利依赖人工公式、提成返点计算耗时、销售组之间敏感信息难以隔离。",
        "客户希望建设一个轻量化 Java Web 系统，在不引入重型 ERP 的前提下，将现有 Excel 台账结构化、权限化、可导入导出、可跟踪状态并可自动计算提成。系统需要贴近现有 Excel 使用习惯，同时为后续采购、收发货、开票、回款等功能扩展预留清晰的数据基础。"
    ],
    "solution": [
        "建设“捷粤科技订单与提成管理系统”。系统以订单行为业务核心，以销售订单组作为轻量归集层。客户 Excel 每一行导入后形成一条订单行；系统按客户、日期、担当/销售组归集为订单组，用于查询、汇总和批量操作，但采购、收发货、开票、回款和提成都继续以订单行为核心。",
        "一期产品围绕六个核心页面交付：首页、订单管理、SKU资料、供应商资料、客户基础资料、提成结算。系统支持标准 Excel 模板导入、旧销售组模板过渡兼容、SKU 匹配、客户和供应商基础资料维护、订单状态跟进、提成结算与 Excel 导出。"
    ],
}

user_stories = [
    "As an 管理员, I want to log in to the system, so that I can securely manage company order and commission data.",
    "As an 管理员, I want to see a homepage with pending order lines, pending purchases, pending invoices, and monthly commission totals, so that I can understand daily operating pressure quickly.",
    "As an 管理员, I want the homepage to show recent order lines, so that I can quickly spot newly imported or recently changed records.",
    "As an 管理员, I want the system to explain the difference between order groups and order lines, so that users do not misunderstand the business model.",
    "As an 销售组长, I want to see only my sales group’s order lines, so that sensitive data from other teams is isolated.",
    "As an 销售员, I want to see only my assigned order lines, so that I can focus on my own follow-up work.",
    "As an 销售员, I want to search order lines by customer, product ID, and status, so that I can quickly find the work I need to process.",
    "As an 销售员, I want to import customer Excel orders, so that I do not need to manually enter each row.",
    "As an 管理员, I want each Excel row to become one order line, so that the system preserves the customer’s current business granularity.",
    "As an 管理员, I want order lines to be grouped by customer, date, and担当/sales group, so that the list remains easy to read without losing row-level accuracy.",
    "As an 管理员, I want to download a standard import template, so that all sales groups can gradually use the same data format.",
    "As an 管理员, I want to support legacy sales group templates during migration, so that historical and transitional data can be imported.",
    "As an 管理员, I want import errors to be shown by row and reason, so that users can fix Excel data efficiently.",
    "As an 销售员, I want the system to match SKU by customer and product ID, so that product information can be filled automatically.",
    "As an 销售员, I want the system to match SKU by customer material code when product ID is missing, so that incomplete customer exports can still be processed.",
    "As an 管理员, I want SKU records to include product ID, customer material code, name, model, brand, unit, default supplier, cost price, and sale price, so that order lines can be completed automatically.",
    "As an 管理员, I want to batch import SKU data, so that 6000+ SKU records can be initialized quickly.",
    "As an 销售员, I want order lines to show product name, quantity, 담당, status, and amount, so that the table feels familiar like Excel but is easier to manage.",
    "As an 销售员, I want to update an order line’s status, so that pending purchase, arrival, delivery, invoice, and settlement progress can be tracked.",
    "As a 仓库人员, I want to confirm arrival and delivery status on order lines, so that warehouse execution can be reflected without a full inventory module.",
    "As an 管理员, I want order group status to be derived from order line statuses, so that partial delivery, partial invoice, and partial payment scenarios are represented correctly.",
    "As an 销售员, I want to upload attachments to an order line, so that contracts, receipts, quotations, or delivery proofs are kept with the relevant record.",
    "As an 管理员, I want customer records to include customer code, customer name, customer department, buyer, purchaser, sales group, and status, so that order import and reporting have stable master data.",
    "As an 管理员, I want customer aliases to be supported, so that different Excel customer names can map to the same customer.",
    "As an 管理员, I want supplier records to include supplier name, contact person, contact method, category, cooperation status, and notes, so that purchasing data can be reused.",
    "As an 销售员, I want supplier and cost information to be filled from SKU or supplier records, so that manual cost entry is reduced.",
    "As an 授权用户, I want to manually adjust supplier or cost on an order line, so that exceptions can be handled without changing master data.",
    "As a 财务人员, I want to import invoice data and match it to order lines, so that commission can be calculated based on invoiced records.",
    "As a 财务人员, I want unmatched invoice rows to be reported, so that I can resolve PO or product ID mismatches.",
    "As an 管理员, I want monthly commission calculation by invoiced order lines, so that sales commission can be generated automatically.",
    "As an 管理员, I want commission summary cards for invoiced amount, sales commission, and customer rebate, so that settlement results are easy to review.",
    "As a 财务人员, I want commission details by担当, customer, invoiced amount, commission rate, and commission amount, so that payout review is traceable.",
    "As an 管理员, I want commission rules to support up to five distribution objects, so that the current template columns 销售提成1-5 can be represented.",
    "As an 管理员, I want commission rules to be versioned, so that future rule changes do not alter historical settlement results.",
    "As an 管理员, I want sales amount, cost amount, gross profit, gross profit rate, net profit, and commission to be calculated by the system, so that Excel formulas are no longer the source of truth.",
    "As an 管理员, I want tax rate to be configurable per line or default setting, so that records using 1.13 or other tax factors can be handled accurately.",
    "As a 销售组长, I want reports by customer, sales group, status, and month, so that I can review sales performance.",
    "As a 财务人员, I want order and commission data exported to Excel, so that existing reconciliation workflows can continue.",
    "As an 管理员, I want exported Excel files to obey the same permission rules as the UI, so that users cannot bypass sensitive field controls.",
    "As an 管理员, I want operation logs for imports, edits, status changes, price changes, commission calculation, attachment uploads, and permission changes, so that important changes are auditable.",
    "As an 管理员, I want role-based menu access, so that users only see relevant modules.",
    "As an 管理员, I want field-level control for gross profit, net profit, commission, and customer rebate, so that sensitive information is protected.",
    "As an 实施人员, I want Docker deployment configuration, so that the system can be deployed consistently.",
    "As an 测试人员, I want end-to-end test data from the customer Excel template, so that import, SKU matching, status, invoice, and commission can be verified.",
    "As a 客户负责人, I want a simple high-fidelity prototype matching the final navigation, so that the business team can confirm product scope before development.",
]

implementation_decisions = [
    "Use Java 17, Spring Boot, Maven, and MySQL 8 for the backend system.",
    "Use a modern web frontend with a simple enterprise admin layout. The current prototype defines six top-level modules: 首页, 订单管理, SKU资料, 供应商资料, 客户基础资料, 提成结算.",
    "Model orders with a two-layer structure: Sales Order Group and Order Line. Order Group is an aggregation layer; Order Line is the source of truth.",
    "Treat one imported Excel row as one Order Line. This preserves the customer’s current operating model and prevents later purchase, delivery, invoice, payment, and commission workflows from being constrained by an artificial order header.",
    "Generate Order Groups by customer + order date + 담당/sales group. Order Groups provide display, summary, and batch operation convenience only.",
    "Derive Order Group summary fields from Order Lines, including line count, amount totals, and summary status.",
    "Build a dedicated import module that supports the standard future template first and legacy sales group templates as a migration/transition capability.",
    "Store import batches and import row errors so users can review, fix, and re-import failed rows.",
    "Build a SKU matching module with a stable interface: given customer, product ID, customer material code, and optional aliases, return matched SKU data or a structured unmatched reason.",
    "Build a pricing calculation module that takes quantity, tax rate, sale price, and cost price and returns tax-inclusive/tax-exclusive totals, gross profit, and gross profit rate.",
    "Build a commission calculation module that takes invoiced order lines and active commission rule snapshots, then returns settlement summaries and settlement details.",
    "Keep commission rules versioned and store rule snapshots on calculated results so historical settlements are traceable.",
    "Support up to five commission/rebate distribution objects in the rule model, but do not hard-code the UI or database as only five fixed columns internally.",
    "Represent 销售提成1-5 from the Excel template as export/display columns generated from normalized commission detail records.",
    "Add customer master data with customer code, name, alias, department, buyer, purchaser, sales group, status, and notes.",
    "Add supplier master data with supplier name, contact person, contact method, category, cooperation status, and notes.",
    "Allow SKU records to reference default supplier, default担当, cost price, sale price, and effective status.",
    "Implement order line status as configurable dictionary values, initially including 待订货, 已订货, 已到货, 已送货, 待开票, 已开票, 已结算.",
    "Map Excel 现况 into order line status where possible; unknown status values should be accepted into an exception or mapping workflow rather than silently discarded.",
    "Support order line attachments for contracts, receipts, quotations, delivery proofs, and related files.",
    "Invoice matching should initially use customer + PO fields + product ID + quantity, with unmatched and duplicate rows reported for manual handling.",
    "Keep payment/revenue collection as a reserved field/status in一期, unless the customer confirms a full 回款 module.",
    "Implement RBAC plus data scope plus field-level permission control. Data scope controls customer/order visibility; field-level control protects gross profit, net profit, commission, and rebate fields.",
    "Use operation logs for key business mutations including imports, edits, status changes, cost changes, commission calculation, attachment uploads, and permission changes.",
    "Keep the UI close to Excel behavior: filters, table lists, import, export, and simple edit dialogs should be the primary interaction style.",
    "Use Docker deployment assets for consistent local/test/production deployment, but do not require Redis in一期.",
]

testing_decisions = [
    "Tests should verify external behavior and business outcomes, not private implementation details.",
    "Import tests should use realistic customer Excel samples and assert generated order lines, order groups, errors, and SKU matching outcomes.",
    "SKU matching tests should cover exact product ID match, customer material code fallback, duplicate match, missing SKU, and disabled SKU.",
    "Pricing tests should cover tax-inclusive and tax-exclusive conversions, line totals, gross profit, gross profit rate, missing values, and non-standard tax rates.",
    "Status tests should cover valid transitions, unknown imported status mapping, and order group summary derivation from mixed order line statuses.",
    "Permission tests should verify that sales groups only see their own data and that sensitive fields are not returned by APIs or exports for unauthorized roles.",
    "Commission tests should cover monthly calculation from invoiced order lines, versioned rules, multiple distribution objects, fixed amount versus percentage if enabled, and settlement locking.",
    "Invoice matching tests should cover successful matching, unmatched rows, duplicate candidates, quantity mismatch, and PO variation.",
    "Export tests should verify that exported order and commission files reflect current filters and user permissions.",
    "End-to-end smoke tests should cover login, customer creation, supplier creation, SKU creation, order import, order status update, invoice marking, commission calculation, and export.",
]

out_of_scope = [
    "Full ERP purchasing workflow with approval, purchase order lifecycle, and supplier settlement.",
    "Complete inventory module with stock-in, stock-out, stock balance, stocktaking, and warehouse valuation.",
    "Automatic integration with the customer’s external trade system APIs.",
    "Automatic integration with finance, invoice, or bank collection systems.",
    "Mobile app or mini-program.",
    "Complex BI dashboards, large screen visualization, and advanced chart analytics.",
    "Automatic payment allocation and full accounts receivable reconciliation.",
    "Long-term maintenance of every sales group’s old Excel template as an equal first-class input format. Legacy templates are for migration or transition only unless separately confirmed.",
    "Net profit calculation based on tax, rent, salary, and other expenses unless the customer confirms allocation rules.",
]

further_notes = [
    "The current HTML/CSS prototype is available at D:/WorkGZJA/prototype/index.html and defines the preferred navigation and page scope.",
    "The customer Excel file 订单管理系统格式(2).xlsx shows that the future standard template should be the primary import target.",
    "The most important unresolved product risks are: 采购组 meaning, 担当 meaning, 现况 enum values, tax rate rules, 商品ID fallback matching, and 销售提成1-5 semantics.",
    "The project should proceed with configurable templates and rules rather than hard-coded Excel formulas.",
    "This PRD is produced as a local artifact because no issue tracker configuration or triage label vocabulary is available in this workspace."
]


def build_markdown():
    lines = [
        "# 捷粤科技订单与提成管理系统 PRD（新版）",
        "",
        "## Problem Statement",
        "",
    ]
    for item in prd["problem"]:
        lines += [item, ""]
    lines += ["## Solution", ""]
    for item in prd["solution"]:
        lines += [item, ""]
    lines += ["## User Stories", ""]
    for idx, story in enumerate(user_stories, 1):
        lines.append(f"{idx}. {story}")
    lines += ["", "## Implementation Decisions", ""]
    for item in implementation_decisions:
        lines.append(f"- {item}")
    lines += ["", "## Testing Decisions", ""]
    for item in testing_decisions:
        lines.append(f"- {item}")
    lines += ["", "## Out of Scope", ""]
    for item in out_of_scope:
        lines.append(f"- {item}")
    lines += ["", "## Further Notes", ""]
    for item in further_notes:
        lines.append(f"- {item}")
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
    run = p.add_run("捷粤科技订单与提成管理系统 PRD（新版）")
    set_font(run, 22, True, "0B2545")
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run("基于 to-prd 模板生成 | 汇总会议纪要、Excel模板、详细设计、HTML原型与Issues")
    set_font(run, 10.5, False, "555555")
    add_table(doc, ["项目", "内容"], [
        ("版本", "V2.0"),
        ("日期", "2026-06-09"),
        ("原型", "D:/WorkGZJA/prototype/index.html"),
        ("说明", "当前环境未配置 issue tracker，因此本 PRD 先作为本地交付文档生成。"),
    ], widths=[1.5, 5.0])

    heading(doc, "Problem Statement", 1)
    for item in prd["problem"]:
        para(doc, item)
    heading(doc, "Solution", 1)
    for item in prd["solution"]:
        para(doc, item)
    heading(doc, "User Stories", 1)
    for idx, story in enumerate(user_stories, 1):
        numbered(doc, idx, story)
    heading(doc, "Implementation Decisions", 1)
    for item in implementation_decisions:
        bullet(doc, item)
    heading(doc, "Testing Decisions", 1)
    for item in testing_decisions:
        bullet(doc, item)
    heading(doc, "Out of Scope", 1)
    for item in out_of_scope:
        bullet(doc, item)
    heading(doc, "Further Notes", 1)
    for item in further_notes:
        bullet(doc, item)
    doc.save(OUT_DOCX)


if __name__ == "__main__":
    build_markdown()
    build_docx()
    print(OUT_DOCX)
    print(OUT_MD)
