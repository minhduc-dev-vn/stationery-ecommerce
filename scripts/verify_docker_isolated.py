"""
Script kiểm thử Docker Compose cô lập tái sử dụng cho dự án Góc Bút.

Chức năng:
1. Xác minh cấu hình `compose.t03.yml` và `compose.stationery.yml` (`docker compose config --quiet`),
   không in secret.
2. Dựng stack cô lập từ đúng `backend/Dockerfile`, `frontend/Dockerfile` và `db/t03/*.sql` trên
   project riêng (`stationery-e2e-docker-verify`), cổng riêng (3335/18099/15185), volume riêng
   và bản sao thư mục ảnh tạm (không tác động tới stack/volume/ảnh T01 và T03 chính).
3. Kiểm tra API công khai (4 danh mục, 3 thương hiệu, 12 sản phẩm), ảnh WebP trả HTTP 200 và
   frontend trả HTTP 200.
4. Kiểm tra độ bền dữ liệu qua `docker compose stop` -> `start`.
5. Dọn sạch container, volume, image tạm và thư mục tạm trong khối `finally`.

Cách chạy (từ thư mục gốc repository, yêu cầu Docker đang chạy):
    python scripts/verify_docker_isolated.py
"""

from __future__ import annotations

import json
import os
import secrets
import shutil
import subprocess
import tempfile
import time
import urllib.request
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
PROJECT = "stationery-e2e-docker-verify"
MYSQL_PORT = 3335
BACKEND_PORT = 18099
FRONTEND_PORT = 15185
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


