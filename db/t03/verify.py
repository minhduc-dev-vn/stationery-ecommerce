"""Acceptance checks for a freshly seeded T03 MySQL instance; writes are rolled back."""
import argparse
import re
import subprocess
from collections import Counter
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
T02 = (ROOT / "docs/T02.md").read_text(encoding="utf-8")
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--project", default="stationery-t03")
args = parser.parse_args()
MYSQL = [
    "docker", "compose", "--env-file", ".env.t03", "-p", args.project, "-f",
    "compose.t03.yml", "exec", "-T", "mysql-stationery", "sh", "-c",
    'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 '
    '--batch --raw --skip-column-names -u "$MYSQL_USER" stationery_dev',
]


def query(sql, error=None):
    result = subprocess.run(MYSQL, cwd=ROOT, input=sql, capture_output=True, encoding="utf-8")
    if error is not None:
        if result.returncode == 0 or f"ERROR {error} " not in result.stderr:
            raise AssertionError(f"Expected MySQL {error}: {sql.splitlines()[-1]}\n{result.stderr}")
        return []
    if result.returncode:
        raise RuntimeError(result.stderr)
    return [line.split("\t") for line in result.stdout.splitlines()]


def ensure(actual, expected):
    if actual != expected:
        raise AssertionError(f"Expected {expected!r}, got {actual!r}")


def metadata():
    erd = T02.split("```mermaid", 1)[1].split("```", 1)[0]
    expected = set()
    for table, block in re.findall(r"^    (\w+) \{\n(.*?)^    \}", erd, re.M | re.S):
        for kind, column in re.findall(r"^        (\w+) (\w+)", block, re.M):
            nullable = "YES" if (table, column) == ("payment", "transaction_id") else "NO"
            expected.add((table, column, kind, nullable))
    rows = query("SELECT table_name,column_name,data_type,is_nullable FROM information_schema.columns WHERE table_schema=DATABASE()")
    ensure({tuple(row) for row in rows}, expected)
    ensure(query("SELECT COUNT(*),COUNT(DISTINCT table_collation),MIN(table_collation) "
                 "FROM information_schema.tables WHERE table_schema=DATABASE()"),
           [["11", "1", "utf8mb4_0900_ai_ci"]])
    keys = query("SELECT table_name,column_name,referenced_table_name FROM information_schema.key_column_usage "
                 "WHERE table_schema=DATABASE() AND referenced_column_name='id'")
    relations = re.findall(r"^    (\w+) \|\|--[o|][{|] (\w+) :", erd, re.M)
    ensure({tuple(row) for row in keys},
           {(child, ("order" if parent == "orders" else parent) + "_id", parent)
            for parent, child in relations})
    kinds = query("SELECT constraint_type,COUNT(*) FROM information_schema.table_constraints "
                  "WHERE table_schema=DATABASE() GROUP BY constraint_type")
    ensure(dict(kinds), {"CHECK": "21", "FOREIGN KEY": "11", "PRIMARY KEY": "11", "UNIQUE": "10"})
    print(f"MySQL schema matches T02: {len(rows)} columns, {len(keys)} foreign keys.")
    return keys


def catalog():
    for table in ("address", "cart", "cartitem", "orders", "orderdetail", "payment"):
        ensure(query(f"SELECT COUNT(*) FROM `{table}`"), [["0"]])
    rows = query("""
        SELECT c.name,p.name,b.name,p.sale_unit,p.specification,p.price,p.discount,p.stock,p.status
        FROM product p JOIN category c ON c.id=p.category_id JOIN brand b ON b.id=p.brand_id;
    """)
    expected = []
    for line in T02.split("## 8.", 1)[1].split("**Ca nghiệm thu", 1)[0].splitlines():
        fields = [s.strip() for s in line.strip("|").split("|")]
        if len(fields) == 8 and fields[7].isdigit():
            expected.append(fields[:5] + [v.replace(".", "") for v in fields[5:]] + ["1"])
    ensure(len(expected), 12)
    ensure(sorted(rows), sorted(expected))
    ensure(sorted(Counter(row[0] for row in rows).values()), [3, 3, 3, 3])
    ensure(query("SELECT (SELECT COUNT(*) FROM category),(SELECT COUNT(*) FROM brand),"
                 "(SELECT COUNT(*) FROM product_image)"), [["4", "3", "12"]])
    ensure(query("SELECT role,status FROM user ORDER BY role"), [[str(i), "1"] for i in range(4)])
    photos = query("SELECT product_id,image FROM product_image")
    ensure(len(set(p for p, _ in photos)), 12)
    for product, url in photos:
        ensure(url, f"/uploads/products/{product}/product.webp")
        with Image.open(ROOT / url.lstrip("/")) as photo:
            ensure(photo.format, "WEBP")
            photo.load()
            if min(photo.size) < 512:
                raise AssertionError(f"Low resolution: {url}")
    print("12 catalog rows match T02; 12 local WebPs decoded; all 4 roles present.")


