import api, { ensureBackendReady } from "./api";
import type { Role } from "@/lib/auth";

/**
 * Aligned with Spring Boot backend:
 *   AuthController      /api/auth/{register,login,me,test}
 *   AuthResponse        { token, message, role }
 *   CurrentUserResponse { userId, institutionId, firstName, lastName, name, email, phone, role }
 *   RegisterRequest     { firstName, lastName, email, password, phone, roleId, institutionId }
 *   LoginRequest        { email, password }
 */

export interface AuthResponse {
  token: string | null;
  message: string;
  role: Role | null;
}

export interface CurrentUser {
  userId: number;
  institutionId: number | null;
  firstName: string;
  lastName: string;
  name: string;
  email: string;
  phone: string | null;
  role: Role;
  requestedRole?: Role | null;
}

export interface RegisterPayload {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone?: string;
  roleId?: number;
  requestedRole?: Role;
  /** Send either an existing institutionId… */
  institutionId?: number;
  /** …or a new institution name — the backend creates it if it does not exist. */
  institutionName?: string;
}

export const login = async (email: string, password: string) => {
  await ensureBackendReady();
  return api.post<AuthResponse>("/api/auth/login", { email, password }, { timeout: 90000 }).then((r) => r.data);
};

export const register = async (payload: RegisterPayload) => {
  await ensureBackendReady();
  const path = payload.requestedRole && payload.requestedRole !== "STUDENT" ? "/api/auth/register-role" : "/api/auth/register";
  return api.post<AuthResponse>(path, payload, { timeout: 90000 }).then((r) => r.data);
};

/** POST /api/auth/google — backend verifies the Google ID token and returns the LabGrid JWT. */
export const googleLogin = async (credential: string) => {
  await ensureBackendReady();
  return api.post<AuthResponse>("/api/auth/google", { credential }, { timeout: 90000 }).then((r) => r.data);
};

export const me = async () => {
  await ensureBackendReady();
  return api.get<CurrentUser>("/api/auth/me").then((r) => r.data);
};


/** NOT IMPLEMENTED IN BACKEND (no /api/auth/forgot-password yet). */
export const forgotPassword = (email: string) =>
  api.post("/api/auth/forgot-password", { email }).then((r) => r.data);

export const resetPassword = (token: string, password: string) =>
  api.post("/api/auth/reset-password", { token, password }).then((r) => r.data);
