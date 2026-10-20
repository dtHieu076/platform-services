export interface UpdateProcessPermissionsRequest {
  /** Replace toàn bộ set quyền. Mảng rỗng = xóa hết. */
  readonly processDefinitionIds: readonly string[];

  /** Lý do thay đổi — bắt buộc theo audit policy. Tối thiểu 10 ký tự. */
  readonly reason: string;
}