def main() -> int:
    tmp_dir = Path(tempfile.mkdtemp(prefix="gocbut-docker-verify-"))
    isolated_uploads = tmp_dir / "uploads"
    shutil.copytree(REPO_ROOT / "uploads" / "products", isolated_uploads / "products")

    compose_file = tmp_dir / "compose.isolated-verify.yml"
    db_pass = f"DockPass-{secrets.token_hex(10)}!"
    root_pass = f"DockRoot-{secrets.token_hex(10)}!"
    jwt_secret = f"gocbut-docker-verify-jwt-{secrets.token_hex(24)}"

    try:
        env_check = os.environ.copy()
        env_check.update(
            {
                "T03_MYSQL_ROOT_PASSWORD": root_pass,
                "T03_MYSQL_PASSWORD": db_pass,
                "JWT_SECRET": jwt_secret,
            }
        )
        subprocess.run(
            ["docker", "compose", "-f", str(REPO_ROOT / "compose.t03.yml"), "config", "--quiet"],
            env=env_check,
            check=True,
            capture_output=True,
        )
        subprocess.run(
            [
                "docker",
                "compose",
                "-f",
                str(REPO_ROOT / "compose.stationery.yml"),
                "config",
                "--quiet",
            ],
            env=env_check,
            check=True,
            capture_output=True,
        )
        print("[PASS 1/5] compose.t03.yml & compose.stationery.yml config --quiet valid")

        compose_yaml = f"""
services:
  mysql-iso:
    image: mysql:8.0
    command: --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
    environment:
      MYSQL_ROOT_PASSWORD: "{root_pass}"
      MYSQL_DATABASE: stationery_dev
      MYSQL_USER: stationery_iso
      MYSQL_PASSWORD: "{db_pass}"
    ports:
      - "127.0.0.1:{MYSQL_PORT}:3306"
    volumes:
      - iso_mysql_data:/var/lib/mysql
      - "{(REPO_ROOT / 'db' / 't03' / '01-schema.sql').as_posix()}:/docker-entrypoint-initdb.d/01-schema.sql:ro"
      - "{(REPO_ROOT / 'db' / 't03' / '02-seed.sql').as_posix()}:/docker-entrypoint-initdb.d/02-seed.sql:ro"
    healthcheck:
      test: ["CMD-SHELL", "mysqladmin ping -h 127.0.0.1 -uroot -p$$MYSQL_ROOT_PASSWORD --silent"]
      interval: 3s
      timeout: 3s
      retries: 30

  backend-iso:
    build:
      context: "{(REPO_ROOT / 'backend').as_posix()}"
    ports:
      - "127.0.0.1:{BACKEND_PORT}:8081"
    environment:
      SPRING_PROFILES_ACTIVE: stationery
      SERVER_PORT: 8081
      UPLOAD_DIR: /app/uploads
      DATASOURCE_URL: jdbc:mysql://mysql-iso:3306/stationery_dev?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
      DATASOURCE_USERNAME: stationery_iso
      DATASOURCE_PASSWORD: "{db_pass}"
      FRONTEND_URL: http://localhost:{FRONTEND_PORT}
      CORS_ALLOWED_ORIGINS: http://localhost:{FRONTEND_PORT},http://127.0.0.1:{FRONTEND_PORT}
      BACKEND_URL: http://localhost:{BACKEND_PORT}
      MOMO_IPN_URL: http://localhost:{BACKEND_PORT}/api/payment/momo/ipn
      MOMO_REDIRECT_URL: http://localhost:{BACKEND_PORT}/api/payment/momo/redirect
      JWT_SECRET: "{jwt_secret}"
    volumes:
      - "{isolated_uploads.as_posix()}:/app/uploads"
    depends_on:
      mysql-iso:
        condition: service_healthy

  frontend-iso:
    build:
      context: "{(REPO_ROOT / 'frontend').as_posix()}"
      args:
        VITE_BACKEND_URL: http://localhost:{BACKEND_PORT}
    ports:
      - "127.0.0.1:{FRONTEND_PORT}:5173"
    depends_on:
      - backend-iso

volumes:
  iso_mysql_data:
"""
        compose_file.write_text(compose_yaml, encoding="utf-8")

        print("[2/5] Building & starting isolated Docker Compose stack...")
        subprocess.run(
            ["docker", "compose", "-p", PROJECT, "-f", str(compose_file), "up", "-d", "--build"],
            check=True,
        )

        for _ in range(90):
            try:
                st_b, _ = http_get(f"http://127.0.0.1:{BACKEND_PORT}/api/brand/all")
                st_f, _ = http_get(f"http://127.0.0.1:{FRONTEND_PORT}/")
                if st_b == 200 and st_f == 200:
                    break
            except Exception:
                pass
            time.sleep(1.0)
        else:
            raise RuntimeError("Isolated Docker stack did not become ready in time")

        st, cats_raw = http_get(f"http://127.0.0.1:{BACKEND_PORT}/api/category/active")
        cats_json = json.loads(cats_raw.decode("utf-8"))
        cats = (
            cats_json["categories"]
            if isinstance(cats_json, dict) and "categories" in cats_json
            else cats_json
        )
        st2, brands_raw = http_get(f"http://127.0.0.1:{BACKEND_PORT}/api/brand/all")
        brands_json = json.loads(brands_raw.decode("utf-8"))
        brands = (
            brands_json["brands"]
            if isinstance(brands_json, dict) and "brands" in brands_json
            else brands_json
        )
        st3, prods_raw = http_get(f"http://127.0.0.1:{BACKEND_PORT}/api/product/active")
        prods = json.loads(prods_raw.decode("utf-8"))["products"]
        assert st == 200 and len(cats) == 4
        assert st2 == 200 and len(brands) == 3
        assert st3 == 200 and len(prods) == 12

        first_img_path = prods[0]["images"][0]["image"]
        st_img, img_bytes = http_get(f"http://127.0.0.1:{BACKEND_PORT}{first_img_path}")
        assert st_img == 200 and len(img_bytes) > 100 and img_bytes[:4] == b"RIFF"

        st_fe, fe_html = http_get(f"http://127.0.0.1:{FRONTEND_PORT}/")
        assert st_fe == 200 and "Góc Bút" in fe_html.decode("utf-8", errors="ignore")
        print(
            f"[PASS 3/5] Isolated stack live: cats={len(cats)}, brands={len(brands)}, "
            f"products={len(prods)}, WebP={len(img_bytes)}B, frontend=200"
        )

        st_l, login = http_post_json(
            f"http://127.0.0.1:{BACKEND_PORT}/api/auth/login",
            {"email": DEMO_ADMIN_EMAIL, "password": DEMO_ADMIN_PASSWORD},
        )
        assert st_l == 200
        st_c, _ = http_post_json(
            f"http://127.0.0.1:{BACKEND_PORT}/api/brand",
            {"name": "Docker Persist Check"},
            token=login["token"],
        )
        assert st_c in (200, 201)

        subprocess.run(
            ["docker", "compose", "-p", PROJECT, "-f", str(compose_file), "stop"],
            check=True,
            capture_output=True,
        )
        subprocess.run(
            ["docker", "compose", "-p", PROJECT, "-f", str(compose_file), "start"],
            check=True,
            capture_output=True,
        )

        for _ in range(60):
            try:
                st_after, raw_after = http_get(f"http://127.0.0.1:{BACKEND_PORT}/api/brand/all")
                if st_after == 200:
                    brands_after = json.loads(raw_after.decode("utf-8"))
                    if any(b.get("name") == "Docker Persist Check" for b in brands_after):
                        break
            except Exception:
                pass
            time.sleep(1.0)
        else:
            raise AssertionError("Created brand did not persist across Docker restart!")
        print("[PASS 4/5] Docker restart persistence verified")
        return 0
    finally:
        print("[5/5] Tearing down isolated Docker project & temp files...")
        if compose_file.exists():
            subprocess.run(
                [
                    "docker",
                    "compose",
                    "-p",
                    PROJECT,
                    "-f",
                    str(compose_file),
                    "down",
                    "-v",
                    "--rmi",
                    "local",
                ],
                capture_output=True,
            )
        shutil.rmtree(tmp_dir, ignore_errors=True)


if __name__ == "__main__":
    raise SystemExit(main())
