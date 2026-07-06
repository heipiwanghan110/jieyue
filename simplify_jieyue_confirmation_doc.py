from docx import Document


SOURCE_PATH = r"D:\WorkGZJA\jieyue_confirmation_with_screenshots_work.docx"
DOC_PATH = r"D:\WorkGZJA\捷粤科技订单与提成管理系统_系统功能确认文档_含截图.docx"
WORK_PATH = r"D:\WorkGZJA\jieyue_confirmation_simplified_work.docx"


def replace_exact_paragraph(doc, old, new):
    for paragraph in doc.paragraphs:
        if paragraph.text == old:
            paragraph.text = new
            return
    raise ValueError(f"paragraph not found: {old}")


def set_table_cell(doc, table_index, row_index, cell_index, text):
    doc.tables[table_index].rows[row_index].cells[cell_index].text = text


def set_caption_text(doc, table_index, text):
    cell = doc.tables[table_index].rows[0].cells[0]
    if len(cell.paragraphs) >= 3:
        cell.paragraphs[2].text = text
    else:
        cell.paragraphs[-1].text = text


def find_heading(doc, text):
    for index, paragraph in enumerate(doc.paragraphs):
        if paragraph.text == text:
            return index
    raise ValueError(f"heading not found: {text}")


def section_end(doc, start_index):
    for index in range(start_index + 1, len(doc.paragraphs)):
        style_name = doc.paragraphs[index].style.name
        if style_name == "Heading 2" or style_name == "Heading 1":
            return index
    return len(doc.paragraphs)


def subsection_range(doc, section_start, section_stop, title):
    title_index = None
    for index in range(section_start + 1, section_stop):
        paragraph = doc.paragraphs[index]
        if paragraph.style.name == "Heading 3" and paragraph.text == title:
            title_index = index
            break
    if title_index is None:
        raise ValueError(f"subsection not found: {title}")

    stop = section_stop
    for index in range(title_index + 1, section_stop):
        style_name = doc.paragraphs[index].style.name
        if style_name == "Heading 3" or style_name == "Heading 2":
            stop = index
            break
    return title_index + 1, stop


def fill_block(doc, start, stop, lines):
    capacity = stop - start
    if len(lines) > capacity:
        raise ValueError(f"too many lines for block: {len(lines)} > {capacity}")
    for offset in range(capacity):
        paragraph = doc.paragraphs[start + offset]
        paragraph.text = lines[offset] if offset < len(lines) else ""


def update_module(doc, heading, purpose, steps, points):
    start = find_heading(doc, heading)
    stop = section_end(doc, start)
    block_start, block_stop = subsection_range(doc, start, stop, "模块用途")
    fill_block(doc, block_start, block_stop, [purpose])

    block_start, block_stop = subsection_range(doc, start, stop, "操作流程")
    fill_block(doc, block_start, block_stop, steps)

    block_start, block_stop = subsection_range(doc, start, stop, "核心功能点")
    fill_block(doc, block_start, block_stop, points)


