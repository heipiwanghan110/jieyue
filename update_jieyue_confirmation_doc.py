from docx import Document


WORK_DOC = r"D:\WorkGZJA\jieyue_confirmation_with_screenshots_work.docx"
FINAL_DOC = r"D:\WorkGZJA\捷粤科技订单与提成管理系统_系统功能确认文档_含截图.docx"


def replace_paragraph(doc, old, new):
    for para in doc.paragraphs:
        if para.text == old:
            para.text = new
            return True
    raise ValueError(f"paragraph not found: {old}")


def replace_table_cell(doc, old, new):
    replaced = False
    for table in doc.tables:
        for row in table.rows:
            for cell in row.cells:
                if cell.text == old:
                    cell.text = new
                    replaced = True
    if not replaced:
        raise ValueError(f"cell not found: {old}")


def set_cell(doc, table_index, row_index, cell_index, text):
    doc.tables[table_index].rows[row_index].cells[cell_index].text = text


def set_cell_paragraph(doc, table_index, row_index, cell_index, paragraph_index, text):
    doc.tables[table_index].rows[row_index].cells[cell_index].paragraphs[paragraph_index].text = text


def main():
    doc = Document(WORK_DOC)

    replace_paragraph(
        doc,
        "本文档用于对捷粤科技订单与提成管理系统当前功能进行确认。文档按照客户日常使用系统的菜单和业务流程拆分功能模块，说明每个模块的用途、主要操作流程和核心功能点。",
        "本文档用于对捷粤科技订单与提成管理系统当前功能进行确认。文档按系统菜单拆分模块，简要说明模块用途、主要操作和当前需补充事项。",
    )
    replace_paragraph(
        doc,
        "请客户结合系统演示页面逐项核对。如功能符合预期，可在对应确认栏勾选“符合”；如需调整，请在客户意见中写明调整内容。",
        "请客户结合系统演示页面逐项核对。当前暂缺的报表或导入模板已在对应模块中标注，后续可按确认意见继续补充。",
    )

    replace_table_cell(
        doc,
        "用于让管理人员和业务人员快速了解当前订单处理情况，进入系统后优先看到待处理事项。",
        "用于查看首页待办和统计信息；统计报表区域因报表模板缺失，当前标注为待补充。",
    )
    replace_table_cell(
        doc,
        "用于维护商品资料和客户料号对应关系，减少订单导入后的人工补充工作。",
        "用于维护商品资料和客户料号对应关系；SKU 导入模板当前缺失，待补充模板后再导入。",
    )
    replace_table_cell(
        doc,
        "用于把客户 Excel 订单模板导入系统，并以订单行为核心进行后续处理和查询。",
        "用于维护和查询订单行；订单导入模板当前缺失，待补充模板后再启用导入。",
    )

    replace_paragraph(
        doc,
        "用于让管理人员和业务人员快速了解当前订单处理情况，进入系统后优先看到待处理事项。",
        "用于让管理人员和业务人员快速了解当前订单处理情况。首页应包含统计报表区域，但当前因报表模板缺失，相关统计报表暂标注为待补充。",
    )
    replace_paragraph(
        doc,
        "查看待处理订单行、待订货、待开票、本月提成等指标。",
        "查看待处理订单行、待订货、待开票、本月提成等基础指标。",
    )
    replace_paragraph(
        doc,
        "查看最近订单行，了解近期订单处理状态。",
        "查看最近订单行，了解近期订单处理状态。",
    )
    replace_paragraph(
        doc,
        "展示待处理订单行数量。",
        "展示待处理订单行、待订货、待开票、本月提成等基础指标。",
    )
    replace_paragraph(
        doc,
        "展示待订货和待开票数量。",
        "首页统计报表模板当前缺失，统计报表区域暂作为待补充项体现。",
    )
    replace_paragraph(
        doc,
        "展示本月提成金额。",
        "展示最近订单行，便于快速追踪业务进度。",
    )
    replace_paragraph(
        doc,
        "展示最近订单行，便于快速追踪业务进度。",
        "首页数据会按照当前登录人的权限范围展示。",
    )
    replace_paragraph(
        doc,
        "首页数据会按照当前登录人的权限范围展示。",
        "后续补齐报表模板后，再完善首页统计报表展示。",
    )
    set_cell_paragraph(
        doc,
        4,
        0,
        0,
        2,
        "首页工作台：展示待处理订单、待订货、待开票、本月提成和最近订单行。首页统计报表因报表模板缺失，当前在文档中标注为待补充。",
    )
    set_cell(
        doc,
        4,
        1,
        0,
        "截图说明：首页基础指标卡片、最近订单行列表；统计报表模板缺失，暂未纳入完整展示。",
    )

    replace_paragraph(
        doc,
        "用于维护商品资料和客户料号对应关系，减少订单导入后的人工补充工作。",
        "用于维护商品资料和客户料号对应关系，减少订单导入后的人工补充工作。SKU 导入模板当前缺失，批量导入需待模板补充后启用。",
    )
    replace_paragraph(
        doc,
        "需要批量初始化时，可使用 SKU Excel 导入。",
        "需要批量初始化时，待补充 SKU 导入模板后再使用 Excel 导入。",
    )
    replace_paragraph(
        doc,
        "支持 SKU 批量导入，并返回成功数量、失败数量和错误原因。",
        "SKU 导入模板当前缺失；模板补充后再支持批量导入和错误反馈。",
    )
    set_cell_paragraph(
        doc,
        10,
        0,
        0,
        2,
        "SKU资料：展示客户商品ID、客户料号、内部SKU、默认供应商及价格信息。SKU 导入模板当前缺失，批量导入作为待补充项。",
    )
    set_cell(
        doc,
        10,
        1,
        0,
        "截图说明：SKU 列表、SKU 编辑表单；SKU 导入模板缺失，导入功能待模板补充后确认。",
    )

    replace_paragraph(
        doc,
        "用于把客户 Excel 订单模板导入系统，并以订单行为核心进行后续处理和查询。",
        "用于维护订单行并跟踪订单处理过程。订单导入模板当前缺失，导入功能待模板补充后再确认。",
    )
    replace_paragraph(
        doc,
        "下载标准订单导入模板。",
        "订单导入模板当前缺失，待补充模板后再下载或导入。",
    )
    replace_paragraph(
        doc,
        "按模板整理 Excel 后上传导入。",
        "模板补充后，按模板整理 Excel 并上传导入。",
    )
    replace_paragraph(
        doc,
        "系统按每一行 Excel 生成一条订单行。",
        "导入启用后，系统按每一行 Excel 生成一条订单行。",
    )
    replace_paragraph(
        doc,
        "支持标准订单模板导入。",
        "订单导入模板当前缺失，标准模板导入暂作为待补充项。",
    )
    replace_paragraph(
        doc,
        "支持旧销售组模板过渡导入。",
        "模板补充后再确认标准模板和旧模板过渡导入范围。",
    )
    set_cell_paragraph(
        doc,
        12,
        0,
        0,
        2,
        "订单管理：展示订单查询、订单组归集和订单行台账。订单导入模板当前缺失，导入入口和模板下载作为待补充项。",
    )
    set_cell(
        doc,
        12,
        1,
        0,
        "截图说明：订单管理列表、订单组汇总；订单导入模板缺失，导入结果待模板补充后确认。",
    )

    set_cell_paragraph(
        doc,
        20,
        0,
        0,
        2,
        "Excel导出：展示订单管理页面中的导出Excel入口。订单导入模板当前缺失，下载模板和导入入口作为待补充项。",
    )
    set_cell(
        doc,
        20,
        1,
        0,
        "截图说明：订单导出按钮、提成导出按钮；订单导入模板缺失，模板下载待补充后确认。",
    )

    doc.save(WORK_DOC)
    doc.save(FINAL_DOC)


if __name__ == "__main__":
    main()
