const INVOICE_LABELS = [
  { key: "invoiceTitle", patterns: [/^抬头[：:]\s*(.*)$/, /^名称[：:]\s*(.*)$/, /^公司名称[：:]\s*(.*)$/] },
  { key: "invoiceTaxNo", patterns: [/^税号[：:]\s*(.*)$/, /^纳税人识别号[：:]\s*(.*)$/] },
  {
    key: "invoiceAddress",
    patterns: [/^单位地址[：:]\s*(.*)$/, /^地址[：:]\s*(.*)$/, /^开票地址[：:]\s*(.*)$/, /^企业地址[：:]\s*(.*)$/],
  },
  { key: "invoicePhone", patterns: [/^电话[：:]\s*(.*)$/, /^开票电话[：:]\s*(.*)$/, /^企业电话[：:]\s*(.*)$/, /^电话号码[：:]\s*(.*)$/] },
  { key: "invoiceBankName", patterns: [/^开户银行[：:]\s*(.*)$/, /^开户行[：:]\s*(.*)$/] },
  {
    key: "invoiceBankAccount",
    patterns: [/^银行账户[：:]\s*(.*)$/, /^银行账号[：:]\s*(.*)$/, /^账号[：:]\s*(.*)$/, /^银行帐号[：:]\s*(.*)$/],
  },
];

function matchLabelLine(line, patterns) {
  for (const pattern of patterns) {
    const match = line.match(pattern);
    if (match) {
      return match[1].trim();
    }
  }
  return null;
}

export function formatInvoiceProfile(item) {
  const lines = [];
  if (item.invoiceTitle) {
    lines.push(`抬头：${item.invoiceTitle}`);
  }
  if (item.invoiceTaxNo) {
    lines.push(`税号：${item.invoiceTaxNo}`);
  }
  if (item.invoiceAddress) {
    lines.push(`单位地址：${item.invoiceAddress}`);
  }
  if (item.invoicePhone) {
    lines.push(`电话：${item.invoicePhone}`);
  }
  if (item.invoiceBankName) {
    lines.push(`开户银行：${item.invoiceBankName}`);
  }
  if (item.invoiceBankAccount) {
    lines.push(`银行账户：${item.invoiceBankAccount}`);
  }
  return lines.join("\n");
}

export function parseInvoiceProfile(text) {
  const result = {
    invoiceTitle: "",
    invoiceTaxNo: "",
    invoiceAddress: "",
    invoicePhone: "",
    invoiceBankName: "",
    invoiceBankAccount: "",
  };

  if (!text?.trim()) {
    return result;
  }

  const lines = text.split(/\r?\n/);
  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) {
      continue;
    }

    let matched = false;
    for (const { key, patterns } of INVOICE_LABELS) {
      const value = matchLabelLine(line, patterns);
      if (value != null) {
        result[key] = value;
        matched = true;
        break;
      }
    }

    if (!matched && !result.invoiceTitle && !line.includes("：") && !line.includes(":")) {
      result.invoiceTitle = line;
    }
  }

  return result;
}

export function formatDeliveryProfile(item) {
  const lines = [];
  if (item.deliveryRecipient || item.deliveryPhone) {
    const recipient = item.deliveryRecipient || "";
    const phonePart = item.deliveryPhone ? `，电话：${item.deliveryPhone}` : "";
    lines.push(`收货人信息：${recipient}${phonePart}`);
  }
  if (item.deliveryAddress) {
    lines.push(item.deliveryAddress);
  }
  return lines.join("\n");
}

