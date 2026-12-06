"""Chạy hai lượt k6 trong hai project Compose tạm, mỗi lượt có volume riêng."""
import argparse
import json
import os
import re
import statistics
import subprocess
import tempfile
import threading
import time
import uuid
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
COMPOSE = ["docker", "compose", "-f", "compose.yaml", "-f", "loadtest/compose.flash-sale.yaml"]
AUDIT = """
SELECT count(DISTINCT o.id), count(DISTINCT o.customer_id),
       coalesce(sum(oi.quantity) FILTER (
           WHERE oi.flash_sale_item_id = '60000000-0000-0000-0000-000000000004'
             AND oi.product_id = '60000000-0000-0000-0000-000000000002'
             AND oi.unit_price = 100000 AND o.total = 100000
             AND o.status = 'CONFIRMED' AND o.payment_method = 'COD'), 0),
       (SELECT stock_quantity FROM products WHERE sku = 'K6-FLASH')
FROM customer_orders o
JOIN users u ON u.id = o.customer_id
LEFT JOIN order_items oi ON oi.order_id = o.id
WHERE u.email LIKE 'p6-%@example.invalid'
"""


def run(args, **kwargs):
    return subprocess.run(args, cwd=ROOT, check=True, **kwargs)


def output(args):
    return run(args, stdout=subprocess.PIPE, text=True).stdout.strip()


def sample_cpu(stream, samples):
    for line in stream:
        match = re.search(r"([\d.]+)%", line)
        if match:
            samples.append((time.time() * 1000, float(match[1])))


def measure(mode, customers, folder):
    compose = COMPOSE + ["-p", f"flash-k6-{uuid.uuid4().hex[:12]}"]
    psql = compose + ["exec", "-T", "database", "psql", "-X", "-U", "smartpc",
                      "-d", "flash_sale_k6", "-v", "ON_ERROR_STOP=1"]
    services = ["frontend", "redis"] if mode == "on" else ["frontend"]
    try:
        config = {**os.environ, "FLASH_SALE_REDIS_ENABLED": str(mode == "on").lower()}
        run(compose + ["up", "-d", "--no-build", "--wait", *services], env=config)
        run(psql + ["-v", f"customers={customers}"], input=(HERE / "seed-flash-sale.sql").read_bytes())
        container = output(compose + ["ps", "-q", "database"])
        summary = folder / f"{mode}.json"
        samples = []
        with subprocess.Popen(["docker", "stats", "--format", "{{.CPUPerc}}", container],
                              stdout=subprocess.PIPE, text=True) as stats:
            reader = threading.Thread(target=sample_cpu, args=(stats.stdout, samples))
            reader.start()
            try:
                user = ["--user", f"{os.getuid()}:{os.getgid()}"] if hasattr(os, "getuid") else []
                k6 = subprocess.run(compose + ["run", "--rm", "-T", "--no-deps", *user,
                                    "-v", f"{folder}:/results", "k6", "run", "-q",
                                    "--summary-export", f"/results/{summary.name}", "-e",
                                    "BASE_URL=http://frontend", "-e", f"VUS={customers}",
                                    "/scripts/flash-sale.js"], cwd=ROOT, env=config)
            finally:
                stats.terminate()
                reader.join()

        audit = output(psql + ["-At", "-c", AUDIT])
        print(f"Redis {mode} | orders|customers|sale units|stock = {audit}", flush=True)
        k6.check_returncode()
        if audit != f"20|20|20|{customers - 20}":
            raise RuntimeError("Kết quả PostgreSQL sai quota, giá, khách hoặc tồn kho")
        if mode == "on":
            # Lua giữ suất ghi hash; trong Redis mới của stack thử chỉ gate dùng HSET.
            commands = output(compose + ["exec", "-T", "redis", "redis-cli", "INFO", "commandstats"])
            if not re.search(r"^cmdstat_hset:calls=[1-9]", commands, re.MULTILINE):
                raise RuntimeError("Redis đã bật nhưng không ghi nhận lượt giữ suất")
        metrics = json.loads(summary.read_text(encoding="utf-8"))["metrics"]
        window = metrics["checkout_epoch_ms"]
        cpu = [pct for ts, pct in samples if window["min"] <= ts <= window["max"]]
        if not cpu:
            raise RuntimeError("Không lấy được mẫu docker stats trong đợt checkout")
        print(f"Redis {mode} | {int(metrics['sale_orders']['count'])} HTTP 201 | "
              f"{int(metrics['price_conflicts']['count'])} HTTP 409 | "
              f"p95 = {metrics['price_conflict_ms']['p(95)']:.1f} ms | "
              f"CPU PostgreSQL TB = {statistics.mean(cpu):.1f}% | max = {max(cpu):.1f}% | "
              f"{len(cpu)} mẫu trong {(window['max'] - window['min']) / 1000:.2f} s", flush=True)
    finally:
        run(compose + ["down", "-v"])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--customers", type=int, default=500)
    args = parser.parse_args()
    if args.customers <= 20:
        parser.error("--customers phải lớn hơn quota 20")
    with tempfile.TemporaryDirectory() as folder:
        for mode in ("off", "on"):
            measure(mode, args.customers, Path(folder))
