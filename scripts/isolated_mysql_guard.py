"""
Cơ chế bảo vệ môi trường kiểm thử MySQL 8 cô lập cho dự án Góc Bút.

Dùng chung cho các script kiểm thử có ghi dữ liệu (T06.1-FIX, T06.2, T06.3, T07-T12):
- Không bao giờ cho phép fallback về database chính (3307 / 3308, bookstore_dev / stationery_dev).
- Dùng database riêng (mặc định stationery_e2e_test), tài khoản riêng (e2e_tester) và mật khẩu ngẫu nhiên mỗi phiên.
- Kiểm tra cấu hình preflight (DATASOURCE_URL, port, DB name, user, Compose project).
- Xác minh kết nối thực tế của backend tới ĐÚNG container MySQL cô lập bằng cơ chế canary read-only trước mọi thao tác ghi.
- Không in mật khẩu, JWT hoặc bí mật ra log.
- Chỉ dọn container và volume thuộc project cô lập có tiền tố `stationery-e2e-`.
"""

from __future__ import annotations

import json
import os
import re
import secrets
import subprocess
import time
import urllib.error
import urllib.request
from dataclasses import dataclass
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
ISOLATED_COMPOSE_FILE = REPO_ROOT / "scripts" / "compose.isolated-test.yml"
SCHEMA_SQL_PATH = REPO_ROOT / "db" / "t03" / "01-schema.sql"
SEED_SQL_PATH = REPO_ROOT / "db" / "t03" / "02-seed.sql"

FORBIDDEN_PORTS = frozenset({3307, 3308})
FORBIDDEN_DB_NAMES = frozenset({"bookstore_dev", "stationery_dev", "mysql", "information_schema", "performance_schema", "sys"})
FORBIDDEN_DB_USERS = frozenset({"root", "stationery", "bookstore"})
FORBIDDEN_PROJECTS = frozenset({"stationery-t01", "stationery-t03", "stationery-backend"})
REQUIRED_PROJECT_PREFIX = "stationery-e2e-"

JDBC_MYSQL_RE = re.compile(
    r"^jdbc:mysql://(?P<host>[A-Za-z0-9._-]+):(?P<port>\d+)/(?P<db>[A-Za-z0-9_]+)(?:\?.*)?$"
)


class IsolationGuardError(RuntimeError):
    """Lỗi vi phạm nguyên tắc cô lập môi trường kiểm thử."""


@dataclass(frozen=True)
class IsolatedDbConfig:
    compose_project: str
    port: int
    db_name: str
    db_user: str
    db_password: str
    root_password: str
    datasource_url: str

    @property
    def container_name(self) -> str:
        return f"{self.compose_project}-mysql-isolated-1"

    def compose_env(self) -> dict[str, str]:
        env = os.environ.copy()
        env.update(
            {
                "ISOLATED_MYSQL_PORT": str(self.port),
                "ISOLATED_DB_NAME": self.db_name,
                "ISOLATED_DB_USER": self.db_user,
                "ISOLATED_DB_PASSWORD": self.db_password,
                "ISOLATED_DB_ROOT_PASSWORD": self.root_password,
            }
        )
        return env

    def backend_env(
        self,
        *,
        backend_port: int,
        frontend_url: str,
        cors_allowed_origins: str | None = None,
        upload_dir: Path | None = None,
    ) -> dict[str, str]:
        """Tạo tập biến môi trường Spring Boot (profile stationery) trỏ tuyệt đối vào MySQL cô lập."""
        env = os.environ.copy()
        # Xóa sạch các biến có thể gây hiểu nhầm / fallback về DB chính
        for key in ("DB_URL", "DB_USERNAME", "DB_PASSWORD", "T03_MYSQL_PASSWORD", "T03_MYSQL_ROOT_PASSWORD"):
            env.pop(key, None)

        env.update(
            {
                "SPRING_PROFILES_ACTIVE": "stationery",
                "SERVER_PORT": str(backend_port),
                "T03_MYSQL_PORT": str(self.port),
                "DATASOURCE_URL": self.datasource_url,
                "DATASOURCE_USERNAME": self.db_user,
                "DATASOURCE_PASSWORD": self.db_password,
                "JWT_SECRET": f"gocbut-e2e-ephemeral-{secrets.token_hex(24)}",
                "UPLOAD_DIR": str(upload_dir or (REPO_ROOT / "uploads")),
                "FRONTEND_URL": frontend_url,
                "CORS_ALLOWED_ORIGINS": cors_allowed_origins or frontend_url,
            }
        )
        # Tự kiểm tra preflight trước khi trả ra môi trường cho tiến trình backend
        validate_backend_env(env, compose_project=self.compose_project)
        return env