export function parseDeliveryProfile(text) {
  const result = {
    deliveryRecipient: "",
    deliveryPhone: "",
    deliveryAddress: "",
  };

  if (!text?.trim()) {
    return result;
  }

  const lines = text.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
  const addressLines = [];

  for (const line of lines) {
    const recipientMatch = line.match(/^收货人信息[：:]\s*(.+)$/);
    if (recipientMatch) {
      const body = recipientMatch[1];
      const phoneMatch = body.match(/^(.*?)(?:，|,)?电话[：:]\s*(.+)$/);
      if (phoneMatch) {
        result.deliveryRecipient = phoneMatch[1].replace(/[，,]\s*$/, "").trim();
        result.deliveryPhone = phoneMatch[2].trim();
      } else {
        result.deliveryRecipient = body.replace(/[，,]\s*$/, "").trim();
      }
      continue;
    }

    const ticketMatch = line.match(/^收货收票地址[：:]\s*(.+)$/);
    if (ticketMatch) {
      addressLines.push(ticketMatch[1]);
      continue;
    }

    addressLines.push(line);
  }

  if (addressLines.length) {
    const first = addressLines[0];
    const inlinePhone = first.match(/^(.*?)([，,]\s*)(?:电话[：:])?\s*(\d[\d\s-]{6,})$/);
    if (inlinePhone && !result.deliveryPhone) {
      result.deliveryAddress = inlinePhone[1].replace(/[，,]\s*$/, "").trim();
      result.deliveryPhone = inlinePhone[3].replace(/\s/g, "");
    } else {
      result.deliveryAddress = addressLines.join("\n");
      const phoneOnly = result.deliveryAddress.match(/(1\d{10}|\d{3,4}-\d{7,8})/);
      if (phoneOnly && !result.deliveryPhone) {
        result.deliveryPhone = phoneOnly[0];
      }
    }
  }

  return result;
}

export function formatPeopleBlock(value) {
  if (!value) {
    return "";
  }
  if (Array.isArray(value)) {
    return value.filter(Boolean).join("\n");
  }
  return String(value)
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
    .join("\n");
}

export function parsePeopleBlock(text) {
  if (!text?.trim()) {
    return [];
  }
  return text
    .split(/\r?\n/)
    .flatMap((line) => line.split(/[,，]/))
    .map((item) => item.trim())
    .filter(Boolean);
}

export function formatLeaders(item) {
  return formatPeopleBlock(item.groupLeader);
}

export function parseLeaders(text) {
  const people = parsePeopleBlock(text);
  return people.join("，");
}

/** 从销售组信息汇总可选显示名称：负责人、成员、仓库/送货联系人，去重保序 */
export function collectSalesGroupPeople(info) {
  if (!info) {
    return [];
  }

  const seen = new Set();
  const names = [];

  const add = (value) => {
    const normalized = String(value ?? "").trim();
    if (!normalized || seen.has(normalized)) {
      return;
    }
    seen.add(normalized);
    names.push(normalized);
  };

  parsePeopleBlock(info.groupLeader).forEach(add);

  const members = Array.isArray(info.groupMembers)
    ? info.groupMembers
    : parsePeopleBlock(info.groupMembers);
  members.forEach(add);

  parsePeopleBlock(info.warehouseContact).forEach(add);

  return names;
}

export function itemToForm(item) {
  if (!item) {
    return {
      companyShortName: "",
      invoiceProfileText: "",
      deliveryProfileText: "",
      groupLeadersText: "",
      groupMembersText: "",
      warehouseContact: "",
    };
  }

  return {
    companyShortName: item.companyShortName || "",
    invoiceProfileText: formatInvoiceProfile(item),
    deliveryProfileText: formatDeliveryProfile(item),
    groupLeadersText: formatLeaders(item),
    groupMembersText: formatPeopleBlock(item.groupMembers),
    warehouseContact: item.warehouseContact || "",
  };
}

export function formToPayload(form) {
  const invoice = parseInvoiceProfile(form.invoiceProfileText);
  const delivery = parseDeliveryProfile(form.deliveryProfileText);

  return {
    companyShortName: form.companyShortName.trim(),
    ...invoice,
    ...delivery,
    groupLeader: parseLeaders(form.groupLeadersText),
    groupMembers: parsePeopleBlock(form.groupMembersText),
    warehouseContact: form.warehouseContact.trim(),
  };
}
