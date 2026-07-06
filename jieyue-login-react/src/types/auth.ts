export type MenuItem = {
  key: string;
  label: string;
};

export type AuthUser = {
  token?: string;
  username: string;
  displayName: string;
  role: string;
  roleLabel: string;
  menus: MenuItem[];
};

export type FieldErrors = {
  username?: string;
  password?: string;
};