def create_isolated_config(
    *,
    task_tag: str,
    port: int = 3321,
    db_name: str = "stationery_e2e_test",
    db_user: str = "e2e_tester",
) -> IsolatedDbConfig:
    """Khởi tạo cấu hình DB kiểm thử cô lập với mật khẩu ngẫu nhiên theo từng phiên."""
    clean_tag = re.sub(r"[^a-z0-9-]+", "-", task_tag.lower()).strip("-")
    if not clean_tag:
        raise IsolationGuardError("task_tag không được để trống.")
    project = f"{REQUIRED_PROJECT_PREFIX}{clean_tag}"
    datasource_url = (
        f"jdbc:mysql://127.0.0.1:{port}/{db_name}"
        "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"
    )
    cfg = IsolatedDbConfig(
        compose_project=project,
        port=port,
        db_name=db_name,
        db_user=db_user,
        db_password=f"E2eTest-{secrets.token_hex(12)}!",
        root_password=f"E2eRoot-{secrets.token_hex(12)}!",
        datasource_url=datasource_url,
    )
    validate_backend_env(
        {
            "DATASOURCE_URL": cfg.datasource_url,
            "DATASOURCE_USERNAME": cfg.db_user,
            "DATASOURCE_PASSWORD": cfg.db_password,
            "T03_MYSQL_PORT": str(cfg.port),
        },
        compose_project=cfg.compose_project,
    )
    return cfg


def validate_project_name(compose_project: str) -> None:
    if not compose_project or not compose_project.strip():
        raise IsolationGuardError("Thiếu tên Compose project cô lập.")
    if compose_project in FORBIDDEN_PROJECTS or not compose_project.startswith(REQUIRED_PROJECT_PREFIX):
        raise IsolationGuardError(
            f"Tên Compose project '{compose_project}' không hợp lệ. "
            f"Bắt buộc bắt đầu bằng '{REQUIRED_PROJECT_PREFIX}' để bảo vệ stack chính."
        )


def validate_backend_env(env: dict[str, str], *, compose_project: str) -> dict[str, object]:
    """
    Kiểm tra preflight bắt buộc trước khi khởi chạy hoặc ghi dữ liệu kiểm thử.
    Tuyệt đối không cho phép thiếu DATASOURCE_URL hoặc trỏ vào cổng 3307/3308 hay DB chính.
    """
    validate_project_name(compose_project)

    ds_url = (env.get("DATASOURCE_URL") or "").strip()
    if not ds_url:
        raise IsolationGuardError(
            "CHẶN: Thiếu DATASOURCE_URL. Không cho phép fallback về cấu hình mặc định (3308/stationery_dev)."
        )

    match = JDBC_MYSQL_RE.match(ds_url)
    if not match:
        raise IsolationGuardError(
            "CHẶN: DATASOURCE_URL không đúng định dạng jdbc:mysql://<host>:<port>/<db>."
        )

    host = match.group("host")
    port = int(match.group("port"))
    db_name = match.group("db")

    if host not in {"127.0.0.1", "localhost"}:
        raise IsolationGuardError(f"CHẶN: Host '{host}' không thuộc loopback local cho kiểm thử cô lập.")

    if port in FORBIDDEN_PORTS:
        raise IsolationGuardError(
            f"CHẶN: Cổng {port} trong DATASOURCE_URL là cổng MySQL chính (3307/3308). Dừng ngay trước khi kết nối."
        )

    t03_port_raw = (env.get("T03_MYSQL_PORT") or "").strip()
    if t03_port_raw:
        try:
            t03_port = int(t03_port_raw)
        except ValueError as exc:
            raise IsolationGuardError("CHẶN: T03_MYSQL_PORT không phải số nguyên hợp lệ.") from exc
        if t03_port in FORBIDDEN_PORTS:
            raise IsolationGuardError(
                f"CHẶN: T03_MYSQL_PORT={t03_port} trỏ vào MySQL chính (3307/3308)."
            )
        if t03_port != port:
            raise IsolationGuardError(
                f"CHẶN: T03_MYSQL_PORT ({t03_port}) không khớp cổng trong DATASOURCE_URL ({port})."
            )

    if db_name.lower() in FORBIDDEN_DB_NAMES:
        raise IsolationGuardError(
            f"CHẶN: Database '{db_name}' thuộc danh sách database chính được bảo vệ. Phải dùng tên DB kiểm thử riêng."
        )

    db_user = (env.get("DATASOURCE_USERNAME") or "").strip()
    db_pass = (env.get("DATASOURCE_PASSWORD") or "").strip()
    if not db_user or not db_pass:
        raise IsolationGuardError("CHẶN: Thiếu DATASOURCE_USERNAME hoặc DATASOURCE_PASSWORD cho DB kiểm thử.")
    if db_user.lower() in FORBIDDEN_DB_USERS:
        raise IsolationGuardError(
            f"CHẶN: Tài khoản '{db_user}' thuộc danh sách tài khoản DB chính. Phải dùng tài khoản kiểm thử riêng."
        )

    return {"host": host, "port": port, "db_name": db_name, "db_user": db_user, "compose_project": compose_project}


