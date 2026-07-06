import fs from "node:fs/promises";
import { Presentation, PresentationFile } from "@oai/artifact-tool";

const OUT = "D:/WorkGZJA/outputs/AI工作协助科普培训.pptx";
const PREVIEW_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/preview";
const LAYOUT_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/layout";
const QA_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/qa";

const SLIDE = { width: 1280, height: 720 };
const FRAME = { left: 72, top: 64, width: 1136, height: 592 };
const C = {
  ink: "#111827",
  muted: "#667085",
  faint: "#F3F6F8",
  line: "#D8DEE8",
  blue: "#2563EB",
  cyan: "#06B6D4",
  green: "#16A34A",
  amber: "#F59E0B",
  red: "#DC2626",
  purple: "#7C3AED",
  slate: "#334155",
  white: "#FFFFFF",
};

async function writeBlob(path, blob) {
  await fs.writeFile(path, new Uint8Array(await blob.arrayBuffer()));
}

function addText(slide, text, position, style = {}) {
  const box = slide.shapes.add({
    geometry: "textbox",
    position,
    fill: "none",
    line: { style: "solid", fill: "none", width: 0 },
  });
  box.text = text;
  box.text.style = {
    fontFace: "Microsoft YaHei",
    fontSize: 20,
    color: C.ink,
    ...style,
  };
  return box;
}

function addRect(slide, position, fill = C.white, line = C.line, radius = "rounded-xl") {
  return slide.shapes.add({
    geometry: "roundRect",
    position,
    fill,
    line: { style: "solid", fill: line, width: 1 },
    borderRadius: radius,
  });
}

function addSlideTitle(slide, title, kicker = "") {
  if (kicker) {
    addText(slide, kicker, { left: 72, top: 42, width: 540, height: 26 }, {
      fontSize: 14,
      bold: true,
      color: C.blue,
    });
  }
  addText(slide, title, { left: 72, top: 76, width: 820, height: 52 }, {
    fontSize: 38,
    bold: true,
    color: C.ink,
  });
}

function addFooter(slide, index) {
  addText(slide, "AI 工作协助科普", { left: 72, top: 674, width: 260, height: 24 }, {
    fontSize: 13,
    color: "#98A2B3",
  });
  addText(slide, String(index).padStart(2, "0"), { left: 1160, top: 674, width: 48, height: 24 }, {
    fontSize: 13,
    color: "#98A2B3",
    alignment: "right",
  });
}

function bulletList(slide, items, x, y, w, gap = 42, color = C.blue, fontSize = 21) {
  items.forEach((item, i) => {
    const top = y + i * gap;
    slide.shapes.add({
      geometry: "ellipse",
      position: { left: x, top: top + 9, width: 9, height: 9 },
      fill: color,
      line: { style: "solid", fill: color, width: 0 },
    });
    addText(slide, item, { left: x + 24, top, width: w - 24, height: gap - 2 }, {
      fontSize,
      color: C.slate,
    });
  });
}

