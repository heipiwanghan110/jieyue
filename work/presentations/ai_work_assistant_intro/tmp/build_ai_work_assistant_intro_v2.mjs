import fs from "node:fs/promises";
import { Presentation, PresentationFile } from "@oai/artifact-tool";

const OUT = "D:/WorkGZJA/outputs/AI工作协助科普培训.pptx";
const PREVIEW_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/preview_v2";
const LAYOUT_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/layout_v2";
const QA_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/qa_v2";
const ASSET_DIR = "D:/WorkGZJA/work/presentations/ai_work_assistant_intro/tmp/assets_v4";

const SLIDE = { width: 1280, height: 720 };
const C = {
  ink: "#111827",
  slate: "#334155",
  muted: "#667085",
  line: "#D8DEE8",
  faint: "#F6F8FB",
  white: "#FFFFFF",
  blue: "#2563EB",
  cyan: "#06B6D4",
  green: "#16A34A",
  amber: "#F59E0B",
  purple: "#7C3AED",
  red: "#DC2626",
};

async function writeBlob(path, blob) {
  await fs.writeFile(path, new Uint8Array(await blob.arrayBuffer()));
}

async function readImageBlob(imagePath) {
  const bytes = await fs.readFile(imagePath);
  return bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength);
}

const panelImages = await Promise.all(
  Array.from({ length: 28 }, (_, i) => readImageBlob(`${ASSET_DIR}/panel_${String(i + 1).padStart(2, "0")}.png`)),
);
let visualIndex = 0;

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

function rect(slide, position, fill = C.white, line = C.line, radius = "rounded-lg") {
  return slide.shapes.add({
    geometry: "roundRect",
    position,
    fill,
    line: { style: "solid", fill: line, width: 1 },
    borderRadius: radius,
  });
}

function title(slide, text, kicker = "") {
  if (kicker) {
    addText(slide, kicker, { left: 72, top: 40, width: 520, height: 28 }, {
      fontSize: 15,
      bold: true,
      color: C.blue,
    });
  }
  addText(slide, text, { left: 72, top: 76, width: 940, height: 58 }, {
    fontSize: 38,
    bold: true,
    color: C.ink,
  });
}

function footer(slide, n) {
  addText(slide, "人工智能与工作协作科普", { left: 72, top: 674, width: 320, height: 24 }, {
    fontSize: 13,
    color: "#98A2B3",
  });
  addText(slide, String(n).padStart(2, "0"), { left: 1160, top: 674, width: 48, height: 24 }, {
    fontSize: 13,
    color: "#98A2B3",
    alignment: "right",
  });
}

function visualPosition(slideNo) {
  const sectionSlides = new Set([4, 11, 17, 25]);
  const wideBottomSlides = new Set([2, 3, 9, 13, 16, 19, 23, 24, 26, 27]);
  const rightMiddleSlides = new Set([5, 6, 7, 8, 10, 12, 14, 15, 18, 20, 21, 22]);
  if (sectionSlides.has(slideNo)) return { left: 748, top: 214, width: 410, height: 231 };
  if (wideBottomSlides.has(slideNo)) return { left: 432, top: 496, width: 420, height: 142 };
  if (rightMiddleSlides.has(slideNo)) return { left: 826, top: 402, width: 352, height: 198 };
  if (slideNo === 28) return { left: 772, top: 460, width: 380, height: 214 };
  return { left: 826, top: 420, width: 352, height: 198 };
}

function visual(slide, text) {
  const slideNo = visualIndex + 1;
  const pos = visualPosition(slideNo);
  rect(slide, { left: pos.left - 10, top: pos.top - 10, width: pos.width + 20, height: pos.height + 20 }, "#F8FAFC", "#E3E8F0", "rounded-lg");
  slide.images.add({
    blob: panelImages[visualIndex % panelImages.length],
    contentType: "image/png",
    alt: text,
    fit: "cover",
    position: pos,
    geometry: "roundRect",
    borderRadius: "rounded-md",
  });
  visualIndex += 1;
}

