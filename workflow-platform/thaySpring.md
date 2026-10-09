# REFACTOR SKILL — Workflow Platform Core

> **Mục đích file này:** Handover guide cho AI assistant. Đọc file này TRƯỚC KHI đề xuất bất kỳ thay đổi nào. File này mô tả:
> - Tư tưởng kiến trúc **cũ** (đang tồn tại trong code) và lý do nó tồn tại
> - Tư tưởng kiến trúc **mới** (đích đến) và nguyên tắc cải cách
> - Các convention bắt buộc khi refactor
> - Trạng thái tiến độ từng module
> - Playbook từng bước để thực hiện an toàn
>
> **Cách dùng:** User sẽ attach file này + repomix của project. AI đọc file này, đối chiếu với repomix, rồi tiếp tục refactor theo đúng convention.

---

## 1. Bối cảnh dự án

- **Tech stack:** Java 21, Spring Boot 3.x, PostgreSQL, Flyway, Redis, Zeebe (Camunda 8).
- **Kiến trúc code:** Hexagonal / Ports & Adapters.
- **Cấu trúc package:** Vertical slice theo feature (`auditlog/`, `identityaccess/`, `processinstance/`, `job/`, `incident/`, `integration/`, `notification/`, `processdefinition/`, `topic/`, `usertask/`, `worker/`, `dashboard/`, `systemconfig/`, `backgroundjob/`, `bpmnevent/`, `shared/`, `platform/`).
- **~30 module**, mỗi module có cấu trúc 4 tầng cố định:
  ```
  <module>/
    application/
      command/          ← record (input DTO)
      query/            ← record (input DTO cho read)
      port/in/          ← interface use case
      port/out/         ← interface ra hạ tầng
      usecase/          ← *Handler implements port/in
      mapper/           ← *ViewMapper / *RestMapper (application-level)
      view/             ← record (output DTO của application)
    domain/
      model/            ← aggregate, value object
      policy/           ← business rules (pure Java)
      valueobject/
      event/
    infrastructure/
      persistence/adapter/  ← JPA adapter
      persistence/entity/   ← JPA entity
      persistence/mapper/   ← domain ↔ entity mapper
      transaction/          ← Transactional decorator (SẼ XÓA)
      integration/          ← adapter ra module khác
      security/             ← adapter bảo mật
      audit/
    interfaces/rest/
      controller/           ← @RestController
      mapper/               ← REST mapper (Request ↔ Command, View ↔ Response)
      request/              ← record + @Valid
      response/             ← record (SẼ XÓA nếu trùng View)
    wiring/                 ← @Configuration chứa @Bean thủ công (SẼ GIẢM MẠNH)
  ```

---

## 2. Tư tưởng CŨ (đang tồn tại trong code — cần hiểu để refactor đúng)

### 2.1. Triết lý

**"Application layer = Java thuần. Framework chỉ ở infrastructure."**

- Domain: pure Java, không annotation.
- Application: pure Java, không annotation.
- Infrastructure: Spring (`@Repository`, `@Component`, `@Configuration`).
- Interfaces REST: Spring (`@RestController`).
- **Wiring:** 100% thủ công qua `@Configuration` classes với `@Bean` methods.
- **Transaction:** dùng **Decorator pattern** — mỗi use case có 1 class `Transactional*UseCase` chỉ wrap `@Transactional` rồi delegate.

### 2.2. Ví dụ điển hình 1 use case (module `team`)