# Each test uses its own connection and transaction. MySQL also rolls back when
# a rejected statement ends the batch. Fixed fixture IDs never enter the seed.
FIXTURE = """
START TRANSACTION;
SET @u=(SELECT id FROM user WHERE role=3);
SET @p=(SELECT id FROM product WHERE slug='but-gel-xanh-0-5-mm');
SET @a4=(SELECT id FROM product WHERE slug='giay-in-a4-80-gsm');
INSERT INTO address (id,user_id,fullname,phone,speaddress,ward,city)
 VALUES ('verify-a',@u,'Demo','0900000000','1 Demo','Demo','Demo');
INSERT INTO cart (id,user_id) VALUES ('verify-c',@u);
INSERT INTO cartitem (id,cart_id,product_id,quantity) VALUES ('verify-ci','verify-c',@p,2);
INSERT INTO orders (id,user_id,order_code,fullname,phone,speaddress,ward,city,paymethod,status,total)
 VALUES ('verify-o',@u,'VERIFY-T03','Demo','0900000000','1 Demo','Demo','Demo','cod',0,98000);
INSERT INTO orderdetail (id,order_id,product_id,product_name,sale_unit,specification,quantity,price,discount)
 SELECT CONCAT('verify-',slug),'verify-o',id,name,sale_unit,specification,
        IF(id=@p,2,1),price,discount FROM product WHERE id IN (@p,@a4);
INSERT INTO payment (id,order_id,paymethod,amount,status) VALUES ('verify-pay','verify-o','cod',98000,1);
"""


def constraints(keys):
    # Locate one row in each table (including the transactional fixtures).
    def reject(statement, code):
        query(FIXTURE + statement + ";\nROLLBACK;", error=code)

    for table, column, _ in keys:
        reject(f"UPDATE `{table}` SET `{column}`='missing-parent-t03' LIMIT 1", 1452)
    reject("DELETE FROM product WHERE id=@p", 1451)
    reject("DELETE FROM brand WHERE id=(SELECT brand_id FROM product WHERE id=@p)", 1451)
    reject("DELETE FROM category WHERE id=(SELECT category_id FROM product WHERE id=@p)", 1451)

    unique_columns = {"category": ["name", "slug"], "brand": ["name", "slug"],
                      "product": ["name", "slug"], "user": ["email"]}
    for table, columns in unique_columns.items():
        for column in columns:
            reject(f"SET @v=(SELECT {column} FROM `{table}` ORDER BY id LIMIT 1);\n"
                   f"UPDATE `{table}` SET {column}=@v ORDER BY id DESC LIMIT 1", 1062)
    reject("INSERT INTO cart (id,user_id) VALUES ('verify-dup',@u)", 1062)
    reject("INSERT INTO cartitem (id,cart_id,product_id,quantity) VALUES ('verify-dup','verify-c',@p,1)", 1062)
    reject("INSERT INTO orders (id,user_id,order_code,fullname,phone,speaddress,ward,city,paymethod,status,total) "
           "SELECT 'verify-dup',user_id,order_code,fullname,phone,speaddress,ward,city,paymethod,status,total "
           "FROM orders WHERE id='verify-o'", 1062)
    reject("INSERT INTO cart (id,user_id) VALUES ('verify-c',(SELECT id FROM user WHERE role=0))", 1062)
    reject("UPDATE product SET name=NULL WHERE id=@p", 1048)

    invalid = {
        "category": ["status=2"], "user": ["role=4", "status=-1"],
        "product": ["status=2", "price=-1", "price=0", "discount=-1", "discount=price+1",
                    "stock=-1", "sale_unit='kg'", "specification='  '"],
        "cartitem": ["quantity=0", "quantity=16"],
        "orders": ["status=6", "paymethod='other'", "total=-1"],
        "orderdetail": ["quantity=0", "price=-1", "discount=price+1", "sale_unit='kg'", "specification=''"],
        "payment": ["paymethod='other'", "amount=-1", "status=2"],
    }
    for table, assignments in invalid.items():
        for assignment in assignments:
            reject(f"UPDATE `{table}` SET {assignment} LIMIT 1", 3819)
    print("Rejected all 11 missing parents, restricted deletes, duplicate keys, NULL and invalid values.")


def sample_order():
    rows = query(FIXTURE + """
        UPDATE product SET stock=stock-IF(id=@p,2,1) WHERE id IN (@p,@a4);
        SELECT SUM(quantity*(price-discount)),SUM(quantity),MAX(o.total)
          FROM orderdetail d JOIN orders o ON o.id=d.order_id WHERE o.id='verify-o';
        SELECT stock FROM product WHERE id=@p;
        SELECT stock FROM product WHERE id=@a4;
        UPDATE orders SET status=3 WHERE id='verify-o';
        SELECT SUM(total) FROM orders WHERE id='verify-o' AND status=3;
        SELECT p.slug, SUM(d.quantity) FROM orderdetail d
          JOIN orders o ON o.id=d.order_id JOIN product p ON p.id=d.product_id
          WHERE o.id='verify-o' AND o.status=3 GROUP BY p.slug ORDER BY p.slug;
        ROLLBACK;
        SELECT stock FROM product WHERE id=@p;
        SELECT stock FROM product WHERE id=@a4;
        SELECT COUNT(*) FROM orders WHERE id='verify-o';
    """)
    ensure(rows, [["98000", "3", "98000"], ["78"], ["24"], ["98000"],
                  ["but-gel-xanh-0-5-mm", "2"], ["giay-in-a4-80-gsm", "1"],
                  ["80"], ["25"], ["0"]])
    print("COD arithmetic: 98,000 VND; stock 78/24 during transaction, 80/25 after rollback.")


if __name__ == "__main__":
    foreign_keys = metadata()
    constraints(foreign_keys)
    sample_order()
    catalog()
