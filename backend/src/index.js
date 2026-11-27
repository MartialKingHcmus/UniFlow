import cors from 'cors';
import express from 'express';
import { config } from './config/env.js';
import { rateLimitMiddleware } from './middleware/rateLimit.js';
import aiRouter from './routes/ai.js';
import driveRouter from './routes/drive.js';
import healthRouter from './routes/health.js';
import sepayRouter from './routes/sepay.js';

const app = express();

app.use(cors({
  origin: config.allowedOrigins.length > 0 ? config.allowedOrigins : false
}));
app.use(rateLimitMiddleware);
app.use(express.json());

app.use('/health', healthRouter);
app.use('/api/ai', aiRouter);
app.use('/api/drive', driveRouter);
app.use('/api/sepay', sepayRouter);

app.use((error, _req, res, next) => {
  if (res.headersSent) {
    return next(error);
  }

  const status = Number.isInteger(error.status) && error.status >= 400 && error.status <= 599
    ? error.status
    : 500;

  if (status === 500) {
    console.error(error);
  }

  return res.status(status).json({
    error: status === 500 ? 'Internal server error' : error.message
  });
});

app.listen(config.port, () => {
  console.log(`UniFlow backend listening on port ${config.port}`);
});
