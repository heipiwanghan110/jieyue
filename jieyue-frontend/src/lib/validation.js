const USERNAME_PATTERN = /^[a-zA-Z0-9._-]{2,32}$/;

export function validateLoginForm(username, password) {
  const errors = {};
  const trimmedUsername = username.trim();

  if (!trimmedUsername) {
    errors.username = "请输入用户名";
  } else if (!USERNAME_PATTERN.test(trimmedUsername)) {
    errors.username = "用户名仅支持 2–32 位字母、数字、点、下划线或连字符";
  }

  if (!password) {
    errors.password = "请输入密码";
  } else if (password.length < 6) {
    errors.password = "密码至少 6 位";
  }

  return errors;
}

export function hasFieldErrors(errors) {
  return Boolean(errors.username || errors.password);
}
