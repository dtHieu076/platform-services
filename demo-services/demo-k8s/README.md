# Demo K8s — Workflow Platform Services

Chạy 5 service demo (payment, fraud, inventory, shipping, notification)
trên k3d + ArgoCD + Nginx Ingress.

## Phần A — Làm tay 1 lần (terminal)

```bash
#!/usr/bin/env bash
set -euo pipefail

# 1. Cài k3d (nếu chưa có)
curl -s https://raw.githubusercontent.com/k3d-io/k3d/main/install.sh | bash

# Xóa cluster cũ (nếu cần)
k3d cluster delete demo || true

# 2. Tạo cluster (tắt Traefik mặc định, mở port 80)
k3d cluster create demo \
  --port "80:80@loadbalancer" \
  --port "443:443@loadbalancer" \
  --port "30080:30080@loadbalancer" \
  --k3s-arg "--disable=traefik@server:0" \
  --agents 1

# 3. Verify port đã map
docker ps --filter "name=k3d"
# Phải thấy: 0.0.0.0:30080->30080/tcp

# 4. Cài ArgoCD
kubectl create namespace argocd
kubectl apply -n argocd --server-side --force-conflicts \
  -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
kubectl -n argocd wait --for=condition=available --timeout=300s deployment/argocd-server
kubectl apply -f ./demo-k8s/1-infrastructure/argocd/install.yaml

# 4.1. Kiểm tra ArgoCD
kubectl -n argocd get svc argocd-server-nodeport
kubectl -n argocd get pods

# 5. Lấy password admin
kubectl -n argocd get secret argocd-initial-admin-secret \
  -o jsonpath="{.data.password}" | base64 -d && echo
```

## Ghi chú

- Port `30080` dùng để truy cập ArgoCD UI qua NodePort.
- Password in ra ở bước 5 dùng để đăng nhập với user `admin`.

Mở UI: **http://localhost:30080** — user `admin`, password lấy ở bước 5.

## Phần B — Làm trên giao diện ArgoCD

### Chuẩn bị trước

1. **Push thư mục `gitops/apps/` lên Git repo của bạn** (public cho dễ).
2. **Find & replace trong `gitops/apps/`**:
   - `<DOCKERHUB_USER>` → username Docker Hub của bạn.

> **Không cần `HOST_IP` nữa.** Các pod sẽ gọi Workflow Platform qua
> `http://host.docker.internal:8080`, được Docker Desktop resolve tự động.

### Yêu cầu bắt buộc

#### 1. Cluster k3d phải được tạo với `--host` để node container biết `host.docker.internal`

Nếu bạn đã tạo cluster bằng lệnh cũ (không có `--host`), xóa và tạo lại:

```powershell
k3d cluster delete demo
k3d cluster create demo `
  --port "80:80@loadbalancer" `
  --port "443:443@loadbalancer" `
  --k3s-arg "--disable=traefik@server:0" `
  --agents 1
```

### Tạo Application #1 — Nginx Ingress (nguồn Helm)

Trong UI ArgoCD (`http://localhost:30080`) → bấm **+ NEW APP** (góc trên trái).

> ⚠️ **QUAN TRỌNG**: Ở tất cả các ô nhập liệu bên dưới, **gõ tay** nội dung,
> **KHÔNG copy-paste từ chat / Markdown**. Copy-paste có thể mang theo
> ký tự vô hình (zero-width space `\u200b`) làm Helm báo lỗi
> `release name check failed` dù nhìn bằng mắt thấy tên bình thường.

---

#### 1. Phần GENERAL

| Field              | Giá trị           | Ghi chú                             |
| ------------------ | ------------------- | ------------------------------------ |
| Application Name   | `ingress-nginx`   | Gõ tay, đúng 13 ký tự           |
| Project Name       | `default`         | Chọn từ dropdown                   |
| SYNC POLICY        | **Automatic** | Đổi từ`Manual` → `Automatic` |
| └ PRUNE RESOURCES | ✅ Tick             | Tự xóa resource thừa              |
| └ SELF HEAL       | ✅ Tick             | Tự sửa khi bị đổi tay           |

---

