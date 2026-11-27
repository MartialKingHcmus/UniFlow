import { rateLimit } from 'express-rate-limit';
import { config } from '../config/env.js';

export const rateLimitMiddleware = rateLimit({
  windowMs: 60 * 1000,
  limit: config.rateLimitPerMinute,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'Too many requests' }
});
