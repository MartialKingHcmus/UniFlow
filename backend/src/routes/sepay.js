import { Router } from 'express';

const router = Router();

router.post('/webhook', (_req, res) => {
  // TODO: use the raw body for HMAC-SHA256 signature verification, accept only
  // transferType "in" with the "UFCF" prefix, and deduplicate by unique sepayId.
  return res.status(501).json({ error: 'Not implemented' });
});

export default router;