#### 2. Phần SYNC OPTIONS

Chỉ tick **đúng 2 ô** sau, các ô còn lại để trống:

- ✅ **SERVER-SIDE APPLY** — tránh lỗi `CRD too long`
- ✅ **AUTO-CREATE NAMESPACE** — tự tạo namespace nếu chưa có

Các ô KHÁC để trống:

- ⬜ SKIP SCHEMA VALIDATION
- ⬜ APPLY OUT OF SYNC ONLY
- ⬜ RESPECT IGNORE DIFFERENCES
- ⬜ PRUNE LAST
- ⬜ SET DELETION FINALIZER

**PRUNE PROPAGATION POLICY**: giữ mặc định `foreground`.

---

#### 3. Phần SOURCE

⚠️ **Bắt buộc đổi dropdown từ `GIT` → `HELM`** (nằm bên phải ô Repository URL).

Sau khi đổi sang HELM, form sẽ hiện thêm 2 field:

| Field             | Giá trị                                      | Ghi chú                                 |
| ----------------- | ---------------------------------------------- | ---------------------------------------- |
| Repository URL    | `https://kubernetes.github.io/ingress-nginx` |                                          |
| **Type**    | **HELM**                                 | ⬅️ Đổi từ GIT                       |
| **Chart**   | `ingress-nginx`                              | Gõ tay                                  |
| **Version** | `4.11.2`                                     | Gõ tay,**KHÔNG** để `4.11.x` |
| Path              | *(để trống)*                              |                                          |

> **Lỗi thường gặp**: để `4.11.x` (dạng wildcard) → ArgoCD báo
> `chart version not found`. Phải điền version cụ thể như `4.11.2`.

---

#### 4. Phần DESTINATION

| Field       | Giá trị                          |
| ----------- | ---------------------------------- |
| Cluster URL | `https://kubernetes.default.svc` |
| Namespace   | `ingress-nginx`                  |

---

#### 5. Bấm CREATE

Bấm nút **CREATE** (góc trên trái form).

Sau khi tạo xong, bạn sẽ thấy app `ingress-nginx` xuất hiện trên dashboard,
trạng thái ban đầu là **Missing** hoặc **OutOfSync** — bình thường, chưa sync.

---

#### 6. Sync Application

1. Click vào app `ingress-nginx` vừa tạo.
2. Bấm nút **SYNC** (trên thanh công cụ).
3. Trong dialog hiện ra, bấm **SYNCHRONIZE** (giữ nguyên các option mặc định).

ArgoCD sẽ bắt đầu deploy ingress-nginx vào cluster.

---

#### 7. Kiểm tra kết quả

Đợi ~1–2 phút, sau đó chạy trên PowerShell:

#### Xem trạng thái app trên ArgoCD

kubectl -n argocd get applications

#### Xem pod ingress-nginx có chạy chưa

kubectl -n ingress-nginx get pods

### Tạo Application #2 — Demo Apps (nguồn Git)

#### ⚠️ Điều kiện tiên quyết — Phải làm trước

**1. Push thư mục `gitops/apps/` lên GitHub**

ArgoCD không đọc được file từ ổ đĩa local — chỉ lấy manifest từ Git repo.
Kiểm tra đã push chưa:

```powershell
cd C:\Users\Public\DAIHOC\platform-services
git ls-files | Select-String "gitops/apps"
```

Phải thấy danh sách file: `namespace.yaml`, `ingress.yaml`, `payment-k8s/deployment.yaml`, ...

Nếu chưa push:

```powershell
git add demo-services/demo-k8s/
git commit -m "add demo-k8s manifests"
git push
```

**2. Đảm bảo repo truy cập được từ ArgoCD**

Mở browser vào `https://github.com/<YOUR_USER>/<YOUR_REPO>`:

- Nếu vào được **không cần login** → repo **Public** → OK, bỏ qua bước này.
- Nếu bị yêu cầu login → repo **Private**. Chọn 1 trong 2:
  - **Cách nhanh**: chuyển repo sang Public (`Settings → Danger Zone → Change visibility`).
  - **Cách chuẩn**: tạo GitHub PAT (scope `repo`) và thêm vào ArgoCD:
    - Vào `Settings → Repositories → Connect Repo`.
    - Connection method: `HTTPS`, Type: `Git`, Project: `default`.
    - Repository URL: `https://github.com/<YOUR_USER>/<YOUR_REPO>`.
    - Username: `x-access-token`, Password: `<PAT>`.
    - Bấm **Connect** để test kết nối.

**3. Xác định Path chính xác trong repo**

Path phải khớp **chính xác** cấu trúc thư mục thật trong repo. Cách tìm:

1. Vào `https://github.com/<YOUR_USER>/<YOUR_REPO>`.
2. Click dần vào các thư mục đến khi thấy được `namespace.yaml`, `ingress.yaml`, `payment-k8s/`...
3. Nhìn URL trên thanh địa chỉ:
   ```
   https://github.com/<USER>/<REPO>/tree/<branch>/<PATH>
                                                 ↑
                                          đây là Path cần điền
   ```

   Ví dụ:- URL: `.../tree/main/demo-services/demo-k8s/gitops/apps` → Path = `demo-services/demo-k8s/gitops/apps`
   - URL: `.../tree/main/demo-k8s/gitops/apps` → Path = `demo-k8s/gitops/apps`
   - URL: `.../tree/main/gitops/apps` → Path = `gitops/apps`

---

#### Tạo Application

Trong ArgoCD UI (`http://localhost:30080`) → bấm **+ NEW APP** (góc trên trái).

> ⚠️ **QUAN TRỌNG**: Ở tất cả các ô nhập liệu bên dưới, **gõ tay**, **KHÔNG copy-paste** từ chat / Markdown. Copy-paste có thể mang theo ký tự vô hình (zero-width space `\u200b`) làm Helm / K8s báo lỗi `release name check failed` dù nhìn bằng mắt thấy tên bình thường.

##### 1. Phần GENERAL

| Field              | Giá trị           | Ghi chú                                   |
| ------------------ | ------------------- | ------------------------------------------ |
| Application Name   | `demo-apps`       | Gõ tay, đúng 9 ký tự                  |
| Project Name       | `default`         | Chọn từ dropdown                         |
| SYNC POLICY        | **Automatic** | Đổi từ`Manual` → `Automatic`       |
| └ PRUNE RESOURCES | ✅ Tick             | Tự xóa resource thừa khi xóa khỏi Git |
| └ SELF HEAL       | ✅ Tick             | Tự sửa khi resource bị sửa tay         |

##### 2. Phần SYNC OPTIONS

Chỉ tick **đúng 2 ô** sau:

- ✅ **SERVER-SIDE APPLY** — tránh lỗi `CRD too long`
- ✅ **AUTO-CREATE NAMESPACE** — tự tạo namespace `demo` nếu chưa có

Các ô còn lại để trống:

- ⬜ SKIP SCHEMA VALIDATION
- ⬜ APPLY OUT OF SYNC ONLY
- ⬜ RESPECT IGNORE DIFFERENCES
- ⬜ PRUNE LAST
- ⬜ SET DELETION FINALIZER

**PRUNE PROPAGATION POLICY**: giữ mặc định `foreground`.

##### 3. Phần SOURCE

⚠️ Lần này để dropdown là **`GIT`** (KHÁC với app `ingress-nginx` — app đó dùng HELM).

| Field          | Giá trị                                      | Ghi chú                                               |
| -------------- | ---------------------------------------------- | ------------------------------------------------------ |
| Repository URL | `https://github.com/<YOUR_USER>/<YOUR_REPO>` | URL**repo gốc**, KHÔNG phải URL thư mục con |
| **Type** | **GIT**                                  | Giữ nguyên, KHÔNG đổi sang HELM                   |
| Revision       | `HEAD` (hoặc `main`)                      | Tùy branch chính của bạn                           |
| **Path** | `demo-services/demo-k8s/gitops/apps`         | Đường dẫn lấy ở bước 3 phía trên             |

> **Ví dụ URL sai** (KHÔNG dùng):
> `https://github.com/dtHieu076/platform-services/demo-services/demo-k8s`
>
> ArgoCD chỉ nhận URL repo gốc (`https://github.com/<USER>/<REPO>`), còn đường dẫn thư mục con khai báo riêng ở ô **Path**.