function card(slide, heading, body, x, y, w, h, color = C.blue) {
  rect(slide, { left: x, top: y, width: w, height: h }, C.white, "#E0E7F0", "rounded-lg");
  slide.shapes.add({
    geometry: "rect",
    position: { left: x, top: y, width: 6, height: h },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
  addText(slide, heading, { left: x + 22, top: y + 17, width: w - 38, height: 32 }, {
    fontSize: 23,
    bold: true,
    color: C.ink,
  });
  addText(slide, body, { left: x + 22, top: y + 58, width: w - 38, height: h - 68 }, {
    fontSize: 17,
    color: C.muted,
  });
}

function bullets(slide, items, x, y, w, gap = 36, size = 20, color = C.blue) {
  items.forEach((item, i) => {
    const top = y + i * gap;
    slide.shapes.add({
      geometry: "ellipse",
      position: { left: x, top: top + 9, width: 8, height: 8 },
      fill: color,
      line: { style: "solid", fill: color, width: 0 },
    });
    addText(slide, item, { left: x + 22, top, width: w - 22, height: gap }, {
      fontSize: size,
      color: C.slate,
    });
  });
}

function section(p, num, heading, sub, color) {
  const slide = p.slides.add();
  slide.background.fill = C.faint;
  slide.shapes.add({
    geometry: "rect",
    position: { left: 0, top: 0, width: 20, height: 720 },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
  addText(slide, num, { left: 90, top: 132, width: 280, height: 30 }, {
    fontSize: 22,
    bold: true,
    color,
  });
  addText(slide, heading, { left: 90, top: 190, width: 900, height: 72 }, {
    fontSize: 54,
    bold: true,
    color: C.ink,
  });
  addText(slide, sub, { left: 94, top: 300, width: 780, height: 80 }, {
    fontSize: 24,
    color: C.muted,
  });
  visual(slide, "抽象科技插画：信息节点、文档、对话气泡与工作流连接。");
  return slide;
}

function arrow(slide, x, y, w, color = "#AAB7C8") {
  slide.shapes.add({
    geometry: "rightArrow",
    position: { left: x, top: y, width: w, height: 16 },
    fill: color,
    line: { style: "solid", fill: color, width: 0 },
  });
}

const p = Presentation.create({ slideSize: SLIDE });

// 1
{
  const s = p.slides.add();
  s.background.fill = {
    type: "gradient",
    stops: [
      { color: "#EEF6FF", offset: 0 },
      { color: "#FFFFFF", offset: 62000 },
      { color: "#ECFEFF", offset: 100000 },
    ],
  };
  addText(s, "人工智能与工作协作科普", { left: 88, top: 150, width: 820, height: 76 }, {
    fontSize: 56,
    bold: true,
    color: C.ink,
  });
  addText(s, "从基础概念、常见名词、主流工具，到如何把 AI 用进日常工作。", { left: 92, top: 260, width: 780, height: 68 }, {
    fontSize: 26,
    color: C.slate,
  });
  rect(s, { left: 872, top: 118, width: 300, height: 430 }, C.white, "#D8E4F2", "rounded-2xl");
  s.images.add({
    blob: panelImages[0],
    contentType: "image/png",
    alt: "人与 AI 助手共同处理文档、表格、流程图的明亮办公场景。",
    fit: "cover",
    position: { left: 896, top: 144, width: 252, height: 142 },
    geometry: "roundRect",
    borderRadius: "rounded-lg",
  });
  ["理解 AI", "读写资料", "整理数据", "协作开发", "规避风险"].forEach((t, i) => {
    const y = 318 + i * 40;
    s.shapes.add({ geometry: "ellipse", position: { left: 914, top: y + 6, width: 24, height: 24 }, fill: [C.blue, C.green, C.amber, C.purple, C.cyan][i], line: { style: "solid", fill: "none", width: 0 } });
    addText(s, t, { left: 956, top: y, width: 150, height: 34 }, { fontSize: 23, bold: true, color: C.ink });
  });
  visualIndex = 1;
}

// 2
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "为什么现在需要理解 AI？", "导入");
  card(s, "工具变化", "AI 从“问答机器人”变成能读资料、写草稿、生成代码和调用工具的协作系统。", 86, 174, 330, 172, C.blue);
  card(s, "工作变化", "大量工作不再从空白页开始，而是从 AI 生成的初稿、清单和方案开始。", 474, 174, 330, 172, C.green);
  card(s, "能力变化", "会用 AI 的关键不在于记住理论，而在于会描述任务、提供资料、验证结果。", 862, 174, 330, 172, C.purple);
  addText(s, "本 PPT 的目标：建立基础认知，让 AI 变成可控、可验证、可复用的工作助手。", { left: 118, top: 444, width: 1000, height: 54 }, {
    fontSize: 25,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "一张时间轴：从传统软件工具逐步过渡到 AI 协作助手。");
}

// 3
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "学习地图：四个主题", "目录");
  const rows = [
    ["01", "AI 基础", "什么是大模型、语言模型、多模态，以及常见产品分类。"],
    ["02", "AI 名词", "Prompt、RAG、Agent、MCP、Skill 等术语的直观理解。"],
    ["03", "工具使用", "常见 AI 工具的适用场景、提问方法和工作流。"],
    ["04", "现场项目", "保留实操区：用一个真实小任务演示 AI 如何协作。"],
  ];
  rows.forEach(([n, h, b], i) => {
    const y = 160 + i * 92;
    rect(s, { left: 116, top: y, width: 1000, height: 66 }, C.white, "#E2E8F0", "rounded-lg");
    addText(s, n, { left: 142, top: y + 16, width: 66, height: 34 }, { fontSize: 24, bold: true, color: C.blue, alignment: "center" });
    addText(s, h, { left: 238, top: y + 16, width: 180, height: 34 }, { fontSize: 24, bold: true, color: C.ink });
    addText(s, b, { left: 438, top: y + 17, width: 610, height: 32 }, { fontSize: 19, color: C.muted });
  });
  visual(s, "四象限路线图：基础、术语、工具、实操，每个象限配一个简洁图标。");
}

section(p, "PART 01", "AI 基础认知", "先建立共同语言：AI、大模型、语言模型、产品和工作流分别是什么。", C.blue);

// 5
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "AI、大模型、产品：不是同一件事", "AI 基础");
  card(s, "AI", "更大的概念：让机器完成理解、判断、生成、决策等智能任务。", 78, 174, 330, 170, C.blue);
  card(s, "大模型", "一种能力底座：通过海量数据训练，具备通用理解和生成能力。", 474, 174, 330, 170, C.green);
  card(s, "AI 产品", "把模型包装成可用软件：聊天助手、办公助手、编程助手等。", 870, 174, 330, 170, C.purple);
  arrow(s, 414, 252, 48); arrow(s, 810, 252, 48);
  bullets(s, [
    "模型负责“能力”，产品负责“交互”，工作流负责“落地”。",
    "同一个大模型可以被包装成多个不同产品。",
    "普通用户主要接触的是产品，但理解模型能力边界很重要。",
  ], 132, 426, 840, 42, 21, C.blue);
  visual(s, "三层结构图：底层是模型，中间是产品，上层是办公、客服、研发等场景。");
}