def run_isolated_sql(cfg: IsolatedDbConfig, sql: str, *, as_root: bool = False) -> str:
    """Chạy SQL trực tiếp trong container MySQL cô lập đã xác minh (không truyền mật khẩu trên command line)."""
    validate_project_name(cfg.compose_project)
    user = "root" if as_root else cfg.db_user
    pwd = cfg.root_password if as_root else cfg.db_password
    cmd = [
        "docker",
        "exec",
        "-i",
        "-e",
        f"MYSQL_PWD={pwd}",
        cfg.container_name,
        "mysql",
        "--default-character-set=utf8mb4",
        "-u",
        user,
        cfg.db_name,
        "--batch",
        "--raw",
        "-N",
    ]
    res = subprocess.run(cmd, input=sql, capture_output=True, text=True, encoding="utf-8")
    if res.returncode != 0:
        raise IsolationGuardError(f"Lỗi thực thi SQL trên container cô lập '{cfg.container_name}': {res.stderr.strip()}")
    return res.stdout.strip()


def start_and_seed_isolated_mysql(cfg: IsolatedDbConfig) -> None:
    """Khởi động container MySQL 8 cô lập, xác minh container + cổng + tên DB, sau đó nạp schema & seed T03."""
    validate_project_name(cfg.compose_project)
    if cfg.port in FORBIDDEN_PORTS:
        raise IsolationGuardError(f"CHẶN: Không được khởi động DB cô lập trên cổng chính {cfg.port}.")

    subprocess.run(
        [
            "docker",
            "compose",
            "-p",
            cfg.compose_project,
            "-f",
            str(ISOLATED_COMPOSE_FILE),
            "up",
            "-d",
        ],
        env=cfg.compose_env(),
        check=True,
        capture_output=True,
        text=True,
    )

    for _ in range(50):
        r = subprocess.run(
            ["docker", "inspect", "-f", "{{.State.Health.Status}}", cfg.container_name],
            capture_output=True,
            text=True,
        )
        if r.returncode == 0 and r.stdout.strip() == "healthy":
            break
        time.sleep(1.5)
    else:
        raise IsolationGuardError(f"Container cô lập '{cfg.container_name}' không đạt trạng thái healthy đúng hạn.")

    verify_isolated_container(cfg)

    # Nạp schema & seed T03 bằng cách đổi `USE stationery_dev;` trong bộ nhớ sang `USE <isolated_db>;`
    for sql_file in (SCHEMA_SQL_PATH, SEED_SQL_PATH):
        raw_sql = sql_file.read_text(encoding="utf-8")
        rewritten = re.sub(
            r"(?im)^\s*USE\s+stationery_dev\s*;",
            f"USE `{cfg.db_name}`;",
            raw_sql,
        )
        run_isolated_sql(cfg, rewritten, as_root=False)

    # Xác minh đã nạp đủ dữ liệu chuẩn trên DB cô lập
    cat_count = int(run_isolated_sql(cfg, "SELECT COUNT(*) FROM category;"))
    prod_count = int(run_isolated_sql(cfg, "SELECT COUNT(*) FROM product;"))
    if cat_count != 4 or prod_count != 12:
        raise IsolationGuardError(
            f"Dữ liệu seed trên DB cô lập không hợp lệ (category={cat_count}, product={prod_count})."
        )


