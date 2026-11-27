import dotenv from 'dotenv';

dotenv.config();

const read = (name, fallback = '') => process.env[name]?.trim() || fallback;
const port = Number(read('PORT', '3000'));
const rateLimitPerMinute = Number(read('RATE_LIMIT_PER_MINUTE', '60'));

if (!Number.isInteger(port) || port < 0 || port > 65535) {
  throw new Error('PORT must be an integer between 0 and 65535.');
}

if (!Number.isInteger(rateLimitPerMinute) || rateLimitPerMinute < 1) {
  throw new Error('RATE_LIMIT_PER_MINUTE must be a positive integer.');
}

export const config = Object.freeze({
  port,
  nodeEnv: read('NODE_ENV', 'development'),
  geminiApiKey: read('GEMINI_API_KEY'),
  firebaseProjectId: read('FIREBASE_PROJECT_ID'),
  googleApplicationCredentials: read('GOOGLE_APPLICATION_CREDENTIALS'),
  sepayWebhookSecret: read('SEPAY_WEBHOOK_SECRET'),
  sepayAccountNumber: read('SEPAY_ACCOUNT_NUMBER'),
  sepayBankCode: read('SEPAY_BANK_CODE'),
  allowedOrigins: read('ALLOWED_ORIGINS')
    .split(',')
    .map((origin) => origin.trim())
    .filter(Boolean),
  rateLimitPerMinute
});
