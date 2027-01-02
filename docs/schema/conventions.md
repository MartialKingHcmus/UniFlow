# Data conventions

Firestore document ID is stable; UID comes from Firebase Auth, never email. Use Firestore Timestamp for instants and IANA timezone for display; date-only is YYYY-MM-DD plus timezone. Null means unknown and differs from zero. Enums are uppercase. Required timestamps are server generated in production. Never store binary/Base64, credentials or secrets in Firestore. Validate in code and rules. Schema changes need owner and consumer review.
