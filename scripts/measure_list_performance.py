#!/usr/bin/env python3
"""Measure median E5 latency without external dependencies."""
import argparse
import statistics
import time
import urllib.request


def request_ms(url):
    started = time.perf_counter()
    with urllib.request.urlopen(url, timeout=30) as response:
        response.read()
        if response.status != 200:
            raise RuntimeError("HTTP %s" % response.status)
    return (time.perf_counter() - started) * 1000


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--page", type=int, required=True)
    parser.add_argument("--runs", type=int, default=7)
    args = parser.parse_args()

    url = (args.base_url.rstrip("/")
           + "/api/v1/inspections?status=SUBMITTED&limit=20&page=%d" % args.page)
    measurements = [request_ms(url) for _ in range(args.runs)]
    print("URL: %s" % url)
    print("Runs (ms): %s" % ", ".join("%.2f" % value for value in measurements))
    print("Median (ms): %.2f" % statistics.median(measurements))


if __name__ == "__main__":
    main()
