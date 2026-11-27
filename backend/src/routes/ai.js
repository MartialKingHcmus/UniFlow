import { Router } from 'express';
import { verifyFirebaseToken } from '../middleware/verifyFirebaseToken.js';

const router = Router();
const notImplemented = (_req, res) =>
  res.status(501).json({ error: 'Not implemented' });

// Planned endpoints: deadline-scan, wbs, chat-digest, summary, quiz,
// report-insight, risk-radar, tutor.
router.use(verifyFirebaseToken);
router.post('/deadline-scan', notImplemented);
router.post('/wbs', notImplemented);
router.post('/chat-digest', notImplemented);
router.post('/summary', notImplemented);
router.post('/quiz', notImplemented);
router.post('/report-insight', notImplemented);
router.post('/risk-radar', notImplemented);
router.post('/tutor', notImplemented);
router.use(notImplemented);

export default router;