// 6
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "什么是大模型？", "AI 基础");
  addText(s, "可以把大模型理解为一种“通用知识与语言能力底座”。它不是简单记答案，而是根据上下文生成最可能、最合理的输出。", { left: 98, top: 160, width: 980, height: 70 }, {
    fontSize: 24,
    color: C.slate,
  });
  card(s, "输入", "问题、文档、表格、图片、代码、业务背景。", 108, 285, 270, 136, C.blue);
  card(s, "理解", "识别意图、提取信息、推断关系、补全结构。", 506, 285, 270, 136, C.green);
  card(s, "输出", "回答、摘要、方案、表格、代码、图片提示词。", 904, 285, 270, 136, C.purple);
  arrow(s, 392, 342, 92); arrow(s, 790, 342, 92);
  addText(s, "关键点：大模型擅长生成“草稿”和“结构”，但不自动保证事实完全正确。", { left: 118, top: 486, width: 900, height: 42 }, {
    fontSize: 23,
    bold: true,
    color: C.red,
  });
  visual(s, "流程示意：用户把资料投入模型，模型输出摘要、表格、代码等多种结果。");
}

// 7
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "语言模型：主要处理文字与符号", "AI 基础");
  const items = [
    ["读懂", "理解自然语言、需求、会议记录、合同条款。"],
    ["生成", "写邮件、写方案、写纪要、写脚本。"],
    ["转换", "把长文变短文，把口语变正式，把文本变表格。"],
    ["推理", "对比方案、找风险、拆步骤、列待办。"],
  ];
  items.forEach(([h, b], i) => {
    const x = 94 + (i % 2) * 536;
    const y = i < 2 ? 170 : 376;
    card(s, h, b, x, y, 452, 142, [C.blue, C.green, C.amber, C.purple][i]);
  });
  visual(s, "一张文档被 AI 读入后，生成摘要、待办清单和表格的画面。");
}

