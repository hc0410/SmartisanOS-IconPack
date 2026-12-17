#!/usr/bin/env python3
"""生成下载站根目录的 latest.json（阿里云 OSS 上的国内更新源）。

JSON 结构刻意对齐 GitHub releases/latest 的字段，这样 App 里 parseRelease() 不用
分格式解析：只要把 OSS 地址放进 API_URLS 首位即可。

用法：
  python3 tools/make_latest.py \
      --version 2.57 \
      --apk ~/Downloads/SmartisanOS-IconPack-2.57.apk \
      --notes /tmp/v257-notes.md \
      --out ../download-site/latest.json
"""

import argparse
import json
import pathlib

BASE = "https://smartisan.huangcheng.site"


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", required=True, help="不带 v 的版本号，例如 2.57")
    ap.add_argument("--apk", required=True, help="本地 APK 路径，用于取准确字节数")
    ap.add_argument("--notes", help="更新日志 markdown 文件")
    ap.add_argument("--base", default=BASE, help="下载站根地址")
    ap.add_argument("--out", help="写入的文件，缺省打印到 stdout")
    args = ap.parse_args()

    name = f"SmartisanOS-IconPack-{args.version}.apk"
    apk = pathlib.Path(args.apk).expanduser()
    size = apk.stat().st_size
    body = (
        pathlib.Path(args.notes).expanduser().read_text(encoding="utf-8").strip()
        if args.notes
        else ""
    )

    doc = {
        "tag_name": f"v{args.version}",
        "name": f"Smartisan IconPack v{args.version}",
        "body": body,
        "assets": [
            {
                "name": name,
                "browser_download_url": f"{args.base.rstrip('/')}/{name}",
                "size": size,
            }
        ],
    }
    text = json.dumps(doc, ensure_ascii=False, indent=2) + "\n"

    if args.out:
        out = pathlib.Path(args.out).expanduser()
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text, encoding="utf-8")
        print(f"{out}  {name}  {size} bytes")
    else:
        print(text, end="")


if __name__ == "__main__":
    main()
