#!/usr/bin/env python3
"""Local reward ledger for Termux. No scraping, auto-clicking, or platform automation."""
import csv
import os
from datetime import date

FILE = os.path.join(os.path.dirname(__file__), "rewards.csv")
TARGET_MIN = 1.00
TARGET_MAX = 3.00

def read_rows():
    if not os.path.exists(FILE):
        return []
    with open(FILE, newline="", encoding="utf-8") as handle:
        return list(csv.DictReader(handle))

def add_reward():
    source = input("Nama platform/sumber reward: ").strip()
    raw = input("Nominal USD yang benar-benar sudah diterima: ").strip().replace(",", ".")
    try:
        amount = float(raw)
    except ValueError:
        print("Nominal tidak valid.")
        return
    if not source or amount <= 0:
        print("Sumber dan nominal harus valid.")
        return
    exists = os.path.exists(FILE)
    with open(FILE, "a", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=["date", "platform", "amount_usd"])
        if not exists:
            writer.writeheader()
        writer.writerow({"date": date.today().isoformat(), "platform": source, "amount_usd": f"\${amount:.2f}"})
    print("Reward tersimpan.")

def summary():
    today = date.today().isoformat()
    total = sum(float(row["amount_usd"]) for row in read_rows() if row["date"] == today)
    print(f"Reward terverifikasi hari ini: \${total:.2f}")
    print(f"Target: \${TARGET_MIN:.2f}-\${TARGET_MAX:.2f} (bukan jaminan pendapatan)")
    print("Catat hanya reward yang benar-benar sudah dikreditkan.")

def main():
    while True:
        print("\nPASSIVE INCOME BOT - TERMUX LEDGER")
        print("1. Lihat ringkasan hari ini")
        print("2. Catat reward diterima")
        print("0. Keluar")
        choice = input("Pilih: ").strip()
        if choice == "1":
            summary()
        elif choice == "2":
            add_reward()
        elif choice == "0":
            break
        else:
            print("Pilihan tidak dikenal.")

if __name__ == "__main__":
    main()