// 8
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "多模态：不只处理文字", "AI 基础");
  card(s, "文字", "对话、文档、邮件、代码。", 100, 178, 238, 146, C.blue);
  card(s, "图片", "识别截图、生成插画、理解图表。", 378, 178, 238, 146, C.green);
  card(s, "语音", "会议转写、语音问答、音频总结。", 656, 178, 238, 146, C.amber);
  card(s, "视频", "视频理解、片段摘要、分镜生成。", 934, 178, 238, 146, C.purple);
  addText(s, "工作中的典型例子：上传一张系统截图，让 AI 帮你写操作说明；上传会议录音，让 AI 生成纪要。", { left: 120, top: 444, width: 920, height: 58 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "四种输入围绕 AI 中心节点：文字、图片、语音、视频。");
}

// 9
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "AI 发展简史：能力越来越通用", "AI 基础");
  const nodes = [
    ["规则系统", "人写规则\n固定流程"],
    ["机器学习", "从数据学习\n分类预测"],
    ["深度学习", "图像语音\n识别增强"],
    ["大模型", "通用生成\n多任务"],
    ["智能体", "调用工具\n连续执行"],
  ];
  nodes.forEach(([h, b], i) => {
    const x = 94 + i * 226;
    rect(s, { left: x, top: 245, width: 172, height: 120 }, C.white, "#DDE6F0", "rounded-lg");
    addText(s, h, { left: x + 12, top: 265, width: 148, height: 30 }, { fontSize: 21, bold: true, color: C.ink, alignment: "center" });
    addText(s, b, { left: x + 14, top: 310, width: 144, height: 48 }, { fontSize: 16, color: C.muted, alignment: "center" });
    if (i < 4) arrow(s, x + 180, 298, 38);
  });
  addText(s, "变化趋势：从“完成一个固定功能”走向“参与一段完整工作流程”。", { left: 166, top: 480, width: 900, height: 44 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "横向时间轴：规则、学习、深度学习、大模型、智能体逐步演进。");
}

// 10
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "常见 AI 产品分类", "AI 基础");
  const rows = [
    ["通用聊天助手", "豆包、DeepSeek、ChatGPT、通义、Kimi", "问答、总结、写作、翻译"],
    ["办公与会议", "WPS AI、飞书妙记、钉钉 AI", "文档、表格、会议纪要"],
    ["编程与项目", "Cursor、Codex、Copilot", "读代码、改代码、做原型"],
    ["图像与视频", "即梦、可灵、Midjourney、Runway", "配图、海报、视频创意"],
    ["企业知识库", "RAG 问答、智能客服、内部助手", "基于内部资料回答"],
  ];
  rows.forEach(([a, b, c], i) => {
    const y = 146 + i * 74;
    rect(s, { left: 84, top: y, width: 1090, height: 54 }, C.white, "#E4EAF2", "rounded-lg");
    addText(s, a, { left: 112, top: y + 12, width: 180, height: 28 }, { fontSize: 20, bold: true, color: C.ink });
    addText(s, b, { left: 330, top: y + 13, width: 430, height: 28 }, { fontSize: 17, color: C.blue });
    addText(s, c, { left: 802, top: y + 13, width: 310, height: 28 }, { fontSize: 17, color: C.muted });
  });
  visual(s, "产品矩阵：不同工具以图标形式分布在聊天、办公、研发、内容生成、知识库五类中。");
}

