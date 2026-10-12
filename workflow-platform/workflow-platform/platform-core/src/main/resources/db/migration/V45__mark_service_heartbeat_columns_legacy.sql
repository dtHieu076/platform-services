-- V45: Đánh dấu 2 cột legacy từ cơ chế REST polling.
--
-- Cơ chế mới: worker heartbeat được ghi vào worker registry (Redis / memory),
-- KHÔNG còn update 2 cột này. FE sẽ derive connection status từ worker count.
--
-- Giữ cột để backward compat — sẽ xóa trong refactor sau khi FE migration xong.
-- Thêm COMMENT để dễ nhận diện khi audit schema.

COMMENT ON COLUMN services.last_heartbeat_at IS
  'DEPRECATED (since V45): legacy từ REST polling. Cơ chế mới dùng worker registry. '
  'Sẽ xóa trong refactor tương lai.';

COMMENT ON COLUMN services.connection_status IS
  'DEPRECATED (since V45): legacy từ REST polling. FE derive từ worker registry. '
  'Sẽ xóa trong refactor tương lai.';