UPDATE failures
SET status = 'INVESTIGATING'
WHERE status = 'TRIAGED';

UPDATE failure_transitions
SET to_status = 'INVESTIGATING'
WHERE to_status = 'TRIAGED';

UPDATE failure_transitions
SET from_status = 'INVESTIGATING'
WHERE from_status = 'TRIAGED';