```
application/command/CreateTeamCommand.java
application/mapper/TeamViewMapper.java
application/port/in/CreateTeamUseCase.java
application/port/out/CurrentActorPort.java
application/port/out/TeamAuditPort.java
application/port/out/TeamOwnershipGuardPort.java
application/port/out/TeamQueryRepositoryPort.java
application/port/out/TeamRepositoryPort.java
application/query/GetTeamByIdQuery.java
application/usecase/CreateTeamHandler.java
application/view/TeamDetailView.java
infrastructure/transaction/TransactionalCreateTeamUseCase.java
interfaces/rest/mapper/TeamRestMapper.java
interfaces/rest/request/CreateTeamRequest.java
interfaces/rest/response/TeamDetailResponse.java
wiring/TeamTransactionConfig.java      (@Bean cho 7 use case)
wiring/TeamUseCaseConfig.java
wiring/TeamPersistenceConfig.java
wiring/TeamAuditConfig.java
wiring/TeamSecurityConfig.java
```

→ **~15 file cho 1 CRUD đơn giản.**

### 2.3. Boilerplate pattern phải nhận diện

**Pattern A — Transactional Decorator (150 file toàn repo):**
```java
public class TransactionalCreateTeamUseCase implements CreateTeamUseCase {
    private final CreateTeamUseCase delegate;
    public TransactionalCreateTeamUseCase(CreateTeamUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public TeamDetailView execute(CreateTeamCommand input) { return delegate.execute(input); }
}
```
→ Chỉ có tác dụng thêm `@Transactional`. Không mang giá trị kiến trúc.

**Pattern B — Wiring Config (100 file toàn repo):**
```java
@Configuration
public class TeamTransactionConfig {
    @Bean
    public CreateTeamUseCase createTeamUseCase(TeamRepositoryPort teams, ...) {
        return new TransactionalCreateTeamUseCase(
            new CreateTeamHandler(teams, audit, actor, slugPolicy, creationPolicy, mapper, clock));
    }
    // ... 7 @Bean nữa
}
```
→ Thay thế vai trò của `@Service`. Hoàn toàn có thể dùng annotation.

**Pattern C — Response trùng View (200 file toàn repo):**
```java
// application/view/TeamDetailView.java
public record TeamDetailView(UUID id, String name, ...) {}

// interfaces/rest/response/TeamDetailResponse.java
public record TeamDetailResponse(UUID id, String name, ...) {}  // giống 100%
```
→ 2 DTO giống hệt nhau, chỉ để "phân tầng".

**Pattern D — Mapper rỗng (80 file toàn repo):**
```java
public final class IncidentViewMapper {}  // không có method nào
```
→ Dead file.

---

## 3. Tư tưởng MỚI (đích đến — đang chuyển đổi)

### 3.1. Triết lý mới

**"Spring-native application + Pure domain + giữ Ports."**

Ba tầng:
1. **Domain (pure Java):** aggregate, value object, policy. Không annotation. **KHÔNG ĐỔI.**
2. **Application (Spring `@Service`):** Handler = `@Service` + `@Transactional` + constructor injection. Vẫn `implements` port/in. Vẫn gọi port/out.
3. **Infrastructure (Spring `@Repository`/`@Component`):** Adapter implements port/out.

**Nguyên tắc cốt lõi:**
- ✅ **GIỮ** toàn bộ `port/in` và `port/out` — interface là tài sản quý.
- ✅ **GIỮ** domain layer pure Java.
- ✅ **GIỮ** structure package theo feature.
- ❌ **BỎ** Transactional decorator.
- ❌ **BỎ** Wiring config (thay bằng annotation).
- ❌ **BỎ** Response nếu trùng View (dùng View trực tiếp).
- ❌ **BỎ** Mapper rỗng.
- ⚠️ **CÂN NHẮC** gộp Command ↔ Request nếu Request không có validation đặc biệt.

### 3.2. Ví dụ 1 use case mới

