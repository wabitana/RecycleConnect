# Business Workflows

## 1. Material Request & Quantity Reservation State Machine

```text
PENDING ──(Owner Accept + FOR UPDATE lock)──▶ ACCEPTED ──(Owner Ready)──▶ READY_FOR_COLLECTION ──(Owner Complete)──▶ COMPLETED
   │                                              │                                  │
   ├──(Owner Reject)──▶ REJECTED                  └──(Cancel)──▶ CANCELLED           └──(Owner/Admin Cancel)──▶ CANCELLED
   └──(Requester Cancel)──▶ CANCELLED                (restores reserved quantity)       (restores reserved quantity)
```

### Concurrency Safety
When `MaterialRequestService.acceptRequest` executes:
1. Opens a JDBC transaction (`autoCommit = false`).
2. Acquires a row-level lock on `material_requests` (`FOR UPDATE`).
3. Acquires a row-level lock on `materials` (`SELECT ... FROM materials WHERE id = ? FOR UPDATE`).
4. Verifies `available_quantity >= requested_quantity`. If two concurrent requests exceed remaining stock, the second thread blocks on the lock and receives `409 Conflict` once the first commits.
5. Deducts `available_quantity`, adds to `reserved_quantity`, updates `availability_status` (`PARTIALLY_RESERVED` or `RESERVED`), creates a `transactions` record, creates/reuses a `conversations` thread, writes a `notifications` row, and commits atomically.

## 2. Recycling Company Verification Workflow

```text
PENDING ──▶ UNDER_REVIEW ──▶ VERIFIED
   │              │             │
   └──────────────┴──▶ REJECTED └──▶ SUSPENDED
```

- Newly registered companies start in `PENDING` status and are blocked from submitting material requests (`403 Forbidden`).
- Companies upload business licenses, TIN certificates, or environmental permits to private storage.
- Administrators inspect documents via authorized `/api/files/company-docs/{filename}` and transition status, triggering audit logs and user notifications.