##### 4. Phần DESTINATION

| Field       | Giá trị                          |
| ----------- | ---------------------------------- |
| Cluster URL | `https://kubernetes.default.svc` |
| Namespace   | `demo`                           |

> ⚠️ Namespace phải là **`demo`** — đây là namespace mà 5 service Java chạy trong đó. KHÔNG phải `default`, KHÔNG phải `demo-apps`.

##### 5. Bấm CREATE

Bấm nút **CREATE** (góc trên trái form).

Sau khi tạo thành công, app `demo-apps` xuất hiện trên dashboard với trạng thái
`Missing` hoặc `OutOfSync` — bình thường, chưa sync.

---

#### Sync Application

1. Click vào app `demo-apps`.
2. Bấm nút **SYNC** trên thanh công cụ.
3. Trong dialog hiện ra, bấm **SYNCHRONIZE** (giữ nguyên option mặc định).

ArgoCD sẽ:

1. Clone repo GitHub.
2. Đọc tất cả manifest trong Path đã khai báo.
3. Apply lên cluster → tạo namespace `demo` + 5 Deployment + 5 Service + 1 Ingress.

---

#### Kiểm tra kết quả

Đợi ~1–3 phút (pod Java cần thời gian khởi động), chạy:

```powershell
# 1. Trạng thái app trên ArgoCD
kubectl -n argocd get applications

# 2. Pod Java trong namespace demo
kubectl -n demo get pods

# 3. Service
kubectl -n demo get svc

# 4. Ingress
kubectl -n demo get ingress
```

**Kết quả mong đợi:**

```
# applications
NAME            SYNC STATUS   HEALTH STATUS
demo-apps       Synced        Healthy
ingress-nginx   Synced        Healthy

# pods -n demo
NAME                                     READY   STATUS    RESTARTS   AGE
payment-deployment-xxxxxxxxx-xxxxx       1/1     Running   0          1m
fraud-deployment-xxxxxxxxx-xxxxx         1/1     Running   0          1m
inventory-deployment-xxxxxxxxx-xxxxx     1/1     Running   0          1m
shipping-deployment-xxxxxxxxx-xxxxx      1/1     Running   0          1m
notification-deployment-xxxxxxxxx-xxxxx  1/1     Running   0          1m
```

Khi cả 5 pod đều `Running` → deploy thành công.

---

#### ⚠️ Lỗi thường gặp

| Lỗi                                              | Nguyên nhân                                     | Cách sửa                                                       |
| ------------------------------------------------- | ------------------------------------------------- | ---------------------------------------------------------------- |
| `authentication required: Repository not found` | Repo Private + chưa cấu hình credentials       | Chuyển repo sang Public, hoặc thêm GitHub PAT vào ArgoCD     |
| `app path does not exist`                       | Path trong Source sai                             | Mở GitHub, click đến thư mục YAML, copy path từ URL        |
| `release name check failed` với `\u200b`     | Copy-paste tên app có ký tự vô hình         | Xóa sạch,**gõ tay** `demo-apps`                       |
| Pod`ImagePullBackOff`                           | Image chưa push lên Docker Hub / sai tên image | `docker push <user>/<service>:1.0.0`                           |
| Pod`CrashLoopBackOff`                           | App Java lỗi khởi động                        | `kubectl -n demo logs <pod-name>`                              |
| Pod chạy nhưng không gọi được platform     | Platform chưa listen`0.0.0.0:8080`             | `netstat -ano \| findstr :8080` — phải thấy `0.0.0.0:8080` |

## Phần C — Test

Thêm vào file hosts:

```
127.0.0.1 api.localhost
```

```bash
curl -X POST http://api.localhost/fraud/api/orders \
  -H "Content-Type: application/json" \
  -d '{"amount":500000,"customerId":"C1","customerEmail":"c@e.com","items":[{"sku":"SKU-A","qty":1}]}'
```

Xem log pod:

```bash
kubectl -n demo logs -f deploy/fraud-deployment
```
