import { Router } from 'express';
import { authenticateRequest } from '../middleware/authMiddleware.js';
import { audioUploadMiddleware, evidenceUploadMiddleware } from '../middleware/uploadMiddleware.js';
import {
  analyzeEvidence,
  createOrSyncIncident,
  createOrSyncJourney,
  createOrSyncReport,
  fetchIncident,
  fetchIncidentBundle,
  fetchIncidents,
  fetchJourney,
  fetchJourneys,
  fetchReport,
  removeEvidence,
  runOcr,
  saveTranscript,
  streamEvidenceFile,
  transcribeAudio,
  updateIncident,
  uploadEvidence
} from '../controllers/apiController.js';

const router = Router();

router.use(authenticateRequest);

router.get('/journeys', fetchJourneys);
router.post('/journeys', createOrSyncJourney);
router.get('/journeys/:id', fetchJourney);

router.get('/incidents', fetchIncidents);
router.post('/incidents', createOrSyncIncident);
router.get('/incidents/:id', fetchIncident);
router.patch('/incidents/:id', updateIncident);
router.get('/incidents/:id/bundle', fetchIncidentBundle);

router.post('/evidence', evidenceUploadMiddleware.single('file'), uploadEvidence);
router.get('/evidence/:id/file', streamEvidenceFile);
router.delete('/evidence/:id', removeEvidence);

router.post('/transcripts', saveTranscript);

router.post('/transcribe', audioUploadMiddleware.single('audio'), transcribeAudio);
router.post('/ocr', runOcr);
router.post('/analyze', analyzeEvidence);

router.post('/reports', createOrSyncReport);
router.get('/reports/:id', fetchReport);

export default router;