section(p, "PART 02", "常见 AI 名词", "不需要背技术定义，只要知道它在工作里解决什么问题。", C.green);

// 12
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "Prompt、Context、Token：最基础的三个词", "AI 名词");
  card(s, "Prompt", "你给 AI 的任务说明。\n例：请把会议记录整理成纪要。", 92, 176, 326, 162, C.blue);
  card(s, "Context", "AI 当前能看到的资料。\n例：客户需求、表格、项目代码。", 476, 176, 326, 162, C.green);
  card(s, "Token", "AI 处理文字的基本预算。\n资料太长时，需要分段、摘要或筛选重点。", 860, 176, 326, 162, C.amber);
  addText(s, "好结果通常来自：清楚的 Prompt + 足够的 Context + 合理的长度控制。", { left: 146, top: 460, width: 900, height: 48 }, {
    fontSize: 25,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "三块积木拼在一起：任务说明、上下文资料、长度预算共同组成一次 AI 请求。");
}

// 13
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "RAG：让 AI 先查资料，再回答", "AI 名词");
  const xs = [100, 380, 660, 940];
  const steps = [
    ["资料库", "制度、手册、项目文档"],
    ["检索", "找到相关片段"],
    ["模型生成", "组织成自然语言答案"],
    ["带来源回答", "答案可回看依据"],
  ];
  steps.forEach(([h, b], i) => {
    rect(s, { left: xs[i], top: 230, width: 194, height: 132 }, C.white, "#DDE6F0", "rounded-lg");
    addText(s, h, { left: xs[i] + 14, top: 252, width: 166, height: 30 }, { fontSize: 22, bold: true, color: C.ink, alignment: "center" });
    addText(s, b, { left: xs[i] + 16, top: 302, width: 160, height: 40 }, { fontSize: 16, color: C.muted, alignment: "center" });
    if (i < 3) arrow(s, xs[i] + 205, 293, 54);
  });
  addText(s, "直观例子：员工问“报销流程是什么”，AI 先查公司制度，再生成回答。", { left: 150, top: 460, width: 880, height: 42 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "知识库流程图：文档库被检索后，把片段交给 AI 生成答案，并显示引用来源。");
}

// 14
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "Agent、Skill、MCP：让 AI 从聊天走向做事", "AI 名词");
  card(s, "Agent 智能体", "能拆解任务、连续执行、调用工具。\n例：读文档、列计划、生成 PPT。", 92, 174, 330, 172, C.purple);
  card(s, "Skill 技能", "给 AI 一套固定做法。\n例：会议纪要技能、合同审查技能。", 476, 174, 330, 172, C.green);
  card(s, "MCP 工具连接", "让 AI 连接外部系统。\n例：文件、浏览器、数据库、GitHub。", 860, 174, 330, 172, C.blue);
  addText(s, "简化理解：Agent 是“会推进任务的人”，Skill 是“做事方法”，MCP 是“接工具的插座”。", { left: 122, top: 456, width: 1000, height: 52 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "一个 AI 助手站在中间，左边是技能手册，右边连接文件、浏览器和数据库。");
}

// 15
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "Fine-tuning、API、Workflow：企业落地常见词", "AI 名词");
  card(s, "Fine-tuning 微调", "用特定数据继续训练模型，让它更适合某类任务。\n适合固定风格或专业场景。", 84, 170, 344, 174, C.green);
  card(s, "API 接口", "让系统通过程序调用模型能力。\n适合把 AI 接入业务系统。", 468, 170, 344, 174, C.blue);
  card(s, "Workflow 工作流", "把多个步骤串起来。\n例：读取邮件 → 分类 → 生成回复 → 人工确认。", 852, 170, 344, 174, C.purple);
  bullets(s, [
    "不是所有场景都需要微调，很多问题用 RAG 和好 Prompt 就能解决。",
    "企业落地的重点通常是流程、数据权限、结果校验，而不只是模型本身。",
  ], 132, 434, 820, 48, 21, C.blue);
  visual(s, "企业 AI 架构图：业务系统通过 API 调用模型，旁边连接知识库和流程引擎。");
}

