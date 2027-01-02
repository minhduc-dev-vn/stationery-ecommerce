"""
Script kiểm thử Docker Compose cô lập tái sử dụng cho dự án Góc Bút.

Cơ chế bảo vệ bắt buộc (tái sử dụng `scripts/isolated_mysql_guard.py`):
- Project Compose duy nhất theo từng lần chạy (`stationery-e2e-docker-<hex>`), không đụng phiên
  khác hoặc stack chính (`stationery-t01`, `stationery-t03`, `stationery-backend`).
- Cổng, tên DB, tài khoản DB, mật khẩu và thư mục ảnh cô lập hoàn toàn (chặn 3307/3308 và DB chính).
- Xác minh thực tế kết nối của container backend tới ĐÚNG container MySQL cô lập bằng canary
  read-only (`verify_live_backend_isolation`) TRƯỚC mọi thao tác ghi dữ liệu.
- Kiểm tra đủ 11 bảng T03, dữ liệu seed (4 danh mục, 3 thương hiệu, 12 sản phẩm), ảnh WebP,
  frontend HTTP 200, đăng nhập tài khoản demo và độ bền dữ liệu qua `stop -> start`.
- Chỉ dọn tài nguyên của đúng project vừa tạo và xác minh cleanup thành công trước khi thoát.

Cách chạy (từ thư mục gốc repository, yêu cầu Docker đang chạy):
    python scripts/verify_docker_isolated.py
"""

from __future__ import annotations

import argparse
import json
import os
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.request
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
import isolated_mysql_guard as guard  # noqa: E402

FORBIDDEN_APP_PORTS = frozenset({8080, 8081, 5173, 5174})
DEMO_ADMIN_EMAIL = "admin@gocbut.example"
DEMO_ADMIN_PASSWORD = os.environ.get("GOCBUT_DEMO_PASSWORD", "GocBut-Demo-T03!")


def http_get(url: str, headers: dict | None = None) -> tuple[int, bytes]:
    req = urllib.request.Request(url, headers=headers or {}, method="GET")
    with urllib.request.urlopen(req, timeout=15) as r:
        return r.status, r.read()


def http_post_json(url: str, body: dict, token: str | None = None) -> tuple[int, dict]:
    headers = {"Content-Type": "application/json", "Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(
        url, data=json.dumps(body).encode("utf-8"), headers=headers, method="POST"
    )
    with urllib.request.urlopen(req, timeout=15) as r:
        return r.status, json.loads(r.read().decode("utf-8"))


def assert_project_unused(project: str) -> None:
    guard.validate_project_name(project)
    ps = subprocess.run(
        ["docker", "ps", "-a", "--filter", f"label=com.docker.compose.project={project}", "-q"],
        capture_output=True,
        text=True,
        check=True,
    )
    vols = subprocess.run(
        ["docker", "volume", "ls", "--filter", f"label=com.docker.compose.project={project}", "-q"],
        capture_output=True,
        text=True,
        check=True,
    )
    if ps.stdout.strip() or vols.stdout.strip():
        raise guard.IsolationGuardError(
            f"CHẶN: Compose project '{project}' đã tồn tại tài nguyên từ phiên khác."
        )


def verify_cleanup_complete(project: str) -> None:
    ps = subprocess.run(
        ["docker", "ps", "-a", "--filter", f"label=com.docker.compose.project={project}", "-q"],
        capture_output=True,
        text=True,
        check=True,
    )
    vols = subprocess.run(
        ["docker", "volume", "ls", "--filter", f"label=com.docker.compose.project={project}", "-q"],
        capture_output=True,
        text=True,
        check=True,
    )
    if ps.stdout.strip() or vols.stdout.strip():
        raise RuntimeError(
            f"Cleanup thất bại cho project '{project}': còn container=({ps.stdout.strip()}) "
            f"hoặc volume=({vols.stdout.strip()})"
        )


