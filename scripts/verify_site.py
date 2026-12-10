import os
import re
from pathlib import Path

pages = [
    'index.html',
    'members/tv1-academic.html',
    'members/tv2-learning.html',
    'members/tv3-project.html',
    'members/tv4-performance.html',
    'members/tv5-career.html'
]

asset_files = set(os.listdir('uniflow-assets'))
print(f"Total asset files on disk: {len(asset_files)}")

referenced_assets = set()
for p in pages:
    with open(p, 'r', encoding='utf-8') as f:
        html = f.read()
    # find images matching uniflow-assets/<filename>
    matches = re.findall(r'uniflow-assets/([a-zA-Z0-9_\-\.\%\s\(\)]+\.(?:png|svg|jpg|jpeg|webp))', html)
    for m in matches:
        referenced_assets.add(m)
        if m not in asset_files:
            print(f"WARNING: {m} in {p} NOT FOUND on disk!")

print(f"Referenced unique assets: {len(referenced_assets)} / {len(asset_files)}")
unused = asset_files - referenced_assets
print("Unused assets:", sorted(list(unused)))

# Verify all 74 features
all_features_found = set()
for p in pages:
    with open(p, 'r', encoding='utf-8') as f:
        html = f.read()
    feats = re.findall(r'F[1-5]\.\d{2}', html)
    all_features_found.update(feats)

print(f"Total unique features found: {len(all_features_found)}")

# Verify 25 screens
all_screens = set()
for p in pages:
    with open(p, 'r', encoding='utf-8') as f:
        html = f.read()
    screens = re.findall(r'Screen [1-5]\.[1-5]', html)
    all_screens.update(screens)

print(f"Total unique screens found: {len(all_screens)}")

# Verify relative references (CSS, JS, images, links)
errors = 0
for p in pages:
    page_dir = Path(p).parent
    with open(p, 'r', encoding='utf-8') as f:
        content = f.read()

    # CSS
    for c in re.findall(r'<link[^>]+href=["\']([^"\']+\.css)["\']', content):
        target = (page_dir / c).resolve()
        if not target.exists():
            print(f"ERROR in {p}: CSS not found -> {c}")
            errors += 1

    # JS
    for j in re.findall(r'<script[^>]+src=["\']([^"\']+\.js)["\']', content):
        target = (page_dir / j).resolve()
        if not target.exists():
            print(f"ERROR in {p}: JS not found -> {j}")
            errors += 1

    # IMG
    for img in re.findall(r'<img[^>]+src=["\']([^"\']+)["\']', content):
        if img.startswith('http') or img.startswith('data:'):
            continue
        target = (page_dir / img).resolve()
        if not target.exists():
            print(f"ERROR in {p}: IMG not found -> {img}")
            errors += 1

    # A href
    for a in re.findall(r'<a[^>]+href=["\']([^"\'#]+)["\']', content):
        if a.startswith('http') or a.startswith('mailto:') or a.startswith('javascript:'):
            continue
        target = (page_dir / a).resolve()
        if not target.exists():
            print(f"ERROR in {p}: Link not found -> {a}")
            errors += 1

if errors == 0:
    print("SUCCESS: All links, scripts, stylesheets, and images resolved perfectly!")
else:
    print(f"FAILURE: {errors} broken reference(s) found.")

expected_owners = {
    'members/tv2-learning.html': ('Huỳnh Vĩnh An', '24120162'),
    'members/tv3-project.html': ('Nguyễn Quốc Nam', '24120098'),
}
for page, (name, student_id) in expected_owners.items():
    content = Path(page).read_text(encoding='utf-8')
    if name not in content or student_id not in content:
        print(f"ERROR in {page}: current owner mismatch")
        errors += 1

if len(all_features_found) != 74 or len(all_screens) != 25:
    print("ERROR: expected 74 feature IDs and 25 screen IDs")
    errors += 1

if errors:
    raise SystemExit(1)