function card(slide, title, body, x, y, w, h, color = C.blue) {
  addRect(slide, { left: x, top: y, width: w, height: h }, C.white, C.line, "rounded-lg");
  slide.shapes.add({
    geometry: "rect",
    position: { left: x, top: y, width: 6, height: h },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
  addText(slide, title, { left: x + 22, top: y + 18, width: w - 36, height: 30 }, {
    fontSize: 24,
    bold: true,
    color: C.ink,
  });
  addText(slide, body, { left: x + 22, top: y + 58, width: w - 38, height: h - 70 }, {
    fontSize: 18,
    color: C.muted,
  });
}

function sectionSlide(p, part, title, subtitle, color) {
  const slide = p.slides.add();
  slide.background.fill = "#F7F9FC";
  slide.shapes.add({
    geometry: "rect",
    position: { left: 0, top: 0, width: 18, height: 720 },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
  addText(slide, part, { left: 88, top: 138, width: 360, height: 36 }, {
    fontSize: 22,
    bold: true,
    color,
  });
  addText(slide, title, { left: 88, top: 195, width: 900, height: 76 }, {
    fontSize: 54,
    bold: true,
    color: C.ink,
  });
  addText(slide, subtitle, { left: 92, top: 300, width: 760, height: 90 }, {
    fontSize: 24,
    color: C.muted,
  });
  return slide;
}

function addArrow(slide, x1, y1, x2, y2, color = C.line) {
  slide.shapes.add({
    geometry: "rightArrow",
    position: {
      left: Math.min(x1, x2),
      top: Math.min(y1, y2) - 7,
      width: Math.max(28, Math.abs(x2 - x1)),
      height: 14,
    },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
}

const p = Presentation.create({ slideSize: SLIDE });

// 1
{
  const slide = p.slides.add();
  slide.background.fill = "#F6F8FB";
  slide.shapes.add({
    geometry: "rect",
    position: { left: 0, top: 0, width: 1280, height: 720 },
    fill: {
      type: "gradient",
      stops: [
        { color: "#EFF6FF", offset: 0 },
        { color: "#F8FAFC", offset: 65000 },
        { color: "#ECFEFF", offset: 100000 },
      ],
    },
    line: { style: "solid", fill: "none", width: 0 },
  });
  addText(slide, "AI 工作协助科普", { left: 92, top: 150, width: 780, height: 72 }, {
    fontSize: 58,
    bold: true,
    color: C.ink,
  });
  addText(slide, "给已经会用豆包、DeepSeek 的同事：\n了解 AI 能做什么、怎么用得更稳、更省时间。", { left: 96, top: 250, width: 760, height: 94 }, {
    fontSize: 26,
    color: C.slate,
  });
  addRect(slide, { left: 874, top: 128, width: 268, height: 358 }, C.white, "#D8E4F2", "rounded-2xl");
  ["写文档", "读资料", "做表格", "写代码", "找风险"].forEach((label, i) => {
    const y = 164 + i * 58;
    slide.shapes.add({
      geometry: "ellipse",
      position: { left: 908, top: y + 7, width: 28, height: 28 },
      fill: [C.blue, C.green, C.amber, C.purple, C.cyan][i],
      line: { style: "solid", fill: "none", width: 0 },
    });
    addText(slide, label, { left: 952, top: y, width: 130, height: 42 }, {
      fontSize: 24,
      bold: true,
      color: C.ink,
    });
  });
  addText(slide, "内部分享 / 45-60 分钟", { left: 96, top: 598, width: 420, height: 28 }, {
    fontSize: 18,
    color: C.muted,
  });
}

// 2
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "今天不讲复杂理论，只解决三个问题", "开场");
  const q = [
    ["AI 到底是什么？", "用一句话建立共同认知。"],
    ["工作中能帮什么？", "从写、读、改、查、想、做到自动化。"],
    ["怎么开始用？", "选工具、提需求、验证结果。"],
  ];
  q.forEach(([t, b], i) => card(slide, t, b, 92 + i * 374, 230, 320, 176, [C.blue, C.green, C.purple][i]));
  addText(slide, "最后留一个现场项目：把大家的真实工作场景做成一次 AI 协作演示。", { left: 142, top: 500, width: 960, height: 44 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 2);
}

// 3
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "课程结构：四个部分 + 两个实用补充", "目录");
  const rows = [
    ["01", "AI 基础", "什么是大模型、语言模型、产品分类"],
    ["02", "AI 名词", "Prompt、RAG、Agent、MCP、Skill 等"],
    ["03", "AI 工具", "豆包/DeepSeek/Kimi、Cursor、Codex 等"],
    ["04", "现场项目", "带做一个简单项目，暂留空位"],
    ["+", "用好与避坑", "提问方法、数据安全、结果验证"],
  ];
  rows.forEach(([n, t, b], i) => {
    const y = 158 + i * 82;
    addText(slide, n, { left: 104, top: y + 6, width: 70, height: 36 }, {
      fontSize: 26,
      bold: true,
      color: i === 4 ? C.amber : C.blue,
      alignment: "center",
    });
    addRect(slide, { left: 190, top: y, width: 910, height: 58 }, C.white, "#E4EAF2", "rounded-lg");
    addText(slide, t, { left: 224, top: y + 12, width: 210, height: 30 }, {
      fontSize: 24,
      bold: true,
      color: C.ink,
    });
    addText(slide, b, { left: 460, top: y + 13, width: 560, height: 30 }, {
      fontSize: 20,
      color: C.muted,
    });
  });
  addFooter(slide, 3);
}

sectionSlide(p, "PART 01", "AI 基础认知", "先知道它是什么，再讨论怎么用。", C.blue);

// 5
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "一句话理解：大模型是“通用能力底座”", "AI 基础");
  card(slide, "模型", "负责理解、生成、推理。\n例如：大语言模型、多模态模型。", 90, 180, 310, 180, C.blue);
  card(slide, "产品", "把模型包装成可用工具。\n例如：豆包、DeepSeek、Kimi、ChatGPT。", 486, 180, 310, 180, C.green);
  card(slide, "工作流", "把工具接进具体业务。\n例如：写报告、查资料、整理数据、生成代码。", 882, 180, 310, 180, C.purple);
  addArrow(slide, 404, 270, 476, 270, "#AAB7C8");
  addArrow(slide, 800, 270, 872, 270, "#AAB7C8");
  addText(slide, "不要把 AI 当成“搜索框”，更像一个可以读材料、理解任务、帮你产出草稿的协作助手。", { left: 112, top: 456, width: 1040, height: 56 }, {
    fontSize: 26,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 5);
}

// 6
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "语言模型：擅长处理“文字里的工作”", "AI 基础");
  const items = [
    ["读", "总结文档、提炼要点、找风险"],
    ["写", "邮件、纪要、方案、PPT 大纲"],
    ["改", "润色、缩短、换语气、改格式"],
    ["想", "头脑风暴、方案对比、检查清单"],
    ["做", "生成表格、代码、脚本、流程图"],
  ];
  items.forEach(([t, b], i) => {
    const x = 112 + (i % 3) * 360;
    const y = i < 3 ? 180 : 390;
    card(slide, t, b, x, y, 290, 136, [C.blue, C.green, C.amber, C.purple, C.cyan][i]);
  });
  addText(slide, "关键限制：重要内容必须验证。", { left: 650, top: 458, width: 460, height: 42 }, {
    fontSize: 24,
    bold: true,
    color: C.red,
    alignment: "center",
  });
  addFooter(slide, 6);
}

