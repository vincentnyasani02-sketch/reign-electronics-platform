"""
Refines header layout so the announcement bar is inside <header class="header fixed-top p-0">
and fixes any overlap cleanly.
"""

import os
import re

ROOT = r"C:\Users\HP\Desktop\EstateAgency\EstateAgency"
HTML_FILES = [
    "index.html", "about.html", "agents.html", "contact.html",
    "properties.html", "property-single.html", "service-details.html",
    "services.html", "starter-page.html"
]

TOP_BAR_HTML = """    <!-- Top Welcome Announcement Bar (Guaranteed Sign Up Visibility) -->
    <div class="reign-top-announcement-bar d-flex justify-content-between align-items-center px-3 px-lg-5 py-1">
      <div class="d-flex align-items-center gap-2 small text-white">
        <span class="badge bg-warning text-dark fw-bold px-2 py-0.5" style="font-size:10px;">WELCOME BONUS</span>
        <span class="d-none d-sm-inline">New shopper? Sign up today and receive <strong>150 Welcome Loyalty Points</strong> instantly!</span>
        <span class="d-inline d-sm-none">Get <strong>150 Welcome Points</strong> on Sign Up!</span>
      </div>
      <div class="d-flex align-items-center gap-3 small">
        <a href="#" onclick="openAuthModal('register'); return false;" class="text-warning fw-bold text-decoration-none d-inline-flex align-items-center gap-1">
          <i class="bi bi-gift-fill text-warning"></i> <span>Sign Up (+150 Pts)</span>
        </a>
        <span class="text-white-50">|</span>
        <a href="#" onclick="openAuthModal('login'); return false;" class="text-white fw-semibold text-decoration-none d-inline-flex align-items-center gap-1">
          <i class="bi bi-person"></i> <span>Login</span>
        </a>
      </div>
    </div>"""

for fname in HTML_FILES:
    fpath = os.path.join(ROOT, fname)
    if not os.path.exists(fpath):
        continue

    with open(fpath, "r", encoding="utf-8") as f:
        html = f.read()

    # If topbar is outside header, remove it from outside
    html = re.sub(r'\s*<!-- Top Welcome Announcement Bar[\s\S]*?</div>\s*</div>\s*', '\n', html)

    # Place topbar inside header
    header_pattern = r'(<header id="header" class="header[^"]*">)'
    
    def repl(match):
        orig_tag = match.group(1)
        # ensure p-0 is on header
        if 'p-0' not in orig_tag:
            orig_tag = orig_tag.replace('class="header', 'class="header p-0')
        return orig_tag + '\n' + TOP_BAR_HTML + '\n'

    html = re.sub(header_pattern, repl, html, count=1)

    # Ensure container inside header has padding py-2
    html = re.sub(
        r'<div class="container-fluid (px-3[^"]*?d-flex align-items-center justify-content-between)"',
        r'<div class="container-fluid \1 py-2"',
        html
    )

    with open(fpath, "w", encoding="utf-8") as f:
        f.write(html)
    print(f"Refined {fname}")

print("Header layout refinement complete!")
