"""
Bộ tự kiểm thử cho cơ chế bảo vệ database kiểm thử cô lập (`scripts/isolated_mysql_guard.py`).

Kiểm tra đủ 5 tình huống bắt buộc (FIX 1.3), tuyệt đối không ghi vào database chính 3307/3308:
1. Thiếu DATASOURCE_URL -> bị chặn.
2. Cấu hình nhầm sang 3308 -> bị chặn trước khi kết nối/ghi.
3. Cấu hình nhầm sang 3307 -> bị chặn trước khi kết nối/ghi.
4. Cấu hình đúng môi trường cô lập -> khởi động, seed, xác minh container + canary hợp lệ, dọn sạch.
5. Backend kết nối sai database (mô phỏng an toàn bằng HTTP read-only mock không chứa canary) -> bị phát hiện và chặn trước mọi thao tác ghi.
"""

from __future__ import annotations

import http.server
import json
import socketserver
import threading
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import isolated_mysql_guard as guard  # noqa: E402


def assert_blocked(fn, expected_keyword: str, label: str) -> None:
    try:
        fn()
    except guard.IsolationGuardError as exc:
        msg = str(exc)
        assert expected_keyword.lower() in msg.lower(), f"[{label}] Unexpected message: {msg}"
        print(f"  [PASS] {label} -> Bị chặn đúng: {msg}")
        return
    raise AssertionError(f"[{label}] Kỳ vọng bị chặn (IsolationGuardError) nhưng lại đi qua!")


def start_mock_brand_server(get_brands_fn):
    class Handler(http.server.BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path == "/api/brand/all":
                payload = json.dumps(get_brands_fn()).encode("utf-8")
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(payload)))
                self.end_headers()
                self.wfile.write(payload)
            else:
                self.send_response(404)
                self.end_headers()

        def log_message(self, format, *args):  # noqa: A002
            return

    server = socketserver.TCPServer(("127.0.0.1", 0), Handler)
    port = server.server_address[1]
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    return server, f"http://127.0.0.1:{port}"


def main() -> None:
    print("=== TỰ KIỂM THỬ CƠ CHẾ BẢO VỆ DATABASE KIỂM THỬ CÔ LẬP (5 TÌNH HUỐNG) ===")

    # 1. Thiếu DATASOURCE_URL
    assert_blocked(
        lambda: guard.validate_backend_env(
            {"DATASOURCE_USERNAME": "e2e_tester", "DATASOURCE_PASSWORD": "secret"},
            compose_project="stationery-e2e-selftest",
        ),
        "Thiếu DATASOURCE_URL",
        "Case 1: Thiếu DATASOURCE_URL",
    )

    # 2. Cấu hình nhầm sang cổng 3308
    assert_blocked(
        lambda: guard.validate_backend_env(
            {
                "DATASOURCE_URL": "jdbc:mysql://127.0.0.1:3308/stationery_e2e_test",
                "DATASOURCE_USERNAME": "e2e_tester",
                "DATASOURCE_PASSWORD": "secret",
            },
            compose_project="stationery-e2e-selftest",
        ),
        "3308",
        "Case 2: Cấu hình nhầm cổng 3308",
    )

    # 3. Cấu hình nhầm sang cổng 3307
    assert_blocked(
        lambda: guard.validate_backend_env(
            {
                "DATASOURCE_URL": "jdbc:mysql://127.0.0.1:3307/stationery_e2e_test",
                "DATASOURCE_USERNAME": "e2e_tester",
                "DATASOURCE_PASSWORD": "secret",
            },
            compose_project="stationery-e2e-selftest",
        ),
        "3307",
        "Case 3: Cấu hình nhầm cổng 3307",
    )

    # Kiểm tra bổ sung: tên DB chính / user chính / Compose project chính đều bị chặn
    assert_blocked(
        lambda: guard.validate_backend_env(
            {
                "DATASOURCE_URL": "jdbc:mysql://127.0.0.1:3322/stationery_dev",
                "DATASOURCE_USERNAME": "e2e_tester",
                "DATASOURCE_PASSWORD": "secret",
            },
            compose_project="stationery-e2e-selftest",
        ),
        "stationery_dev",
        "Bonus: Chặn trùng tên DB chính stationery_dev",
    )
    assert_blocked(
        lambda: guard.validate_project_name("stationery-t03"),
        "stationery-e2e-",
        "Bonus: Chặn thao tác/teardown trên project chính stationery-t03",
    )

    # 4 & 5. Môi trường cô lập thật trên cổng 3322: kiểm tra cả trường hợp khớp DB và sai DB!
    cfg = guard.create_isolated_config(task_tag="guard-selftest", port=3322)
    wrong_srv = None
    right_srv = None
    try:
        guard.start_and_seed_isolated_mysql(cfg)
        print(
            f"  [PASS] Case 4a: Khởi động & seed DB cô lập thành công "
            f"(project={cfg.compose_project}, port={cfg.port}, db={cfg.db_name}, user={cfg.db_user})"
        )

        # Case 5: Backend kết nối sai DB -> chỉ trả 3 brand tĩnh (không có canary từ container 3322)
        wrong_srv, wrong_url = start_mock_brand_server(
            lambda: [
                {"id": "b7030000-0000-4000-8002-000000000001", "name": "Nét Mực", "slug": "net-muc"},
                {"id": "b7030000-0000-4000-8002-000000000002", "name": "Nếp Giấy", "slug": "nep-giay"},
                {"id": "b7030000-0000-4000-8002-000000000003", "name": "Bàn Gọn", "slug": "ban-gon"},
            ]
        )
        assert_blocked(
            lambda: guard.verify_live_backend_isolation(cfg, wrong_url),
            "KHÔNG đọc được bản ghi canary",
            "Case 5: Phát hiện backend kết nối sai database trước khi ghi",
        )

        # Xác nhận canary đã được dọn sạch sau khi thất bại
        cnt_after_fail = int(guard.run_isolated_sql(cfg, "SELECT COUNT(*) FROM brand;"))
        assert cnt_after_fail == 3, f"Canary was not cleaned up: {cnt_after_fail}"

        # Case 4b: Backend kết nối ĐÚNG DB cô lập -> đọc trực tiếp bảng brand của container cô lập
        def query_isolated_brands():
            out = guard.run_isolated_sql(cfg, "SELECT id, name, slug FROM brand;")
            rows = []
            for line in out.splitlines():
                if line.strip():
                    bid, name, slug = line.split("\t")
                    rows.append({"id": bid, "name": name, "slug": slug})
            return rows

        right_srv, right_url = start_mock_brand_server(query_isolated_brands)
        guard.verify_live_backend_isolation(cfg, right_url)
        cnt_after_pass = int(guard.run_isolated_sql(cfg, "SELECT COUNT(*) FROM brand;"))
        assert cnt_after_pass == 3, f"Canary not cleaned up after pass: {cnt_after_pass}"
        print("  [PASS] Case 4b: Xác minh live canary handshake hợp lệ cho phép tiếp tục và dọn sạch canary.")
    finally:
        if wrong_srv:
            wrong_srv.shutdown()
            wrong_srv.server_close()
        if right_srv:
            right_srv.shutdown()
            right_srv.server_close()
        guard.teardown_isolated_mysql(cfg)
        print(f"  [CLEANUP] Đã xóa sạch container và volume cô lập của '{cfg.compose_project}'.")

    print("\n=== TẤT CẢ 5/5 TÌNH HUỐNG TỰ KIỂM THỬ CƠ CHẾ BẢO VỆ ĐỀU ĐẠT! ===")


if __name__ == "__main__":
    main()