```
application/
  CreateTeamCommand.java     ← record input
  CreateTeamUseCase.java     ← interface (port in) — GIỮ
  CreateTeamHandler.java     ← @Service + @Transactional + @RequiredArgsConstructor
  TeamDetailView.java        ← record output, dùng luôn cho REST
  TeamRepositoryPort.java    ← interface (port out) — GIỮ
  TeamAuditPort.java         ← interface — GIỮ
  CurrentActorPort.java      ← interface — GIỮ
interfaces/rest/
  CreateTeamRequest.java     ← record + @Valid
  TeamController.java        ← inject CreateTeamUseCase, trả ApiResponse<TeamDetailView>
infrastructure/persistence/adapter/
  JpaTeamRepositoryAdapter.java  ← @Repository
infrastructure/security/
  CurrentActorAdapter.java       ← @Component
infrastructure/audit/
  TeamAuditAdapter.java          ← @Component
```

→ **~11 file**, giảm từ 15 file. **Xóa 150 file Transactional + 100 file Wiring + 200 file Response trên toàn repo.**

### 3.3. Skeleton Handler mới

```java
package com.workflowplatform.core.<module>.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
// ... imports cũ

@Service
@Transactional(readOnly = true)   // hoặc @Transactional cho write
@RequiredArgsConstructor          // Lombok — thay constructor thủ công
public final class GetXxxHandler implements GetXxxUseCase {

    private final XxxRepositoryPort repo;   // KHÔNG cần @Autowired
    private final XxxQueryPort query;

    @Override
    public XxxView execute(XxxQuery input) {
        // body giữ nguyên
    }
}
```

**Phân loại `@Transactional`:**
- **Write handler** (start / suspend / resume / terminate / update / create / delete / move / sync) → `@Transactional`
- **Read handler** (list / get / lookup / preview / history / timeline) → `@Transactional(readOnly = true)`

### 3.4. Skeleton Adapter mới

```java
@Repository                       // hoặc @Component cho non-JPA
@RequiredArgsConstructor
public final class JpaXxxRepositoryAdapter implements XxxRepositoryPort {
    private final XxxSpringDataRepository repo;
    private final XxxJpaMapper mapper;
    // method giữ nguyên
}
```

**Phân loại:**
- `infrastructure/persistence/adapter/*` → `@Repository`
- `infrastructure/integration/*`, `infrastructure/security/*`, `infrastructure/audit/*`, `infrastructure/environment/*`, `infrastructure/zeebe/*`, `infrastructure/zeebeexport/*`, `infrastructure/bpmn/*` → `@Component`
- `domain/policy/*` → `@Component` (nếu stateless, không dependency)

### 3.5. Khi nào giữ `@Configuration`?

**CHỈ GIỮ** khi:
- Cần `@ConditionalOnProperty` (VD `CacheAdapterConfig` chọn memory vs redis).
- Cần `@Bean` factory method với logic phức tạp (VD `ZeebeClientConfiguration`, `SecurityConfig`).
- Cần `@EnableXxx` (VD `@EnableJpaAuditing`, `@EnableScheduling`).
- Cross-module beans cần thứ tự khởi tạo đặc biệt.

**XÓA** tất cả `*TransactionConfig`, `*UseCaseConfig`, `*PersistenceConfig`, `*RestConfig`, `*AuditConfig`, `*SecurityConfig` (nếu chỉ là `return new Xxx()` đơn giản).

---

## 4. Convention bắt buộc khi refactor

### 4.1. Quy tắc bất di bất dịch

1. **KHÔNG đổi tên public API endpoint** trừ khi user cho phép. Field JSON trong response phải giữ nguyên tên — nếu View có field khác tên Response, phải **đổi View cho khớp Response** (giữ API stable).
2. **KHÔNG đổi logic nghiệp vụ.** Refactor chỉ thay đổi cách wire, không đổi behavior.
3. **KHÔNG bỏ `port/in`, `port/out`, aggregate, policy.**
4. **KHÔNG dùng field injection** (`@Autowired` trên field). Luôn dùng `@RequiredArgsConstructor` (Lombok).
5. **KHÔNG commit `@Transactional` vào domain policy.**
6. **Giữ nguyên các import hiện có**, chỉ thêm mới khi cần.

### 4.2. Xử lý CRLF (Windows)