def main():
    doc = Document(SOURCE_PATH)

    replace_exact_paragraph(
        doc,
        "本文档用于对捷粤科技订单与提成管理系统当前功能进行确认。文档按系统菜单拆分模块，简要说明模块用途、主要操作和当前需补充事项。",
        "本文档用于确认捷粤科技订单与提成管理系统当前已实现的功能范围。",
    )
    replace_exact_paragraph(
        doc,
        "请客户结合系统演示页面逐项核对。当前暂缺的报表或导入模板已在对应模块中标注，后续可按确认意见继续补充。",
        "请客户结合系统页面核对功能。暂缺内容已在对应模块中标注。",
    )

    module_summary = {
        1: "按账号角色登录系统，控制菜单和数据范围。",
        2: "查看首页待办、基础指标和最近订单；统计报表模板暂缺。",
        3: "维护客户资料，供订单导入和销售归属使用。",
        4: "维护供应商资料，供 SKU 和订单采购信息使用。",
        5: "维护 SKU、价格和提成比例；SKU 导入模板暂缺。",
        6: "维护订单行台账和订单组；订单导入模板暂缺。",
        7: "查看订单详情，更新状态，管理附件和操作记录。",
        8: "导入开票清单并匹配订单行。",
        9: "按已开票订单计算月度提成并导出明细。",
        10: "导出订单和提成数据；订单导入模板下载暂缺。",
        11: "确认系统运行环境和演示数据。",
    }
    for row_index, text in module_summary.items():
        set_table_cell(doc, 1, row_index, 2, text)

    modules = {
        "1. 登录与角色权限": {
            "purpose": "用于用户登录、退出和角色菜单控制。",
            "steps": ["打开登录页。", "输入账号和密码。", "登录后进入对应菜单。", "使用完毕后退出登录。"],
            "points": ["支持管理员、销售员、销售组长、仓库等角色。", "不同角色看到的菜单和数据范围不同。", "退出后需要重新登录。"],
        },
        "2. 首页工作台": {
            "purpose": "用于查看首页待办、基础指标和最近订单。",
            "steps": ["登录后进入首页。", "查看待处理、待订货、待开票、本月提成等指标。", "查看最近订单行。", "点击左侧菜单进入业务页面。"],
            "points": ["展示基础指标和最近订单。", "首页统计报表模板当前缺失，暂作为待补充项。", "数据按当前登录人的权限范围展示。"],
        },
        "3. 客户基础资料": {
            "purpose": "用于维护客户信息，供订单和销售统计使用。",
            "steps": ["进入客户基础资料。", "查询客户。", "新增或编辑客户。", "维护客户编号、名称、联系人和销售组。"],
            "points": ["支持客户查询、新增和编辑。", "客户别名用于导入时识别客户。", "停用客户不再作为新订单有效客户。"],
        },
        "4. 供应商资料": {
            "purpose": "用于维护供应商信息，供 SKU 和订单引用。",
            "steps": ["进入供应商资料。", "查询供应商。", "新增或编辑供应商。", "维护联系人、联系方式、品类和状态。"],
            "points": ["支持供应商查询、新增和编辑。", "供应商可被 SKU 或订单行引用。", "停用供应商不建议用于新订单。"],
        },
        "5. SKU资料": {
            "purpose": "用于维护商品资料、客户料号、价格和提成比例。SKU 导入模板当前缺失。",
            "steps": ["进入 SKU资料。", "查询 SKU。", "新增或编辑 SKU。", "维护商品、价格、默认供应商和提成比例。", "SKU 导入模板补充后再启用批量导入。"],
            "points": ["支持 SKU 查询、新增和编辑。", "可维护成本价、销售价和销售提成 A-E。", "SKU 导入模板当前缺失，导入功能待补充。", "订单录入时可根据 SKU 带出商品信息。"],
        },
        "6. 订单导入与订单管理": {
            "purpose": "用于维护订单行台账和订单组。订单导入模板当前缺失。",
            "steps": ["进入订单行台账或订单组分析。", "按客户、商品或状态查询订单。", "查看订单行和订单组。", "订单导入模板补充后再启用导入。", "需要时导出订单行数据。"],
            "points": ["订单行是采购、送货、开票和提成的处理基础。", "订单组用于按客户、日期、担当汇总查看。", "订单导入模板当前缺失，标准导入待补充。", "导入启用后应返回成功和失败原因。", "订单列表展示日期、客户、商品、数量、担当和状态。"],
        },
        "7. 订单行详情、状态流转与附件": {
            "purpose": "用于查看订单明细、更新状态和管理附件。",
            "steps": ["在订单行台账点击查看。", "查看订单完整信息。", "按业务进度更新状态。", "上传或查看附件。", "查看操作日志。"],
            "points": ["支持待订货、已订货、已到货、已送货、待开票、已开票、已结算。", "状态变化会影响首页和订单组汇总。", "关键修改会记录操作日志。", "支持附件上传、下载和删除。", "成本、毛利等敏感字段按角色控制。"],
        },
        "8. 开票导入与匹配": {
            "purpose": "用于导入开票清单，并匹配对应订单行。",
            "steps": ["准备开票 Excel。", "上传开票清单。", "系统按客户、PO、商品和数量匹配订单。", "匹配成功后更新开票信息。", "匹配失败时返回原因。"],
            "points": ["支持开票清单导入。", "支持自动匹配订单行。", "支持记录匹配失败原因。", "已开票订单可参与提成结算。"],
        },
        "9. 提成规则与提成结算": {
            "purpose": "用于按已开票订单计算月度提成。",
            "steps": ["进入提成结算。", "选择结算月份。", "点击计算提成。", "查看汇总和明细。", "导出提成明细。"],
            "points": ["仅已开票且未结算订单参与计算。", "提成比例取自 SKU 配置。", "结算结果保留规则快照。", "支持提成明细导出。"],
        },
        "10. Excel导出": {
            "purpose": "用于导出订单和提成数据。",
            "steps": ["进入订单或提成页面。", "按条件筛选数据。", "点击导出 Excel。", "下载导出文件。"],
            "points": ["订单行可按筛选条件导出。", "提成明细可导出。", "导出内容与权限范围一致。", "订单导入模板下载当前缺失，待补充。"],
        },
        "11. 部署与演示数据": {
            "purpose": "用于确认系统可运行，并提供演示数据试用。",
            "steps": ["启动前端和后端服务。", "使用测试账号登录。", "查看演示数据。", "按业务流程试用。"],
            "points": ["提供前端、后端和 Docker 配置。", "提供客户、供应商、SKU、订单和提成演示数据。", "后续可接入正式数据库和真实数据。"],
        },
    }

    for heading, content in modules.items():
        update_module(doc, heading, content["purpose"], content["steps"], content["points"])

    captions = {
        4: "首页工作台：展示基础指标和最近订单。统计报表模板缺失，暂未完整展示。",
        10: "SKU资料：展示 SKU 列表和编辑信息。SKU 导入模板缺失，批量导入待补充。",
        12: "订单管理：展示订单查询、订单组和订单行台账。订单导入模板缺失。",
        20: "Excel导出：展示订单和提成导出入口。订单导入模板下载待补充。",
    }
    for table_index, text in captions.items():
        set_caption_text(doc, table_index, text)

    replace_exact_paragraph(
        doc,
        "请客户根据系统演示和本文档说明填写整体确认意见。若存在需调整事项，请列明模块名称、调整内容和优先级。",
        "请客户根据系统演示和本文档填写整体确认意见。若需调整，请写明模块和调整内容。",
    )
    replace_exact_paragraph(
        doc,
        "说明：客户签字确认后，本文档可作为当前阶段系统功能范围和后续优化沟通的依据。",
        "说明：客户确认后，本文档作为当前阶段功能范围和后续调整依据。",
    )

    doc.save(WORK_PATH)
    doc.save(DOC_PATH)


if __name__ == "__main__":
    main()