// 7
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "发展脉络：从专用工具到通用助手", "AI 基础");
  const nodes = [
    ["规则系统", "人写规则\n适合固定流程"],
    ["机器学习", "从数据中学习\n分类、预测"],
    ["深度学习", "图像、语音、推荐\n能力变强"],
    ["大模型", "语言、多模态\n通用任务"],
    ["智能体", "会调工具\n能连续执行"],
  ];
  nodes.forEach(([t, b], i) => {
    const x = 98 + i * 226;
    addRect(slide, { left: x, top: 240, width: 170, height: 120 }, C.white, "#DCE3EE", "rounded-lg");
    addText(slide, t, { left: x + 12, top: 258, width: 146, height: 30 }, {
      fontSize: 22,
      bold: true,
      color: C.ink,
      alignment: "center",
    });
    addText(slide, b, { left: x + 14, top: 304, width: 142, height: 54 }, {
      fontSize: 16,
      color: C.muted,
      alignment: "center",
    });
    if (i < nodes.length - 1) addArrow(slide, x + 176, 300, x + 218, 300, "#AAB7C8");
  });
  addText(slide, "现在变化最大的是：AI 不再只做一个点功能，而是开始参与一整段工作流程。", { left: 145, top: 470, width: 990, height: 44 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 7);
}

// 8
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "常见产品怎么分类？", "AI 基础");
  const grid = [
    ["聊天助手", "豆包、DeepSeek、ChatGPT、通义、Kimi", "日常问答、写作、总结"],
    ["办公助手", "WPS AI、飞书妙记、钉钉 AI", "文档、会议、协同办公"],
    ["编程助手", "Cursor、Codex、Copilot", "读代码、改代码、生成项目"],
    ["图像/视频", "即梦、可灵、Midjourney、Runway", "海报、插图、短视频"],
    ["企业知识库", "RAG 问答、智能客服、内部助手", "基于公司资料回答"],
  ];
  grid.forEach(([a, b, c], i) => {
    const y = 150 + i * 82;
    addRect(slide, { left: 96, top: y, width: 1088, height: 58 }, C.white, "#E3E8F0", "rounded-lg");
    addText(slide, a, { left: 122, top: y + 12, width: 170, height: 30 }, { fontSize: 22, bold: true, color: C.ink });
    addText(slide, b, { left: 315, top: y + 13, width: 440, height: 30 }, { fontSize: 19, color: C.blue });
    addText(slide, c, { left: 790, top: y + 13, width: 320, height: 30 }, { fontSize: 19, color: C.muted });
  });
  addFooter(slide, 8);
}

