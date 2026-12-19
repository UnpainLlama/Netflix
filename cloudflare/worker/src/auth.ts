import { betterAuth } from "better-auth";
import { bearer, twoFactor } from "better-auth/plugins";
import type { Env } from "./env";

function parseTrustedOrigins(env: Env, requestOrigin: string): string[] {
  const configured = (env.ALLOWED_ORIGINS ?? "")
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean);
  const authOrigin = env.BETTER_AUTH_URL
    ? [new URL(env.BETTER_AUTH_URL).origin]
    : [requestOrigin];
  return [...new Set([...authOrigin, ...configured])];
}

/** Use the request-scoped D1 binding; never capture it at module initialization. */
export function createAuth(env: Env, requestOrigin: string) {
  const googleClientIds = [
    env.GOOGLE_WEB_CLIENT_ID,
    env.GOOGLE_ANDROID_CLIENT_ID
  ].filter((value): value is string => Boolean(value));

  const socialProviders =
    googleClientIds.length > 0 && env.GOOGLE_CLIENT_SECRET
      ? {
          google: {
            clientId: googleClientIds,
            clientSecret: env.GOOGLE_CLIENT_SECRET
          }
        }
      : {};

  return betterAuth({
    appName: "Netflix",
    database: env.DB,
    secret: env.BETTER_AUTH_SECRET,
    baseURL: env.BETTER_AUTH_URL || requestOrigin,
    trustedOrigins: parseTrustedOrigins(env, requestOrigin),
    emailAndPassword: {
      enabled: true,
      autoSignIn: false,
      minPasswordLength: 12,
      maxPasswordLength: 128
    },
    socialProviders,
    user: {
      additionalFields: {
        role: {
          type: "string",
          required: false,
          defaultValue: "user",
          input: false,
          returned: true
        },
        banned: {
          type: "boolean",
          required: false,
          defaultValue: false,
          input: false,
          returned: true
        },
        banReason: {
          type: "string",
          required: false,
          input: false,
          returned: false
        },
        banExpires: {
          type: "number",
          required: false,
          input: false,
          returned: false
        }
      }
    },
    plugins: [
      bearer(),
      twoFactor({
        issuer: "Netflix",
        allowPasswordless: true,
        backupCodeOptions: { amount: 10, length: 10 }
      })
    ],
    advanced: {
      ipAddress: {
        ipAddressHeaders: ["cf-connecting-ip"]
      }
    }
  });
}