def prepare_isolated_sql(src_sql: Path, dst_sql: Path, db_name: str) -> None:
    raw = src_sql.read_text(encoding="utf-8")
    rewritten = re.sub(r"(?im)^\s*USE\s+stationery_dev\s*;", f"USE `{db_name}`;", raw)
    dst_sql.write_text(rewritten, encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify Góc Bút Docker Compose in full isolation.")
    parser.add_argument(
        "--repo-root",
        type=Path,
        default=SCRIPT_DIR.parent,
        help="Repository root directory to test (supports clean checkout verification).",
    )
    parser.add_argument("--mysql-port", type=int, default=3335)
    parser.add_argument("--backend-port", type=int, default=18099)
    parser.add_argument("--frontend-port", type=int, default=15185)
    args = parser.parse_args()

    repo_root = args.repo_root.resolve()
    if args.mysql_port in guard.FORBIDDEN_PORTS:
        raise guard.IsolationGuardError(f"CHẶN: Cổng MySQL {args.mysql_port} là cổng chính.")
    if args.backend_port in FORBIDDEN_APP_PORTS or args.frontend_port in FORBIDDEN_APP_PORTS:
        raise guard.IsolationGuardError("CHẶN: Cổng backend/frontend trùng cổng vận hành chính.")

    run_id = secrets.token_hex(4)
    cfg = guard.create_isolated_config(
        task_tag=f"docker-{run_id}",
        port=args.mysql_port,
        db_name="stationery_docker_verify",
        db_user="docker_verifier",
    )
    assert_project_unused(cfg.compose_project)

    tmp_dir = Path(tempfile.mkdtemp(prefix=f"gocbut-docker-{run_id}-"))
    isolated_uploads = tmp_dir / "uploads"
    isolated_sql_dir = tmp_dir / "sql"
    isolated_sql_dir.mkdir(parents=True, exist_ok=True)
    compose_file = tmp_dir / "compose.isolated-verify.yml"
    jwt_secret = f"gocbut-docker-verify-jwt-{secrets.token_hex(24)}"
    backend_url = f"http://127.0.0.1:{args.backend_port}"
    frontend_url = f"http://127.0.0.1:{args.frontend_port}"

    cleanup_error: Exception | None = None
    stack_started = False

    try:
        shutil.copytree(repo_root / "uploads" / "products", isolated_uploads / "products")
        prepare_isolated_sql(
            repo_root / "db" / "t03" / "01-schema.sql",
            isolated_sql_dir / "01-schema.sql",
            cfg.db_name,
        )
        prepare_isolated_sql(
            repo_root / "db" / "t03" / "02-seed.sql",
            isolated_sql_dir / "02-seed.sql",
            cfg.db_name,
        )

        # 1. Xác minh cấu hình Compose chính thức của bản bàn giao (không in secret)
        env_check = os.environ.copy()
        env_check.update(
            {
                "T03_MYSQL_ROOT_PASSWORD": cfg.root_password,
                "T03_MYSQL_PASSWORD": cfg.db_password,
                "JWT_SECRET": jwt_secret,
            }
        )
        for cf in ("compose.t03.yml", "compose.stationery.yml"):
            subprocess.run(
                ["docker", "compose", "-f", str(repo_root / cf), "config", "--quiet"],
                env=env_check,
                check=True,
                capture_output=True,
            )
        print("[PASS 1/6] compose.t03.yml & compose.stationery.yml config --quiet valid")

        # Kiểm tra preflight cấu hình DB trước khi tạo Compose cô lập
        guard.validate_backend_env(
            {
                "DATASOURCE_URL": cfg.datasource_url,
                "DATASOURCE_USERNAME": cfg.db_user,
                "DATASOURCE_PASSWORD": cfg.db_password,
                "T03_MYSQL_PORT": str(cfg.port),
            },
            compose_project=cfg.compose_project,
        )

        # Tên service `mysql-isolated` khớp quy ước `isolated_mysql_guard.py` để tái sử dụng canary
        compose_yaml = f"""
services:
  mysql-isolated:
    image: mysql:8.0
    command: ["--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci"]
    environment:
      MYSQL_ROOT_PASSWORD: "{cfg.root_password}"
      MYSQL_DATABASE: "{cfg.db_name}"
      MYSQL_USER: "{cfg.db_user}"
      MYSQL_PASSWORD: "{cfg.db_password}"
    ports:
      - "127.0.0.1:{cfg.port}:3306"
    volumes:
      - iso_mysql_data:/var/lib/mysql
      - "{(isolated_sql_dir / '01-schema.sql').as_posix()}:/docker-entrypoint-initdb.d/01-schema.sql:ro"
      - "{(isolated_sql_dir / '02-seed.sql').as_posix()}:/docker-entrypoint-initdb.d/02-seed.sql:ro"
    healthcheck:
      test: ["CMD-SHELL", "mysqladmin ping -h 127.0.0.1 -uroot -p$$MYSQL_ROOT_PASSWORD --silent"]
      interval: 3s
      timeout: 3s
      retries: 30

  backend-isolated:
    build:
      context: "{(repo_root / 'backend').as_posix()}"
    ports:
      - "127.0.0.1:{args.backend_port}:8081"
    environment:
      SPRING_PROFILES_ACTIVE: stationery
      SERVER_PORT: 8081
      UPLOAD_DIR: /app/uploads
      DATASOURCE_URL: jdbc:mysql://mysql-isolated:3306/{cfg.db_name}?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
      DATASOURCE_USERNAME: "{cfg.db_user}"
      DATASOURCE_PASSWORD: "{cfg.db_password}"
      FRONTEND_URL: http://localhost:{args.frontend_port}
      CORS_ALLOWED_ORIGINS: http://localhost:{args.frontend_port},http://127.0.0.1:{args.frontend_port}
      BACKEND_URL: http://localhost:{args.backend_port}
      MOMO_IPN_URL: http://localhost:{args.backend_port}/api/payment/momo/ipn
      MOMO_REDIRECT_URL: http://localhost:{args.backend_port}/api/payment/momo/redirect
      JWT_SECRET: "{jwt_secret}"
    volumes:
      - "{isolated_uploads.as_posix()}:/app/uploads"
    depends_on:
      mysql-isolated:
        condition: service_healthy

  frontend-isolated:
    build:
      context: "{(repo_root / 'frontend').as_posix()}"
      args:
        VITE_BACKEND_URL: http://localhost:{args.backend_port}
    ports:
      - "127.0.0.1:{args.frontend_port}:5173"
    depends_on:
      - backend-isolated

volumes:
  iso_mysql_data:
"""
        compose_file.write_text(compose_yaml, encoding="utf-8")

        print(f"[2/6] Building & starting isolated stack '{cfg.compose_project}'...")
        stack_started = True
        subprocess.run(
            [
                "docker",
                "compose",
                "-p",
                cfg.compose_project,
                "-f",
                str(compose_file),
                "up",
                "-d",
                "--build",
            ],
            check=True,
        )

        for _ in range(90):
            try:
                st_b, _ = http_get(f"{backend_url}/api/brand/all")
                st_f, _ = http_get(f"{frontend_url}/")
                if st_b == 200 and st_f == 200:
                    break
            except Exception:
                pass
            time.sleep(1.0)
        else:
            raise RuntimeError("Isolated Docker stack did not become ready in time")

        # 3. Xác minh cách ly THỰC TẾ bằng canary trước mọi thao tác ghi
        guard.verify_live_backend_isolation(cfg, backend_url)
        table_count = int(
            guard.run_isolated_sql(
                cfg,
                f"SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '{cfg.db_name}';",
            )
        )
        assert table_count == 11, f"Expected 11 tables in T03 schema, got {table_count}"
        print(
            f"[PASS 3/6] Live backend canary isolation verified (project={cfg.compose_project}, tables={table_count})"
        )

        # 4. Kiểm tra API, dữ liệu seed (4 danh mục, 3 thương hiệu, 12 sản phẩm), ảnh WebP & Frontend
        st, cats_raw = http_get(f"{backend_url}/api/category/active")
        cats_json = json.loads(cats_raw.decode("utf-8"))
        cats = (
            cats_json["categories"]
            if isinstance(cats_json, dict) and "categories" in cats_json
            else cats_json
        )
        st2, brands_raw = http_get(f"{backend_url}/api/brand/all")
        brands_json = json.loads(brands_raw.decode("utf-8"))
        brands = (
            brands_json["brands"]
            if isinstance(brands_json, dict) and "brands" in brands_json
            else brands_json
        )
        st3, prods_raw = http_get(f"{backend_url}/api/product/active")
        prods = json.loads(prods_raw.decode("utf-8"))["products"]
        assert st == 200 and len(cats) == 4
        assert st2 == 200 and len(brands) == 3
        assert st3 == 200 and len(prods) == 12

        first_img_path = prods[0]["images"][0]["image"]
        st_img, img_bytes = http_get(f"{backend_url}{first_img_path}")
        assert st_img == 200 and len(img_bytes) > 100 and img_bytes[:4] == b"RIFF"

        st_fe, fe_html = http_get(f"{frontend_url}/")
        assert st_fe == 200 and "Góc Bút" in fe_html.decode("utf-8", errors="ignore")
        print(
            f"[PASS 4/6] Seed & runtime verified: tables={table_count}, cats={len(cats)}, "
            f"brands={len(brands)}, products={len(prods)}, WebP={len(img_bytes)}B, frontend=200"
        )

        # 5. Đăng nhập demo & kiểm tra dữ liệu tồn tại qua khởi động lại (stop -> start)
        st_l, login = http_post_json(
            f"{backend_url}/api/auth/login",
            {"email": DEMO_ADMIN_EMAIL, "password": DEMO_ADMIN_PASSWORD},
        )
        assert st_l == 200 and login.get("token")
        st_c, _ = http_post_json(
            f"{backend_url}/api/brand",
            {"name": f"Docker Persist {run_id}"},
            token=login["token"],
        )
        assert st_c in (200, 201)

        subprocess.run(
            ["docker", "compose", "-p", cfg.compose_project, "-f", str(compose_file), "stop"],
            check=True,
            capture_output=True,
        )
        subprocess.run(
            ["docker", "compose", "-p", cfg.compose_project, "-f", str(compose_file), "start"],
            check=True,
            capture_output=True,
        )

        for _ in range(60):
            try:
                st_after, raw_after = http_get(f"{backend_url}/api/brand/all")
                if st_after == 200:
                    brands_after = json.loads(raw_after.decode("utf-8"))
                    if any(b.get("name") == f"Docker Persist {run_id}" for b in brands_after):
                        break
            except Exception:
                pass
            time.sleep(1.0)
        else:
            raise AssertionError("Created brand did not persist across Docker restart!")
        print("[PASS 5/6] Demo login + Docker restart persistence verified (stop -> start)")
        return 0
    finally:
        try:
            if stack_started and compose_file.exists():
                down = subprocess.run(
                    [
                        "docker",
                        "compose",
                        "-p",
                        cfg.compose_project,
                        "-f",
                        str(compose_file),
                        "down",
                        "-v",
                        "--rmi",
                        "local",
                    ],
                    capture_output=True,
                    text=True,
                )
                if down.returncode != 0:
                    raise RuntimeError(f"docker compose down failed: {down.stderr.strip()}")
                verify_cleanup_complete(cfg.compose_project)
                print(f"[PASS 6/6] Cleaned up isolated project '{cfg.compose_project}' completely")
        except Exception as exc:
            cleanup_error = exc
        finally:
            shutil.rmtree(tmp_dir, ignore_errors=True)
        if cleanup_error is not None:
            raise cleanup_error


if __name__ == "__main__":
    raise SystemExit(main())