sectionSlide(p, "PART 02", "AI 名词科普", "不用背定义，记住它在工作里解决什么问题。", C.green);

// 10
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "先掌握 4 个最常用词", "AI 名词");
  card(slide, "Prompt", "你给 AI 的任务说明。\n例：帮我把会议记录整理成纪要。", 88, 164, 500, 148, C.blue);
  card(slide, "Context", "AI 当前能看到的资料。\n例：客户需求、表格、项目代码。", 692, 164, 500, 148, C.green);
  card(slide, "Token", "AI 处理文本的预算。\n资料太长时，需要分段或摘要。", 88, 372, 500, 148, C.amber);
  card(slide, "Hallucination", "AI 一本正经地胡说。\n重要结论要查来源、算结果、找依据。", 692, 372, 500, 148, C.red);
  addFooter(slide, 10);
}

// 11
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "RAG：让 AI 先查资料，再回答", "AI 名词");
  const x = [116, 386, 656, 926];
  const labels = [
    ["公司资料", "制度、手册、项目文档"],
    ["检索", "找到相关片段"],
    ["大模型", "理解问题并组织答案"],
    ["可追溯回答", "回答 + 引用来源"],
  ];
  labels.forEach(([t, b], i) => {
    addRect(slide, { left: x[i], top: 230, width: 190, height: 132 }, C.white, "#DDE6F0", "rounded-lg");
    addText(slide, t, { left: x[i] + 14, top: 252, width: 162, height: 30 }, { fontSize: 22, bold: true, color: C.ink, alignment: "center" });
    addText(slide, b, { left: x[i] + 16, top: 300, width: 158, height: 40 }, { fontSize: 16, color: C.muted, alignment: "center" });
    if (i < 3) addArrow(slide, x[i] + 198, 296, x[i + 1] - 10, 296, "#AAB7C8");
  });
  addText(slide, "直观例子：把公司制度放进知识库，员工问“报销流程是什么”，AI 先查制度，再生成回答。", { left: 120, top: 464, width: 1040, height: 56 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 11);
}

// 12
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "Agent、Skill、MCP：让 AI 从聊天走向做事", "AI 名词");
  card(slide, "Agent 智能体", "能拆任务、连续执行、调用工具。\n例：读需求、列清单、生成 PPT。", 90, 170, 340, 170, C.purple);
  card(slide, "Skill 技能", "给 AI 一套固定做法。\n例：会议纪要技能、合同审查技能。", 470, 170, 340, 170, C.green);
  card(slide, "MCP 工具连接", "让 AI 连接外部系统。\n例：文件、浏览器、数据库、GitHub。", 850, 170, 340, 170, C.blue);
  addText(slide, "可以这样理解：Agent 是“会推进任务的人”，Skill 是“做事方法”，MCP 是“接工具的插座”。", { left: 118, top: 460, width: 1044, height: 68 }, {
    fontSize: 26,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 12);
}

sectionSlide(p, "PART 03", "主流工具怎么用", "工具不是越多越好，关键是选对场景。", C.purple);

// 14
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "工具选择：按任务类型选", "工具使用");
  const rows = [
    ["写作/总结", "豆包、DeepSeek、ChatGPT", "写邮件、润色、生成方案初稿"],
    ["长文档阅读", "Kimi、通义、ChatGPT", "读合同、需求、会议纪要"],
    ["办公协同", "WPS AI、飞书妙记", "文档、表格、会议记录"],
    ["代码/项目", "Cursor、Codex、Copilot", "读项目、改代码、做原型"],
    ["企业知识", "RAG 知识库/内部助手", "问制度、问产品、问项目"],
  ];
  rows.forEach(([task, tools, best], i) => {
    const y = 148 + i * 82;
    addRect(slide, { left: 88, top: y, width: 1104, height: 58 }, C.white, "#E5EAF2", "rounded-lg");
    addText(slide, task, { left: 118, top: y + 13, width: 160, height: 30 }, { fontSize: 21, bold: true, color: C.ink });
    addText(slide, tools, { left: 318, top: y + 13, width: 360, height: 30 }, { fontSize: 19, color: C.blue });
    addText(slide, best, { left: 720, top: y + 13, width: 390, height: 30 }, { fontSize: 19, color: C.muted });
  });
  addFooter(slide, 14);
}

