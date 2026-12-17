#!/usr/bin/env python3
"""把下载站发布到阿里云 OSS 桶根目录（smartisan-dl @ cn-hongkong）。

一次配好凭证即可，密钥只落在 ~/.ossutilconfig，不进仓库：

  ossutil config --region cn-hongkong --endpoint oss-cn-hongkong.aliyuncs.com

之后每次发版：

  python3 tools/publish_oss.py --version 2.57 --apk ~/Downloads/SmartisanOS-IconPack-2.57.apk
  python3 tools/publish_oss.py --version 2.57 --page-only      # 只发页面，不动 APK

上传顺序是 APK -> latest.json -> index.html：latest.json 一旦上线，App 就会开始
提示更新，所以 APK 必须先就位；页面放最后，避免页面已经指向一个还不在桶里的包。
"""

import argparse
import json
import os
import pathlib
import shutil
import subprocess
import sys
import urllib.request

BUCKET = "smartisan-dl"
SITE_HOST = "smartisan.huangcheng.site"
REGION = "cn-hongkong"
ENDPOINT = "oss-cn-hongkong.aliyuncs.com"
REPO = pathlib.Path(__file__).resolve().parent.parent
APK_MIME = "application/vnd.android.package-archive"


def ossutil() -> str:
    found = shutil.which("ossutil") or str(pathlib.Path.home() / ".local/bin/ossutil")
    if not pathlib.Path(found).exists():
        sys.exit("找不到 ossutil，请先安装（https://help.aliyun.com/zh/oss/developer-reference/ossutil）")
    return found


def run(args: list[str]) -> str:
    proc = subprocess.run(args, capture_output=True, text=True)
    if proc.returncode != 0:
        sys.exit(f"命令失败：{' '.join(args)}\n{proc.stdout}\n{proc.stderr}")
    return proc.stdout


def upload(bin_: str, src: pathlib.Path, key: str, content_type: str, cache: str) -> None:
    target = f"oss://{BUCKET}/{key}"
    print(f"上传 {src.name} -> {target}  ({src.stat().st_size:,} B)")
    run([bin_, "cp", str(src), target, "-f", "--region", REGION, "--endpoint", ENDPOINT,
         "--content-type", content_type, "--cache-control", cache, "--no-progress"])


def check_remote(key: str, expect_size: int | None) -> None:
    req = urllib.request.Request(f"https://{SITE_HOST}/{key}", method="HEAD",
                                 headers={"User-Agent": "SmartisanIconPack"})
    with urllib.request.urlopen(req, timeout=20) as resp:
        got = int(resp.headers.get("Content-Length", "-1"))
        ctype = resp.headers.get("Content-Type", "")
    status = "ok" if expect_size is None or got == expect_size else "大小不一致"
    print(f"线上 {key}: HTTP {resp.status}  {got:,} B  {ctype}  [{status}]")
    if status != "ok":
        sys.exit(f"{key} 线上大小 {got:,} 与本地 {expect_size:,} 不符，请重传")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", required=True, help="不带 v 的版本号，例如 2.57")
    ap.add_argument("--apk", help="要发布的 APK，缺省用 --page-only")
    ap.add_argument("--site", type=pathlib.Path, default=REPO.parent / "download-site",
                    help="下载站目录，默认仓库同级的 download-site")
    ap.add_argument("--page-only", action="store_true", help="只上传 index.html 和 latest.json")
    args = ap.parse_args()

    site = args.site.resolve()
    index = site / "index.html"
    latest = site / "latest.json"
    for f in (index, latest):
        if not f.exists():
            sys.exit(f"缺少 {f}")

    doc = json.loads(latest.read_text(encoding="utf-8"))
    tag = doc["tag_name"].lstrip("vV")
    if tag != args.version:
        sys.exit(f"latest.json 写的是 {tag}，和 --version {args.version} 不一致")
    asset = doc["assets"][0]

    apk = pathlib.Path(args.apk).expanduser() if args.apk else None
    if not args.page_only:
        if apk is None:
            sys.exit("发布 APK 需要 --apk，或改用 --page-only 只发页面")
        if not apk.exists():
            sys.exit(f"找不到 {apk}")
        size = apk.stat().st_size
        if size != asset["size"]:
            sys.exit(f"APK 是 {size:,} B，latest.json 里写的却是 {asset['size']:,} B；"
                     "先跑 tools/make_latest.py 重新生成")
        expected_name = f"SmartisanOS-IconPack-{args.version}.apk"
        if asset["name"] != expected_name:
            sys.exit(f"latest.json 里的文件名是 {asset['name']}，应为 {expected_name}")

    if not pathlib.Path.home().joinpath(".ossutilconfig").exists():
        sys.exit("还没有 OSS 凭证，请在终端跑一次：\n"
                 f"  {ossutil()} config --region {REGION} --endpoint {ENDPOINT}")

    bin_ = ossutil()
    if not args.page_only:
        upload(bin_, apk, asset["name"], APK_MIME, "public, max-age=31536000, immutable")
        check_remote(asset["name"], asset["size"])
    upload(bin_, latest, "latest.json", "application/json; charset=utf-8", "no-cache")
    check_remote("latest.json", None)
    upload(bin_, index, "index.html", "text/html; charset=utf-8", "no-cache")
    check_remote("index.html", None)
    print(f"\n完成：https://{SITE_HOST}/")


if __name__ == "__main__":
    main()
