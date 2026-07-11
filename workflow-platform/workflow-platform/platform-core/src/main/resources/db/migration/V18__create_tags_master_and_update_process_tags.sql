-- 1. Tạo bảng tags_master nếu chưa tồn tại (khớp với TagMasterEntity)
CREATE TABLE IF NOT EXISTS tags_master (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Di cư dữ liệu cũ từ process_tags.tag sang tags_master (nếu có dữ liệu)
-- Chuẩn hóa dữ liệu bằng cách chuyển thành viết thường (lowercase) và cắt khoảng trắng thừa
INSERT INTO tags_master (id, name, created_at)
SELECT DISTINCT gen_random_uuid(), LOWER(TRIM(tag)), now()
FROM process_tags
WHERE tag IS NOT NULL AND tag <> ''
ON CONFLICT (name) DO NOTHING;

-- 3. Thêm cột tag_master_id vào bảng process_tags
ALTER TABLE process_tags ADD COLUMN IF NOT EXISTS tag_master_id UUID;

-- 4. Cập nhật giá trị cho cột tag_master_id dựa trên liên kết name trong tags_master
UPDATE process_tags pt
SET tag_master_id = tm.id
FROM tags_master tm
WHERE LOWER(TRIM(pt.tag)) = tm.name;

-- 5. Thiết lập ràng buộc NOT NULL cho cột tag_master_id sau khi đã cập nhật dữ liệu thành công
ALTER TABLE process_tags ALTER COLUMN tag_master_id SET NOT NULL;

-- 6. Xóa ràng buộc UNIQUE cũ uq_process_tags_definition_tag
ALTER TABLE process_tags DROP CONSTRAINT IF EXISTS uq_process_tags_definition_tag;

-- 7. Xóa cột tag kiểu VARCHAR không còn sử dụng
ALTER TABLE process_tags DROP COLUMN IF EXISTS tag;

-- 8. Tạo ràng buộc UNIQUE mới kết hợp (process_definition_id, tag_master_id)
ALTER TABLE process_tags ADD CONSTRAINT uq_process_tags_definition_tag_master UNIQUE (process_definition_id, tag_master_id);

-- 9. Thêm ràng buộc khóa ngoại từ process_tags liên kết đến tags_master
ALTER TABLE process_tags ADD CONSTRAINT fk_process_tags_tag_master FOREIGN KEY (tag_master_id) REFERENCES tags_master(id);