// 15
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "聊天助手怎么用：别只问，要给材料和目标", "工具使用");
  addRect(slide, { left: 96, top: 165, width: 500, height: 332 }, "#FEF2F2", "#FECACA", "rounded-lg");
  addText(slide, "不太好的问法", { left: 126, top: 196, width: 300, height: 32 }, { fontSize: 26, bold: true, color: C.red });
  addText(slide, "“帮我写个方案。”\n\n问题：\n目标不清楚\n对象不清楚\n格式不清楚\n资料不完整", { left: 126, top: 256, width: 420, height: 180 }, { fontSize: 22, color: C.slate });
  addRect(slide, { left: 684, top: 165, width: 500, height: 332 }, "#ECFDF5", "#BBF7D0", "rounded-lg");
  addText(slide, "更好的问法", { left: 714, top: 196, width: 300, height: 32 }, { fontSize: 26, bold: true, color: C.green });
  addText(slide, "“请根据下面客户需求，整理一页实施方案。\n对象：老板和业务负责人。\n格式：背景、目标、范围、风险、下一步。”", { left: 714, top: 256, width: 420, height: 168 }, { fontSize: 21, color: C.slate });
  addFooter(slide, 15);
}

// 16
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "Cursor、Codex、Copilot：面向项目协作", "工具使用");
  card(slide, "Cursor", "像带 AI 的代码编辑器。\n适合边看代码边改、边运行边问。", 88, 178, 330, 180, C.purple);
  card(slide, "Codex", "像项目里的 AI 工程同事。\n适合读项目、改文件、跑测试、生成交付物。", 474, 178, 330, 180, C.blue);
  card(slide, "Copilot", "像写代码时的自动补全和问答。\n适合日常开发提效。", 860, 178, 330, 180, C.green);
  addText(slide, "非技术同事也可以理解：这类工具不是只会聊天，它们能读取项目文件，并把结果写回到项目里。", { left: 138, top: 468, width: 1000, height: 58 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 16);
}

// 17
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "通用提问模板：角色 + 背景 + 目标 + 输出", "工具使用");
  const parts = [
    ["角色", "你是有经验的产品经理"],
    ["背景", "下面是客户会议记录"],
    ["目标", "整理出需求、风险和待确认问题"],
    ["输出", "用表格列出：模块、需求、优先级、备注"],
    ["约束", "不要编造，没有依据就写“待确认”"],
  ];
  parts.forEach(([t, b], i) => {
    const y = 152 + i * 80;
    addText(slide, t, { left: 120, top: y + 11, width: 100, height: 32 }, { fontSize: 24, bold: true, color: C.blue, alignment: "center" });
    addRect(slide, { left: 250, top: y, width: 850, height: 56 }, i % 2 === 0 ? "#F8FAFC" : C.white, "#E2E8F0", "rounded-lg");
    addText(slide, b, { left: 284, top: y + 14, width: 780, height: 28 }, { fontSize: 21, color: C.slate });
  });
  addFooter(slide, 17);
}

sectionSlide(p, "PART 04", "现场带做项目", "这一部分按培训现场选择真实场景，先留出操作空间。", C.amber);

// 19
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "现场项目候选：选一个大家都能看懂的", "现场实操");
  card(slide, "A. 会议纪要", "输入会议记录。\n输出：纪要、待办、风险、负责人。", 84, 180, 348, 170, C.blue);
  card(slide, "B. 客户需求", "输入客户描述。\n输出：需求清单、优先级、待确认问题。", 466, 180, 348, 170, C.green);
  card(slide, "C. 小工具原型", "输入一个工作痛点。\n输出：简单网页或脚本原型。", 848, 180, 348, 170, C.purple);
  addText(slide, "建议现场选择 B：最贴近业务，也最容易体现“AI 帮你把模糊想法变成结构化交付物”。", { left: 138, top: 470, width: 1000, height: 58 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 19);
}

