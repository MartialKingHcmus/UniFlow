export function verifyFirebaseToken(_req, res) {
  // TODO: verify the Firebase ID token with firebase-admin before allowing access.
  return res.status(501).json({ error: 'Not implemented' });
}
