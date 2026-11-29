/**
 * Logs operational metadata only. Never logs audio bytes, transcripts, OCR text,
 * PNR/UTS identifiers, or environment secrets.
 */
export const safeLogger = {
  info(scope, message, meta = {}) {
    console.log(JSON.stringify({ level: 'info', scope, message, ...meta, ts: new Date().toISOString() }));
  },
  warn(scope, message, meta = {}) {
    console.warn(JSON.stringify({ level: 'warn', scope, message, ...meta, ts: new Date().toISOString() }));
  },
  error(scope, message, meta = {}) {
    console.error(JSON.stringify({ level: 'error', scope, message, ...meta, ts: new Date().toISOString() }));
  }
};
