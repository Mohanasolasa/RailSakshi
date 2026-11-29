import multer from 'multer';

const ALLOWED_AUDIO_MIMES = new Set([
  'audio/mp4',
  'audio/m4a',
  'audio/aac',
  'audio/mpeg',
  'audio/wav',
  'audio/webm',
  'audio/ogg',
  'application/octet-stream'
]);

const ALLOWED_MEDIA_MIMES = new Set([
  ...ALLOWED_AUDIO_MIMES,
  'image/jpeg',
  'image/jpg',
  'image/png',
  'image/webp'
]);

export const audioUploadMiddleware = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: 25 * 1024 * 1024 // 25 MB max audio file
  },
  fileFilter: (_req, file, cb) => {
    if (ALLOWED_AUDIO_MIMES.has(file.mimetype)) {
      cb(null, true);
    } else {
      cb(new Error('Unsupported audio MIME type.'));
    }
  }
});

export const evidenceUploadMiddleware = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: 25 * 1024 * 1024
  },
  fileFilter: (_req, file, cb) => {
    if (ALLOWED_MEDIA_MIMES.has(file.mimetype)) {
      cb(null, true);
    } else {
      cb(new Error('Unsupported evidence MIME type.'));
    }
  }
});
