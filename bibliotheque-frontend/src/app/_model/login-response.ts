export interface LoginRole {
  roleId?: number;
  roleName: string;
}

export interface LoginUser {
  userId: number;
  name: string;
  username: string;
  role: LoginRole[];
}

export interface LoginResponse {
  user: LoginUser;
  jwtToken: string;
}
