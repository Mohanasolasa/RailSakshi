import { fail } from '../utils/apiResponse.js';
import { safeLogger } from '../utils/safeLogger.js';

export function requestLogger(req, res, next) {
  const start = Date.now();
  res.on('finish', () => {
    safeLogger.info('http', 'request_completed', {
      method: req.method,
      path: req.path,
      statusCode: res.statusCode,
      durationMs: Date.now() - start
    });
  });
  next();
}

export function errorHandler(err, req, res, _next) {
  if (err?.name === 'MulterError') {
    return fail(res, 400, 'UPLOAD_ERROR', err.message || 'Invalid file upload.');
  }
  safeLogger.error('http', 'unhandled_error', {
    path: req.path,
    errorType: err?.name || 'Error'
  });
  return fail(res, 500, 'INTERNAL_ERROR', 'An unexpected server error occurred.');
}