def verify_isolated_container(cfg: IsolatedDbConfig) -> None:
    """Xác minh thực tế container Docker, nhãn Compose project, cổng ánh xạ và tên database đang kết nối."""
    validate_project_name(cfg.compose_project)
    insp = subprocess.run(
        ["docker", "inspect", cfg.container_name],
        capture_output=True,
        text=True,
    )
    if insp.returncode != 0:
        raise IsolationGuardError(f"Không tìm thấy container cô lập '{cfg.container_name}'.")
    info = json.loads(insp.stdout)[0]

    labels = info.get("Config", {}).get("Labels", {})
    actual_project = labels.get("com.docker.compose.project", "")
    if actual_project != cfg.compose_project:
        raise IsolationGuardError(
            f"Container '{cfg.container_name}' thuộc project '{actual_project}', không khớp '{cfg.compose_project}'."
        )

    ports = info.get("NetworkSettings", {}).get("Ports", {}).get("3306/tcp") or []
    host_ports = {int(p["HostPort"]) for p in ports if p.get("HostPort")}
    if cfg.port not in host_ports or bool(host_ports & FORBIDDEN_PORTS):
        raise IsolationGuardError(
            f"Cổng ánh xạ thực tế của container ({host_ports}) không khớp cổng cô lập {cfg.port} hoặc chạm cổng chính."
        )

    actual_db = run_isolated_sql(cfg, "SELECT DATABASE();")
    if actual_db != cfg.db_name:
        raise IsolationGuardError(
            f"Database thực tế trong container là '{actual_db}', không khớp '{cfg.db_name}'."
        )


def verify_live_backend_isolation(cfg: IsolatedDbConfig, backend_url: str) -> None:
    """
    Xác minh kết nối THỰC TẾ của tiến trình backend đang chạy tới ĐÚNG container MySQL cô lập
    trước khi bất kỳ thao tác ghi E2E nào được phép chạy.

    Cách hoạt động (không sửa code production, không chạm DB chính):
    1. Chèn 1 bản ghi canary ngẫu nhiên duy nhất trực tiếp vào bảng `brand` của container cô lập.
    2. Gọi API chỉ đọc `GET <backend_url>/api/brand/all`.
    3. Xác nhận phản hồi từ backend có chứa đúng bản ghi canary đó.
    4. Xóa ngay bản ghi canary khỏi container cô lập trong khối `finally`.
    Nếu backend không thấy canary -> backend đang kết nối nhầm DB khác -> DỪNG NGAY!
    """
    verify_isolated_container(cfg)

    token = secrets.token_hex(6)
    canary_id = f"e2e-canary-{token}"
    canary_name = f"E2E Canary {token}"
    canary_slug = f"e2e-canary-{token}"

    run_isolated_sql(
        cfg,
        f"INSERT INTO brand (id, name, slug) VALUES ('{canary_id}', '{canary_name}', '{canary_slug}');",
    )
    try:
        url = f"{backend_url.rstrip('/')}/api/brand/all"
        req = urllib.request.Request(url, method="GET")
        try:
            with urllib.request.urlopen(req, timeout=10) as resp:
                status = resp.status
                body = resp.read().decode("utf-8", errors="replace")
        except urllib.error.HTTPError as e:
            raise IsolationGuardError(
                f"Không thể xác minh kết nối backend tại {url}: HTTP {e.code}"
            ) from e
        except Exception as e:
            raise IsolationGuardError(f"Không thể kết nối backend tại {url}: {e}") from e

        if status != 200:
            raise IsolationGuardError(f"GET /api/brand/all trả HTTP {status}, dừng xác minh.")

        try:
            brands = json.loads(body)
        except json.JSONDecodeError as e:
            raise IsolationGuardError("Phản hồi /api/brand/all không phải JSON hợp lệ.") from e

        found = any(isinstance(b, dict) and b.get("id") == canary_id and b.get("slug") == canary_slug for b in brands)
        if not found:
            raise IsolationGuardError(
                "CHẶN KHẨN CẤP: Backend KHÔNG đọc được bản ghi canary từ MySQL cô lập! "
                "Backend đang kết nối sai database (có thể là 3308 hoặc H2). Dừng ngay trước mọi thao tác ghi."
            )
    finally:
        run_isolated_sql(cfg, f"DELETE FROM brand WHERE id = '{canary_id}';")


def teardown_isolated_mysql(cfg: IsolatedDbConfig) -> None:
    """Chỉ dọn container và volume của đúng Compose project cô lập đã xác minh."""
    validate_project_name(cfg.compose_project)
    subprocess.run(
        [
            "docker",
            "compose",
            "-p",
            cfg.compose_project,
            "-f",
            str(ISOLATED_COMPOSE_FILE),
            "down",
            "-v",
        ],
        env=cfg.compose_env(),
        capture_output=True,
        text=True,
    )
