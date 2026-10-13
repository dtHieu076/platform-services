# Demo K8s — Workflow Platform Services

Chạy 5 service demo (payment, fraud, inventory, shipping, notification)
trên k3d + ArgoCD + Nginx Ingress.

## Phần A — Làm tay 1 lần (terminal)

```bash
# 1. Cài k3d (nếu chưa có)
curl -s https://raw.githubusercontent.com/k3d-io/k3d/main/install.sh | bash

# 2. Tạo cluster (tắt Traefik mặc định, mở port 80)
k3d cluster create demo \
  --port "80:80@loadbalancer" \
  --port "443:443@loadbalancer" \
  --k3s-arg "--disable=traefik@server:0" \
  --agents 1

# 3. Cài ArgoCD
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
kubectl apply -f 1-infrastructure/argocd/install.yaml

# 4. Đợi ArgoCD ready
kubectl -n argocd wait --for=condition=available --timeout=300s deployment/argocd-server

# 5. Lấy password admin
kubectl -n argocd get secret argocd-initial-admin-secret \
  -o jsonpath="{.data.password}" | base64 -d && echo
```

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

Trong UI → **+ NEW APP**:

- Name: `ingress-nginx`
- Project: `default`
- Sync policy: `Automatic`, `Prune`, `Self Heal`
- Source:
  - Repo URL: `https://kubernetes.github.io/ingress-nginx`
  - Chart: `ingress-nginx`
  - Version: `4.11.x`
- Destination:
  - Cluster: `https://kubernetes.default.svc`
  - Namespace: `ingress-nginx` (bật `CreateNamespace`)

Bấm **Create** → **Sync** → **Synchronize**.

### Tạo Application #2 — Demo Apps (nguồn Git)

Trong UI → **+ NEW APP**:

- Name: `demo-apps`
- Project: `default`
- Sync policy: `Automatic`, `Prune`, `Self Heal`
- Source:
  - Repo URL: `https://github.com/<YOUR_GITHUB_USER>/<YOUR_REPO>.git`
  - Revision: `main`
  - Path: `demo-k8s/gitops/apps`
- Destination:
  - Cluster: `https://kubernetes.default.svc`
  - Namespace: `demo`
- Bật `CreateNamespace=true` trong Sync Options.

Bấm **Create** → **Sync** → **Synchronize**.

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