// 16
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "幻觉、上下文丢失、权限：三个常见坑", "AI 名词");
  card(s, "幻觉", "AI 会编造看似合理的内容。\n应对：要求引用来源，关键结论人工验证。", 92, 176, 330, 170, C.red);
  card(s, "上下文丢失", "资料太多或对话太长时，AI 可能忽略细节。\n应对：分段、摘要、明确重点。", 476, 176, 330, 170, C.amber);
  card(s, "权限与保密", "外部工具未必适合处理敏感资料。\n应对：遵守公司数据安全规则。", 860, 176, 330, 170, C.purple);
  addText(s, "一句话：AI 可以帮你更快，但不能替你承担判断责任。", { left: 210, top: 470, width: 820, height: 42 }, {
    fontSize: 26,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "警示风格插画：AI 输出旁边有检查清单、放大镜和权限锁。");
}

section(p, "PART 03", "主流 AI 工具与工作场景", "工具不需要全都会，先按任务选择合适的一类。", C.purple);

// 18
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "AI 在工作协助中的主力价值", "工具与场景");
  const values = [
    ["写", "邮件、纪要、方案、周报、PPT 大纲"],
    ["读", "长文总结、合同提炼、需求拆解"],
    ["改", "润色、缩短、换语气、改格式"],
    ["查", "基于资料问答、找依据、找差异"],
    ["想", "头脑风暴、风险清单、方案对比"],
    ["做", "表格、脚本、代码、页面原型"],
  ];
  values.forEach(([h, b], i) => {
    const x = 92 + (i % 3) * 374;
    const y = i < 3 ? 158 : 364;
    card(s, h, b, x, y, 314, 130, [C.blue, C.green, C.amber, C.purple, C.cyan, C.red][i]);
  });
  visual(s, "六宫格图标：写、读、改、查、想、做，对应办公和项目协作任务。");
}

// 19
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "通用聊天助手：适合从 0 到 1 的草稿", "工具与场景");
  card(s, "适合", "写邮件、总结文档、生成方案框架、解释概念、翻译润色。", 100, 174, 470, 172, C.green);
  card(s, "不适合", "直接决定财务口径、法律结论、关键数据、保密内容。", 706, 174, 470, 172, C.red);
  bullets(s, [
    "用法要点：给目标、给背景、给格式、给限制。",
    "不要只问“帮我写”，要说明“写给谁、用来做什么、输出什么结构”。",
  ], 128, 438, 850, 48, 21, C.blue);
  visual(s, "聊天界面示意：左侧是资料输入，右侧输出邮件、摘要和表格。");
}

// 20
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "文档与知识库工具：适合读资料、找依据", "工具与场景");
  card(s, "长文档阅读", "上传需求、合同、制度、会议记录，让 AI 先提纲挈领。", 92, 172, 330, 162, C.blue);
  card(s, "知识库问答", "把内部资料接入 RAG，让回答尽量基于已有文件。", 476, 172, 330, 162, C.green);
  card(s, "会议助手", "录音转写、自动纪要、待办提取、会后追踪。", 860, 172, 330, 162, C.purple);
  addText(s, "判断标准：如果问题需要“基于某份资料回答”，就不要只让 AI 凭空回答。", { left: 150, top: 446, width: 900, height: 44 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "一摞文档进入知识库，AI 旁边显示引用片段和答案。");
}

