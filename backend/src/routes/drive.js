import { Router } from 'express';
import { verifyFirebaseToken } from '../middleware/verifyFirebaseToken.js';

const router = Router();

router.use(verifyFirebaseToken, (_req, res) =>
  res.status(501).json({ error: 'Not implemented' })
);

export default router;