⚠️ **Đã gặp lỗi: dùng `perl -i` hoặc `sed -i` trên file CRLF → hỏng cấu trúc file → IDE báo lỗi sai ("Flexible Constructor Bodies available with source level 25").**

**Quy tắc:** Mọi script edit file phải:
- Viết bằng **Python** (đọc binary → normalize về LF → xử lý → convert ngược về CRLF nếu gốc CRLF).
- Hoặc dùng `dos2unix` trước và `unix2dos` sau.
- **KHÔNG** dùng `perl -i`, `sed -i` cho Java files trên Windows.

### 4.3. Xử lý bean conflicts

Khi chuyển `Transactional*UseCase` → `@Service` trên Handler, **phải xóa `@Bean` khai báo cũ** trong `*TransactionConfig`, nếu không Spring sẽ throw `NoUniqueBeanDefinitionException` lúc startup.

### 4.4. Thứ tự ưu tiên refactor (đã chốt)

| Bước | Nội dung | Rủi ro |
|---|---|---|
| **3.1** | Gộp `@Transactional` vào Handler, xóa `Transactional*UseCase` | Thấp |
| **3.2** | Chuyển Adapter sang `@Repository`/`@Component`, xóa Wiring config | Trung bình |
| **3.3** | Xóa `Response` trùng `View`, sửa Controller + REST mapper | Trung bình (đổi API nếu field khác tên) |
| **3.4** | Xóa mapper rỗng, clean mapper còn lại, thêm Lombok `@RequiredArgsConstructor` cho Handler/Adapter | Thấp |
| **3.5** | (Optional) Gộp `Command` ↔ `Request` cho use case đơn giản | Cao (coupling) |

**Bắt buộc:** sau mỗi bước phải compile + chạy integration test trước khi sang bước tiếp.

---

## 5. Progress tracker

### Legend
- ✅ Done (đã refactor xong)
- 🚧 In progress
- ⬜ Not started
- ⏸ Paused (có lý do cụ thể)

### Bảng tiến độ theo module

| Module | 3.1 (Tx→Handler) | 3.2 (Adapter annot) | 3.3 (Response→View) | 3.4 (clean mapper) | Ghi chú |
|---|---|---|---|---|---|
| `auditlog` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `backgroundjob` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `bpmnevent` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `dashboard` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `identityaccess` | ⬜ | ⬜ | ⬜ | ⬜ | Module lớn, nhiều sub-module |
| `incident` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `integration` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `job` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `jobgateway` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `notification` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `processdefinition` | ⬜ | ⬜ | ⬜ | ⬜ | |
| **`processinstance`** | 🚧 | ⬜ | ⬜ | ⬜ | **Đang làm bước 3.1** |
| `systemconfig` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `topic` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `usertask` | ⬜ | ⬜ | ⬜ | ⬜ | |
| `worker` | ⬜ | ⬜ | ⬜ | ⬜ | |

### Chi tiết module `processinstance` (đang thực hiện)

**Trạng thái:** Đang làm bước 3.1. Lần chạy đầu dùng bash + perl bị lỗi CRLF trên Windows. Cần:
1. Rollback module từ backup `.refactor-backup-3.1-*/`.
2. Chạy lại bằng **Python script** (`fix-annotations.py`).

**Danh sách 19 Handler cần thêm annotation:**

Write handlers (`@Transactional`):
- `StartProcessInstanceHandler`
- `SuspendProcessInstanceHandler`
- `ResumeProcessInstanceHandler`
- `TerminateProcessInstanceHandler`
- `BulkTerminateProcessInstancesHandler`
- `UpdateProcessInstanceVariableHandler`
- `MoveProcessInstanceTokenHandler`
- `SyncProcessInstanceRecordHandler`
- `SyncProcessInstanceElementRecordHandler`
- `SyncProcessInstanceVariableRecordHandler`