// 20
{
  const slide = p.slides.add();
  slide.background.fill = "#F8FAFC";
  addSlideTitle(slide, "现场项目占位：待补充实际材料", "现场实操");
  const steps = [
    ["1", "输入材料", "客户需求、会议记录、Excel、项目文件"],
    ["2", "让 AI 结构化", "先整理目标、范围、字段、流程、风险"],
    ["3", "人工校对", "补充业务口径，删除 AI 编造内容"],
    ["4", "生成交付物", "PPT、PRD、表格、页面原型或代码"],
  ];
  steps.forEach(([n, t, b], i) => {
    const x = 100 + i * 280;
    addRect(slide, { left: x, top: 220, width: 210, height: 160 }, C.white, "#DEE6F1", "rounded-lg");
    addText(slide, n, { left: x + 20, top: 238, width: 44, height: 38 }, { fontSize: 30, bold: true, color: C.amber });
    addText(slide, t, { left: x + 72, top: 246, width: 120, height: 30 }, { fontSize: 22, bold: true, color: C.ink });
    addText(slide, b, { left: x + 24, top: 308, width: 160, height: 62 }, { fontSize: 16, color: C.muted, alignment: "center" });
    if (i < 3) addArrow(slide, x + 218, 300, x + 270, 300, "#AAB7C8");
  });
  addText(slide, "现场填入：项目主题、输入资料、希望产出的文件。", { left: 186, top: 500, width: 900, height: 44 }, {
    fontSize: 25,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  addFooter(slide, 20);
}

// 21
{
  const slide = p.slides.add();
  slide.background.fill = C.white;
  addSlideTitle(slide, "风险边界：能用，但不能盲信", "补充");
  const risks = [
    ["保密", "客户资料、合同、账号密码不要随意上传到公网工具。"],
    ["幻觉", "AI 会编造细节，关键结论要查来源、算数据。"],
    ["版权", "图片、文字、代码要注意授权和公司规范。"],
    ["责任", "AI 产出是草稿，最终责任仍在人。"],
  ];
  risks.forEach(([t, b], i) => {
    const x = 112 + (i % 2) * 540;
    const y = i < 2 ? 176 : 384;
    card(slide, t, b, x, y, 450, 132, [C.red, C.amber, C.purple, C.blue][i]);
  });
  addFooter(slide, 21);
}

// 22
{
  const slide = p.slides.add();
  slide.background.fill = "#F6F8FB";
  addSlideTitle(slide, "带走这 5 句话", "收尾");
  bulletList(slide, [
    "AI 不是搜索框，而是工作协作助手。",
    "给 AI 资料、目标和格式，结果会稳定很多。",
    "让 AI 先出草稿，人来判断和定稿。",
    "内部资料和关键结论必须注意安全与验证。",
    "最好的开始方式：从一个真实小任务试一次。",
  ], 150, 174, 940, 60, C.blue, 25);
  addText(slide, "谢谢", { left: 520, top: 594, width: 240, height: 52 }, {
    fontSize: 44,
    bold: true,
    color: C.ink,
    alignment: "center",
  });
  addFooter(slide, 22);
}

for (let i = 0; i < p.slides.items.length; i += 1) {
  const slide = p.slides.items[i];
  if (![0, 3, 8, 12, 17].includes(i)) addFooter(slide, i + 1);
}

await fs.mkdir(PREVIEW_DIR, { recursive: true });
await fs.mkdir(LAYOUT_DIR, { recursive: true });
await fs.mkdir(QA_DIR, { recursive: true });

for (const [index, slide] of p.slides.items.entries()) {
  const stem = `slide-${String(index + 1).padStart(2, "0")}`;
  await writeBlob(`${PREVIEW_DIR}/${stem}.png`, await p.export({ slide, format: "png", scale: 1 }));
  await fs.writeFile(`${LAYOUT_DIR}/${stem}.layout.json`, await (await slide.export({ format: "layout" })).text(), "utf8");
}

await writeBlob(`${QA_DIR}/deck-montage.webp`, await p.export({ format: "webp", montage: true, scale: 1 }));
const pptx = await PresentationFile.exportPptx(p);
await pptx.save(OUT);

const inspect = await p.inspect({ kind: "slide,textbox,shape,chart,table,layout", maxChars: 16000 });
await fs.writeFile(`${QA_DIR}/inspect.ndjson`, inspect.ndjson, "utf8");
await fs.writeFile(`${QA_DIR}/source-notes.txt`, [
  "Built from user-provided outline and general AI tooling knowledge.",
  "No external web research or third-party media assets were used.",
  "Default template-following was skipped because the local environment lacks unzip required by the template inspection script.",
].join("\n"), "utf8");

console.log(`slides=${p.slides.items.length}`);
console.log(OUT);