// 21
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "Cursor、Codex、Copilot：面向项目与代码", "工具与场景");
  card(s, "Cursor", "带 AI 的代码编辑器。\n适合边看代码边修改、边运行边解释。", 92, 176, 330, 170, C.purple);
  card(s, "Codex", "项目级 AI 协作工具。\n适合读项目、改文件、跑测试、生成交付物。", 476, 176, 330, 170, C.blue);
  card(s, "Copilot", "开发时的代码补全和问答。\n适合日常编码效率提升。", 860, 176, 330, 170, C.green);
  addText(s, "这类工具的核心差异：它们能读项目上下文，不只是回答单个问题。", { left: 180, top: 468, width: 860, height: 42 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "代码编辑器界面：左边文件树，中间代码，右侧 AI 给出修改建议。");
}

// 22
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "工具怎么选：看任务，不看热度", "工具与场景");
  const rows = [
    ["写一页方案", "豆包 / DeepSeek / ChatGPT", "给背景、目标、受众、格式"],
    ["读长文档", "Kimi / 通义 / ChatGPT", "上传材料，要求引用原文依据"],
    ["整理会议", "飞书妙记 / WPS AI / 通用助手", "先转写，再提待办和风险"],
    ["改项目文件", "Cursor / Codex", "让 AI 先读项目，再小步修改"],
    ["查公司制度", "企业知识库 / RAG", "优先基于内部资料回答"],
  ];
  rows.forEach(([task, tool, tip], i) => {
    const y = 150 + i * 74;
    rect(s, { left: 86, top: y, width: 1088, height: 54 }, i % 2 === 0 ? "#F8FAFC" : C.white, "#E2E8F0", "rounded-lg");
    addText(s, task, { left: 114, top: y + 13, width: 190, height: 28 }, { fontSize: 19, bold: true, color: C.ink });
    addText(s, tool, { left: 340, top: y + 13, width: 330, height: 28 }, { fontSize: 17, color: C.blue });
    addText(s, tip, { left: 710, top: y + 13, width: 360, height: 28 }, { fontSize: 17, color: C.muted });
  });
  visual(s, "决策树：从任务类型出发，分流到写作、阅读、会议、代码、知识库工具。");
}

// 23
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "一个好 Prompt 的 5 个要素", "工具与场景");
  const parts = [
    ["角色", "你是一名有经验的产品经理"],
    ["背景", "下面是客户会议记录"],
    ["目标", "整理出需求、风险和待确认问题"],
    ["输出", "用表格列出：模块、需求、优先级、备注"],
    ["约束", "没有依据就写“待确认”，不要编造"],
  ];
  parts.forEach(([h, b], i) => {
    const y = 152 + i * 74;
    addText(s, h, { left: 116, top: y + 11, width: 92, height: 30 }, { fontSize: 23, bold: true, color: C.blue, alignment: "center" });
    rect(s, { left: 248, top: y, width: 820, height: 54 }, C.white, "#E1E8F0", "rounded-lg");
    addText(s, b, { left: 280, top: y + 13, width: 750, height: 28 }, { fontSize: 20, color: C.slate });
  });
  visual(s, "一张提示词配方卡：角色、背景、目标、输出、约束五个模块拼成完整提示。");
}

// 24
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "风险边界：能用，但不能盲信", "工具与场景");
  card(s, "保密", "敏感客户资料、合同、账号、个人信息不要随意上传公网工具。", 92, 176, 460, 132, C.red);
  card(s, "事实", "AI 可能编造数字、出处和细节，重要结论必须验证。", 728, 176, 460, 132, C.amber);
  card(s, "版权", "图片、文字、代码要注意授权、来源和公司规范。", 92, 380, 460, 132, C.purple);
  card(s, "责任", "AI 产出是草稿，业务判断和最终结果仍由人负责。", 728, 380, 460, 132, C.blue);
  visual(s, "风险仪表盘：保密锁、放大镜、版权标识和人工确认勾选。");
}

section(p, "PART 04", "现场项目实操", "这一部分预留现场材料，可以根据实际工作任务替换。", C.amber);