Read handlers (`@Transactional(readOnly = true)`):
- `ListProcessInstancesHandler`
- `GetProcessInstanceByIdHandler`
- `GetProcessInstanceDetailHandler`
- `GetProcessInstanceSummaryHandler`
- `GetProcessInstanceHistoryHandler`
- `GetProcessInstanceTimelineHandler`
- `StreamProcessInstanceBpmnHandler`
- `PreviewBulkTerminateProcessInstancesHandler`
- `ListBpmnTargetElementsHandler`

**File cần xóa:**
- `infrastructure/transaction/Transactional*UseCase.java` (14 file)
- `wiring/ProcessInstanceTransactionConfig.java` (conflict bean với @Service)

**File cần sửa để bỏ bean cũ:**
- `wiring/ProcessInstanceTimelineConfig.java` — bỏ `@Bean GetProcessInstanceTimelineUseCase`
- `wiring/ProcessInstanceZeebeExportConfig.java` — bỏ 3 `@Bean Sync*UseCase`

---

## 6. Playbook — Cách thực hiện bước 3.1 cho 1 module

**Input:** Tên module (VD `processinstance`).
**Output:** Tất cả Handler có `@Service` + `@Transactional`, các `Transactional*` file đã xóa, các Wiring config liên quan đã sửa.

### Bước A — Chuẩn bị

1. Liệt kê toàn bộ `*Transactional*UseCase.java` trong `infrastructure/transaction/`.
2. Liệt kê toàn bộ Handler trong `application/usecase/`.
3. Phân loại mỗi Handler là **write** hay **read** dựa trên tên (start/suspend/resume/terminate/update/create/delete/move/sync = write; list/get/lookup/preview/history/stream = read).
4. Xác định Wiring config nào chứa `@Bean` khai báo các use case đó (thường là `*TransactionConfig.java`).

### Bước B — Backup

```bash
BACKUP=".refactor-backup-3.1-<module>-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$BACKUP"
cp -r "src/main/java/com/workflowplatform/core/<module>" "$BACKUP/"
```

### Bước C — Chạy Python script

Dùng script Python (mẫu ở mục 7), **KHÔNG dùng perl/sed**.

### Bước D — Xóa và sửa file phụ trợ

1. Xóa 14 file `Transactional*.java`.
2. Xóa `*TransactionConfig.java` (nếu chỉ chứa `@Bean` cho use case).
3. Sửa các Config khác nếu chúng cũng khai báo `@Bean` cho use case (VD `*TimelineConfig`, `*ZeebeExportConfig`).

### Bước E — Verify

```bash
# 1. Không còn file Transactional
find src/main/java/com/workflowplatform/core/<module> -name 'Transactional*'

# 2. Mọi Handler có @Service
grep -L "@Service" src/main/java/com/workflowplatform/core/<module>/application/usecase/*Handler.java
# Kỳ vọng: rỗng

# 3. Compile
mvn -q -DskipTests compile

# 4. Test module
mvn test -Dtest='*<Module>*'
```

### Bước F — Commit

```bash
git add -A
git commit -m "refactor(<module>): merge transactional decorator into handler (step 3.1)"
```

**Nếu fail bước E:**
```bash
rm -rf src/main/java/com/workflowplatform/core/<module>
cp -r "$BACKUP/<module>" src/main/java/com/workflowplatform/core/
```

---

## 7. Python script mẫu (dùng lại được cho mọi module)

Lưu file `tools/refactor_3_1.py`:

```python
#!/usr/bin/env python3
"""
Refactor bước 3.1 cho 1 module:
  - Thêm @Service + @Transactional vào Handler
  - Xử lý CRLF an toàn (Windows compatible)
  - Idempotent: chạy lại không hỏng file

Cách dùng:
  python tools/refactor_3_1.py <module_name> \
      --write Hand1,Hand2,... \
      --read Hand3,Hand4,...
"""
import argparse
import sys
from pathlib import Path

SERVICE_IMPORT = "import org.springframework.stereotype.Service;"
TX_IMPORT = "import org.springframework.transaction.annotation.Transactional;"


def process_file(path: Path, annotation: str) -> bool:
    if not path.exists():
        print(f"  ⚠ không tồn tại: {path.name}")
        return False

    raw = path.read_bytes()
    has_crlf = b"\r\n" in raw
    text = raw.decode("utf-8").replace("\r\n", "\n")

    pkg_line = next(
        (l for l in text.splitlines() if l.startswith("package ")),
        None,
    )
    if not pkg_line:
        print(f"  ❌ {path.name}: không có package declaration")
        return False

    # 1. Import
    if SERVICE_IMPORT not in text:
        text = text.replace(
            pkg_line,
            f"{pkg_line}\n\n{SERVICE_IMPORT}\n{TX_IMPORT}",
            1,
        )

    # 2. Annotation trước class declaration
    class_name = path.stem
    marker = f"public final class {class_name}"
    idx = text.find(marker)
    if idx < 0:
        print(f"  ❌ {path.name}: không tìm thấy class declaration")
        return False

    if "@Service" in text[max(0, idx - 100):idx]:
        print(f"  ✓ {path.name}: đã có annotation, skip")
        return True

    text = text[:idx] + f"@Service\n{annotation}\n" + text[idx:]

    # 3. Ghi lại, giữ line endings gốc
    if has_crlf:
        text = text.replace("\n", "\r\n")
    path.write_bytes(text.encode("utf-8"))
    print(f"  ✓ {path.name}")
    return True


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("module")
    parser.add_argument("--write", default="", help="Comma-separated class names")
    parser.add_argument("--read", default="", help="Comma-separated class names")
    args = parser.parse_args()

    base = Path(
        f"src/main/java/com/workflowplatform/core/{args.module}"
        "/application/usecase"
    )

    ok = True
    print(f"\n📝 @Transactional (write) — module {args.module}")
    for name in filter(None, args.write.split(",")):
        ok &= process_file(base / f"{name.strip()}.java", "@Transactional")

    print(f"\n📖 @Transactional(readOnly = true) — module {args.module}")
    for name in filter(None, args.read.split(",")):
        ok &= process_file(
            base / f"{name.strip()}.java",
            "@Transactional(readOnly = true)",
        )

    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
```

**Chạy cho `processinstance`:**
```bash
python tools/refactor_3_1.py processinstance \
  --write StartProcessInstanceHandler,SuspendProcessInstanceHandler,ResumeProcessInstanceHandler,TerminateProcessInstanceHandler,BulkTerminateProcessInstancesHandler,UpdateProcessInstanceVariableHandler,MoveProcessInstanceTokenHandler,SyncProcessInstanceRecordHandler,SyncProcessInstanceElementRecordHandler,SyncProcessInstanceVariableRecordHandler \
  --read ListProcessInstancesHandler,GetProcessInstanceByIdHandler,GetProcessInstanceDetailHandler,GetProcessInstanceSummaryHandler,GetProcessInstanceHistoryHandler,GetProcessInstanceTimelineHandler,StreamProcessInstanceBpmnHandler,PreviewBulkTerminateProcessInstancesHandler,ListBpmnTargetElementsHandler
```

---

## 8. Checklist verify sau bước 3.1

- [ ] Không còn file `Transactional*UseCase.java` trong module.
- [ ] Mọi `*Handler.java` có `@Service` và `@Transactional` (hoặc `@Transactional(readOnly = true)`).
- [ ] Import `org.springframework.stereotype.Service` và `org.springframework.transaction.annotation.Transactional` có đủ (mỗi cái 1 lần mỗi file).
- [ ] `*TransactionConfig.java` đã xóa hoặc không còn `@Bean` cho use case.
- [ ] Các Config phụ (`*TimelineConfig`, `*ZeebeExportConfig`...) đã bỏ `@Bean` trùng.
- [ ] `mvn -q -DskipTests compile` PASS.
- [ ] Test module PASS.
- [ ] Không còn bean conflict lúc startup (`NoUniqueBeanDefinitionException`).

