package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import java.util.ArrayList;
import java.util.List;

/**
 * Xây multi-row UPSERT SQL cho từng bảng projection.
 *
 * <p>PostgreSQL giới hạn 65535 parameter/prepared statement. Builder tự chia batch để tránh vượt
 * giới hạn. Caller chỉ cần đưa list row và biết số column/row.
 */
public final class ProjectionUpsertBuilder {

  private static final int PG_PARAM_LIMIT = 65_000; // an toàn dưới 65535

  private ProjectionUpsertBuilder() {}

  /**
   * Build câu UPSERT nhiều dòng. Trả về {@code null} nếu danh sách rỗng.
   *
   * @param table tên bảng (đã được validate ở caller, không dùng input user)
   * @param columns danh sách cột (KHÔNG bao gồm cột conflict key nếu khác biệt — caller tự chuẩn
   *     bị)
   * @param rowCount số row
   * @param conflictTarget ví dụ {@code "(zeebe_key)"} — phải khớp unique constraint
   * @param updateColumns danh sách cột cần update khi conflict (thường là tất cả trừ PK)
   * @param preWhereList nếu cần set cột trước WHERE (rỗng thường)
   */
  public static String build(
      String table,
      List<String> columns,
      int rowCount,
      String conflictTarget,
      List<String> updateColumns) {

    if (rowCount <= 0) return null;
    int columnsPerRow = columns.size();
    int maxRowsPerStatement = Math.max(1, PG_PARAM_LIMIT / columnsPerRow);
    if (rowCount > maxRowsPerStatement) {
      throw new IllegalArgumentException(
          "rowCount "
              + rowCount
              + " exceeds max "
              + maxRowsPerStatement
              + " for "
              + columnsPerRow
              + " columns");
    }

    StringBuilder sql = new StringBuilder(128 + rowCount * columnsPerRow * 4);
    sql.append("INSERT INTO ").append(table).append(" (");
    sql.append(String.join(", ", columns));
    sql.append(") VALUES ");

    String rowPlaceholder =
        "(" + String.join(", ", java.util.Collections.nCopies(columnsPerRow, "?")) + ")";
    for (int i = 0; i < rowCount; i++) {
      if (i > 0) sql.append(", ");
      sql.append(rowPlaceholder);
    }

    if (updateColumns != null && !updateColumns.isEmpty()) {
      sql.append(" ON CONFLICT ").append(conflictTarget).append(" DO UPDATE SET ");
      for (int i = 0; i < updateColumns.size(); i++) {
        if (i > 0) sql.append(", ");
        String col = updateColumns.get(i);
        sql.append(col).append(" = EXCLUDED.").append(col);
      }
    } else {
      sql.append(" ON CONFLICT ").append(conflictTarget).append(" DO NOTHING");
    }
    return sql.toString();
  }

  /** Chia 1 list lớn thành nhiều chunk, mỗi chunk đủ nhỏ để không vượt param limit. */
  public static <T> List<List<T>> chunk(List<T> items, int columnsPerRow) {
    if (items == null || items.isEmpty()) return List.of();
    int maxRowsPerStatement = Math.max(1, PG_PARAM_LIMIT / columnsPerRow);
    List<List<T>> out = new ArrayList<>();
    for (int i = 0; i < items.size(); i += maxRowsPerStatement) {
      int to = Math.min(i + maxRowsPerStatement, items.size());
      out.add(items.subList(i, to));
    }
    return out;
  }
}
