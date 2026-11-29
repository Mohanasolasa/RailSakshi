import { createApp } from './app.js';
import { env } from './config/env.js';
import { safeLogger } from './utils/safeLogger.js';

const app = createApp();

app.listen(env.port, () => {
  safeLogger.info('server', 'listening', { port: env.port, env: env.nodeEnv });
});