---

## 9. Câu hỏi AI cần hỏi user trước khi làm module mới

1. **Module nào tiếp theo?** (Mặc định: theo thứ tự trong progress tracker từ trên xuống.)
2. **Có module nào có logic đặc biệt** (bean conditional, factory, cross-module) mà AI cần biết không?
3. **Có muốn làm luôn bước 3.2 + 3.3 trong cùng phiên** không, hay làm từng bước một để review kỹ?

---

## 10. Ví dụ before/after đầy đủ cho 1 use case

### Trước

**`infrastructure/transaction/TransactionalGetProcessInstanceDetailUseCase.java`:**
```java
package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGetProcessInstanceDetailUseCase
    implements GetProcessInstanceDetailUseCase {

  private final GetProcessInstanceDetailUseCase delegate;

  public TransactionalGetProcessInstanceDetailUseCase(GetProcessInstanceDetailUseCase delegate) {
    this.delegate = Objects.requireNonNull(delegate, "delegate");
  }

  @Override
  @Transactional(readOnly = true)
  public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery query) {
    return delegate.execute(Objects.requireNonNull(query, "query"));
  }
}
```

**`application/usecase/GetProcessInstanceDetailHandler.java`:**
```java
package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;

public final class GetProcessInstanceDetailHandler implements GetProcessInstanceDetailUseCase {
    private final ProcessInstanceQueryPort query;
    public GetProcessInstanceDetailHandler(ProcessInstanceQueryPort query) { this.query=query; }
    public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery input) { return query.detail(input); }
}
```

### Sau

**XÓA** `TransactionalGetProcessInstanceDetailUseCase.java`.

**`application/usecase/GetProcessInstanceDetailHandler.java`:**
```java
package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public final class GetProcessInstanceDetailHandler implements GetProcessInstanceDetailUseCase {
    private final ProcessInstanceQueryPort query;
    public GetProcessInstanceDetailHandler(ProcessInstanceQueryPort query) { this.query=query; }
    public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery input) { return query.detail(input); }
}
```

**`ProcessInstanceTransactionConfig.java`** — bỏ `@Bean` khai báo use case này. (Trong module `processinstance` thì xóa hẳn file vì tất cả use case đều chuyển sang `@Service`.)

---

## 11. Notes cho AI

- Khi user paste repomix, **đọc file REFACTOR_SKILL.md này trước tiên**.
- Đối chiếu progress tracker với trạng thái code trong repomix.
- Nếu phát hiện code khác với những gì file này mô tả (VD user đã refactor thêm 1 module), **hỏi user** trước khi giả định.
- Khi sinh script edit Java files: **luôn dùng Python**, không dùng `perl`/`sed` (đã gây bug CRLF trên Windows).
- Khi chuyển `Transactional*UseCase` → `@Service`, **luôn nhắc user xóa `@Bean` khai báo cũ** để tránh bean conflict.
- Khi xóa Response trùng View, **kiểm tra field name khác nhau** giữa View và Response — nếu khác, đề xuất đổi View cho khớp Response để giữ API stable.

---

## 12. Reference — Key commands

```bash
# Compile
mvn -q -DskipTests compile

# Test 1 module
mvn test -Dtest='*<Module>*'

# Tìm file Transactional còn sót
find src -name 'Transactional*UseCase.java'

# Tìm Handler thiếu @Service
grep -L '@Service' src/main/java/**/application/usecase/*Handler.java

# Check line endings (Windows)
file src/main/java/com/workflowplatform/core/<module>/**/*.java | grep CRLF
```

---

## 13. Version log

| Ngày | Cập nhật |
|---|---|
| 2026-10-08 | Tạo file. Bắt đầu refactor module `processinstance` bước 3.1. Gặp lỗi CRLF với bash+perl, chuyển sang Python script. |