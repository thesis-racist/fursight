# Phase 10A — Hosted Supabase Security Inventory

## Baseline result: passed

Completion date: 2026-07-29
Linked project: `ienbjgclixkfbjkzfeoo` (`FurSight`)

The hosted inventory completed successfully after the repository and linked database
were reconciled.

## Verified hosted baseline

- All 20 repository migrations are recorded locally and remotely through
  `20260723060000`.
- The 47-check hosted TAP inventory passes.
- All public application tables have RLS enabled.
- No client-granted table has RLS disabled.
- Application `SECURITY DEFINER` routines use controlled `search_path` settings.
- The removed identity-enumeration RPC and Edge Function remain absent.
- The expected profile identity, profile RPC, retention, and medical Storage
  controls are present.
- The three expected Edge Functions are active.
- Required Edge Function secret names are present without exposing secret values.
- Medical Storage metadata and object integrity checks contain no unresolved
  orphan.
- The detailed read-only hosted SQL inventory contains no unresolved finding.
- Local pgTAP tests, database lint, final verification, and the Android build pass.

## Durable inventory commands

Run the automated hosted inventory with:

```powershell
.\scripts\phase10a-hosted-security-inventory.ps1
```

Run the detailed read-only SQL inventory from:

```text
supabase/audits/phase10a_hosted_security_inventory.sql
```

Do not commit generated CLI inventory directories, secret values, access tokens,
database passwords, user emails, or raw profile rows.
