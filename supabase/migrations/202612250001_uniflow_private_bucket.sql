-- UniFlow V2 PoC 1 — Shared private storage bucket (`uniflow-private`).
-- Reference: docs/schema/SCHEMA_V2.md & docs/UNIFLOW_ENGINEERING_V2.html.
--
-- SECURITY: Clients have ZERO direct storage.objects policies on this bucket.
-- Every upload intent, finalize, download URL, delete, and orphan cleanup MUST
-- go through authenticated Supabase Edge Functions verifying Firebase ID Token
-- (RS256) and live Firestore ownership/membership/grant state.
--
-- Canonical object paths (server-generated only):
--   TV2 Learning docs (06):   users/{uid}/docs/{docId}/v{version}/{sha8}_{safeName}
--   TV2 Review packs (10):    packs/{packId}/snapshots/{snapshotId}/{itemId}_{safeName}
--   TV3 Task submissions (13):projects/{projectId}/tasks/{taskId}/submissions/v{version}/{fileId}_{safeName}
--   TV4 Curriculum (17):      users/{uid}/curriculum/{curriculumVersionId}/{fileId}_{safeName}
--   TV4 Conduct (20):         users/{uid}/conduct/{activityId}/{fileId}_{safeName}

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'uniflow-private',
  'uniflow-private',
  false,
  20971519, -- Strictly < 20 MiB (20 * 1024 * 1024 - 1), aligned with firebase/storage.rules & DocumentLimits.kt
  array[
    'application/pdf',
    'image/jpeg',
    'image/png',
    'image/webp',
    'text/plain',
    'text/csv',
    'text/comma-separated-values',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'application/vnd.openxmlformats-officedocument.presentationml.presentation',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    'application/zip'
  ]
)
on conflict (id) do update set
  public = false,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;
