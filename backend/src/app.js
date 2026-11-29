import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import rateLimit from 'express-rate-limit';
import { env } from './config/env.js';
import { requestLogger, errorHandler } from './middleware/errorAndLogging.js';
import apiRoutes from './routes/apiRoutes.js';
import { storageMode } from './repositories/dataStoreRepository.js';
import { ok, fail } from './utils/apiResponse.js';

export function createApp() {
  const app = express();
  app.set('trust proxy', 1);

  app.use(
    helmet({
      crossOriginResourcePolicy: { policy: 'cross-origin' }
    })
  );
  app.use(
    cors({
      origin: env.corsAllowedOrigins,
      methods: ['GET', 'POST', 'PATCH', 'DELETE', 'OPTIONS']
    })
  );
  app.use(
    rateLimit({
      windowMs: env.rateLimitWindowMs,
      max: env.rateLimitMaxRequests,
      standardHeaders: true,
      legacyHeaders: false
    })
  );
  app.use(express.json({ limit: '16mb' }));
  app.use(requestLogger);

  app.get('/health', (_req, res) => {
    ok(res, {
      service: 'railsakshi-backend',
      status: 'healthy',
      storageMode: storageMode(),
      sttConfigured: Boolean(env.openAiApiKey),
      llmConfigured: Boolean(env.geminiApiKey)
    });
  });

  app.use('/api', apiRoutes);

  app.use((_req, res) => {
    fail(res, 404, 'ROUTE_NOT_FOUND', 'Requested API endpoint does not exist.');
  });

  app.use(errorHandler);
  return app;
}
