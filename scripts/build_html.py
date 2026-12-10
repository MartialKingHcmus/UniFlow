raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
# -*- coding: utf-8 -*-
"""
UniFlow Master HTML Document Assembler
Assembles all sections from gen_sections/ into the complete HTML document.
"""

import os
import sys

# Add gen_sections to python path
script_dir = os.path.dirname(os.path.abspath(__file__))
repo_root = os.path.dirname(script_dir)
sys.path.insert(0, os.path.join(repo_root, "gen_sections"))

from head_css import HEAD_CSS
from overview import OVERVIEW_HTML
from tv1 import TV1_HTML
from tv2 import TV2_HTML
from tv3 import TV3_HTML
from tv4 import TV4_HTML
from tv5 import TV5_HTML
from system import SYSTEM_HTML
from ai_matrix import AI_MATRIX_HTML
from git_rules import GIT_RULES_HTML
from roadmap import ROADMAP_HTML
from footer_js import FOOTER_JS

# Assemble full document
full_html = "".join([
    HEAD_CSS,
    OVERVIEW_HTML,
    TV1_HTML,
    TV2_HTML,
    TV3_HTML,
    TV4_HTML,
    TV5_HTML,
    SYSTEM_HTML,
    AI_MATRIX_HTML,
    GIT_RULES_HTML,
    ROADMAP_HTML,
    FOOTER_JS
])

out_project = os.path.join(
    repo_root, "docs", "reports", "UniFlow_KeHoach_PhanCong_NhiemVu.html"
)
out_root = os.path.join(repo_root, "index.html")

os.makedirs(os.path.dirname(out_project), exist_ok=True)
with open(out_project, "w", encoding="utf-8") as f:
    f.write(full_html)

with open(out_root, "w", encoding="utf-8") as f:
    f.write(full_html)

print(f"Successfully generated Master HTML:")
print(f"1. {out_project} ({len(full_html)} chars, {os.path.getsize(out_project)} bytes)")
print(f"2. {out_root} ({len(full_html)} chars, {os.path.getsize(out_root)} bytes)")
