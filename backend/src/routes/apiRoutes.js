import { Router } from 'express';
import { authenticateRequest } from '../middleware/authMiddleware.js';
import { audioUploadMiddleware } from '../middleware/uploadMiddleware.js';
import {
  analyzeEvidence,
  createOrSyncIncident,
  createOrSyncJourney,
  createOrSyncReport,
  fetchIncident,
  fetchJourney,
  fetchReport,
  runOcr,
  transcribeAudio
} from '../controllers/apiController.js';

const router = Router();

router.use(authenticateRequest);

router.post('/journeys', createOrSyncJourney);
router.get('/journeys/:id', fetchJourney);

router.post('/incidents', createOrSyncIncident);
router.get('/incidents/:id', fetchIncident);

router.post('/transcribe', audioUploadMiddleware.single('audio'), transcribeAudio);
router.post('/ocr', runOcr);
router.post('/analyze', analyzeEvidence);

router.post('/reports', createOrSyncReport);
router.get('/reports/:id', fetchReport);

export default router;
