export interface Env {
  DB: D1Database;
  BETTER_AUTH_SECRET: string;
  BETTER_AUTH_URL?: string;
  GOOGLE_WEB_CLIENT_ID?: string;
  GOOGLE_ANDROID_CLIENT_ID?: string;
  GOOGLE_CLIENT_SECRET?: string;
  TMDB_READ_ACCESS_TOKEN?: string;
  ADMIN_BOOTSTRAP_SECRET?: string;
  ALLOWED_ORIGINS?: string;
}

export interface Principal {
  userId: string;
  sessionId: string;
  email: string;
  role: "user" | "admin";
  twoFactorEnabled: boolean;
}

export interface AppVariables {
  requestId: string;
  principal: Principal;
}

export type AppEnv = {
  Bindings: Env;
  Variables: AppVariables;
};

export class HttpError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string
  ) {
    super(message);
    this.name = "HttpError";
  }
}