// 26
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "现场项目候选：选一个低门槛任务", "现场实操");
  card(s, "会议纪要", "输入会议记录。\n输出：纪要、待办、风险、负责人。", 82, 180, 348, 172, C.blue);
  card(s, "客户需求", "输入客户描述。\n输出：需求清单、优先级、待确认问题。", 466, 180, 348, 172, C.green);
  card(s, "小工具原型", "输入一个工作痛点。\n输出：简单网页、脚本或表格模板。", 850, 180, 348, 172, C.purple);
  addText(s, "推荐：先选“客户需求整理”或“会议纪要”，更容易体现 AI 的结构化能力。", { left: 148, top: 462, width: 920, height: 44 }, {
    fontSize: 24,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "三张任务卡片：会议、需求、小工具，现场投票选择一个。");
}

// 27
{
  const s = p.slides.add();
  s.background.fill = C.faint;
  title(s, "现场实操流程：从材料到交付物", "现场实操");
  const steps = [
    ["1", "输入材料", "会议记录、客户需求、Excel、项目文件"],
    ["2", "结构化", "目标、范围、字段、流程、风险"],
    ["3", "人工校对", "补业务口径，删编造内容"],
    ["4", "生成交付", "PPT、PRD、表格、原型或代码"],
  ];
  steps.forEach(([n, h, b], i) => {
    const x = 102 + i * 278;
    rect(s, { left: x, top: 220, width: 208, height: 158 }, C.white, "#DDE6F0", "rounded-lg");
    addText(s, n, { left: x + 20, top: 240, width: 38, height: 34 }, { fontSize: 30, bold: true, color: C.amber });
    addText(s, h, { left: x + 70, top: 246, width: 118, height: 30 }, { fontSize: 22, bold: true, color: C.ink });
    addText(s, b, { left: x + 22, top: 304, width: 164, height: 58 }, { fontSize: 16, color: C.muted, alignment: "center" });
    if (i < 3) arrow(s, x + 218, 294, 42);
  });
  addText(s, "现场填入：项目主题、输入资料、希望产出的文件。", { left: 218, top: 492, width: 820, height: 42 }, {
    fontSize: 25,
    bold: true,
    color: C.slate,
    alignment: "center",
  });
  visual(s, "四步流程图：输入材料、AI 结构化、人工校对、生成交付物。");
}

// 28
{
  const s = p.slides.add();
  s.background.fill = C.white;
  title(s, "总结：AI 工作协作的 5 个原则", "收尾");
  bullets(s, [
    "把 AI 当作“协作助手”，不是万能答案机。",
    "先给资料和目标，再要求输出格式。",
    "用 AI 生成草稿，用人来判断和定稿。",
    "重要内容要查来源、算数据、做验证。",
    "从一个真实小任务开始，逐步形成自己的工作流。",
  ], 150, 170, 920, 58, 24, C.blue);
  addText(s, "谢谢", { left: 520, top: 586, width: 240, height: 52 }, {
    fontSize: 44,
    bold: true,
    color: C.ink,
    alignment: "center",
  });
  visual(s, "收尾图片：人在工作台前，AI 将散乱信息整理成清晰图表和文档。");
}

for (const [i, s] of p.slides.items.entries()) footer(s, i + 1);

await fs.mkdir(PREVIEW_DIR, { recursive: true });
await fs.mkdir(LAYOUT_DIR, { recursive: true });
await fs.mkdir(QA_DIR, { recursive: true });

for (const [index, slide] of p.slides.items.entries()) {
  const stem = `slide-${String(index + 1).padStart(2, "0")}`;
  await writeBlob(`${PREVIEW_DIR}/${stem}.png`, await p.export({ slide, format: "png", scale: 1 }));
  await fs.writeFile(`${LAYOUT_DIR}/${stem}.layout.json`, await (await slide.export({ format: "layout" })).text(), "utf8");
}

const pptx = await PresentationFile.exportPptx(p);
await pptx.save(OUT);
const inspect = await p.inspect({ kind: "slide,textbox,shape,layout", maxChars: 22000 });
await fs.writeFile(`${QA_DIR}/inspect.ndjson`, inspect.ndjson, "utf8");
await fs.writeFile(`${QA_DIR}/source-notes.txt`, "Built from user-provided outline and general AI tooling knowledge. No external media assets used; every slide includes a visual/image description box.\n", "utf8");

console.log(`slides=${p.slides.items.length}`);
console.log(OUT);
