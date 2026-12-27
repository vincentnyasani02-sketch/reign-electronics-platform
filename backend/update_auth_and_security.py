"""
Updates customer storefront for:
1. Prominent, un-clipped "Sign Up" / "Register (+150 Pts)" buttons across header, navbar, topbar, and mobile view.
2. Complete removal of customer-facing Admin Portal links and strict enforcement of admin access control.
"""

import os
import re

ROOT = r"C:\Users\HP\Desktop\EstateAgency\EstateAgency"

def update_main_js():
    js_path = os.path.join(ROOT, "assets", "js", "main.js")
    with open(js_path, "r", encoding="utf-8") as f:
        content = f.read()

    # Enhance updateAuthUI
    old_fn = """window.updateAuthUI = function() {
  const user = window.getLoggedUser();
  const guestContainers = document.querySelectorAll('#auth-guest, #mobile-auth-guest');
  const userContainers = document.querySelectorAll('#auth-user, #mobile-auth-user');

  if (user) {
    guestContainers.forEach(el => el.classList.add('d-none'));
    userContainers.forEach(el => el.classList.remove('d-none'));

    document.querySelectorAll('#user-initials, .mobile-user-initials').forEach(el => el.textContent = user.initials || 'CU');
    document.querySelectorAll('#user-display-name, .mobile-user-name').forEach(el => el.textContent = user.name || 'Valued Customer');
    document.querySelectorAll('#user-display-email, .mobile-user-email').forEach(el => el.textContent = user.email || 'customer@reignshop.com');
  } else {
    guestContainers.forEach(el => el.classList.remove('d-none'));
    userContainers.forEach(el => el.classList.add('d-none'));
  }
};"""

    new_fn = """window.updateAuthUI = function() {
  const user = window.getLoggedUser();
  const guestContainers = document.querySelectorAll('#auth-guest, #mobile-auth-guest');
  const userContainers = document.querySelectorAll('#auth-user, #mobile-auth-user');

  if (user) {
    guestContainers.forEach(el => el.classList.add('d-none'));
    userContainers.forEach(el => el.classList.remove('d-none'));

    document.querySelectorAll('#user-initials, .mobile-user-initials').forEach(el => el.textContent = user.initials || 'CU');
    document.querySelectorAll('#user-display-name, .mobile-user-name').forEach(el => el.textContent = user.name || 'Valued Customer');
    document.querySelectorAll('#user-display-email, .mobile-user-email').forEach(el => el.textContent = user.email || 'customer@reignshop.com');

    // Strict Admin Access Control: NEVER expose admin links to regular customers
    const isAdmin = user.isAdmin === true || ['ADMIN', 'SUPER_ADMIN', 'MANAGER', 'STAFF'].includes((user.role || '').toUpperCase());
    document.querySelectorAll('a[href*="admin/index.html"], a[href*="/admin/"]').forEach(link => {
      if (!isAdmin) {
        link.style.display = 'none';
        link.setAttribute('aria-hidden', 'true');
      } else {
        link.style.display = '';
        link.removeAttribute('aria-hidden');
      }
    });

    const pointsBadge = document.getElementById('user-loyalty-points-badge');
    if (pointsBadge) {
      pointsBadge.textContent = `${user.loyaltyPoints || 150} Pts`;
    }
  } else {
    guestContainers.forEach(el => el.classList.remove('d-none'));
    userContainers.forEach(el => el.classList.add('d-none'));

    // Hide any admin links for guests
    document.querySelectorAll('a[href*="admin/index.html"], a[href*="/admin/"]').forEach(link => {
      link.style.display = 'none';
      link.setAttribute('aria-hidden', 'true');
    });
  }
};"""

    if old_fn in content:
        content = content.replace(old_fn, new_fn)
        print("Updated updateAuthUI in main.js")
    else:
        # Regex replacement if exact whitespace differs
        pattern = r"window\.updateAuthUI\s*=\s*function\(\)\s*\{[\s\S]*?^\};\s*$"
        content = re.sub(pattern, new_fn, content, flags=re.MULTILINE)
        print("Regex-updated updateAuthUI in main.js")

    with open(js_path, "w", encoding="utf-8") as f:
        f.write(content)

def update_main_css():
    css_path = os.path.join(ROOT, "assets", "css", "main.css")
    with open(css_path, "r", encoding="utf-8") as f:
        css = f.read()

    extra_css = """

/* ==============================================================
   PROMINENT SIGN UP CTA & TOP ANNOUNCEMENT BAR
   ============================================================== */
.reign-top-announcement-bar {
  background: #0b0f19;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  font-family: var(--nav-font);
  font-size: 12.5px;
  position: relative;
  z-index: 9999;
}

.reign-top-announcement-bar a {
  transition: opacity 0.2s;
}

.reign-top-announcement-bar a:hover {
  opacity: 0.85;
}

/* Eye-catching high-contrast Sign Up Button */
.btn-auth-signup {
  display: inline-flex !important;
  align-items: center;
  gap: 6px;
  background: linear-gradient(135deg, #f68b1e 0%, #ea580c 100%) !important;
  border: none !important;
  color: #ffffff !important;
  font-family: var(--nav-font);
  font-size: 13.5px !important;
  font-weight: 700 !important;
  padding: 8px 18px !important;
  border-radius: 999px !important;
  cursor: pointer;
  transition: all 0.25s ease;
  white-space: nowrap;
  box-shadow: 0 4px 14px rgba(246, 139, 30, 0.45) !important;
  letter-spacing: 0.3px;
}

.btn-auth-signup:hover {
  background: linear-gradient(135deg, #ea580c 0%, #c2410c 100%) !important;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(246, 139, 30, 0.6) !important;
}

.btn-auth-login {
  display: inline-flex !important;
  align-items: center;
  gap: 5px;
  background: #ffffff !important;
  border: 1.5px solid #e2e8f0 !important;
  color: #0f172a !important;
  font-family: var(--nav-font);
  font-size: 13px !important;
  font-weight: 600 !important;
  padding: 7px 14px !important;
  border-radius: 999px !important;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.btn-auth-login:hover {
  border-color: #f68b1e !important;
  color: #f68b1e !important;
  background: rgba(246, 139, 30, 0.06) !important;
}

@media (max-width: 767px) {
  .header-actions {
    gap: 6px;
  }
  .header-actions .btn-auth-signup {
    padding: 6px 12px !important;
    font-size: 12px !important;
  }
  .header-actions .btn-auth-login {
    padding: 6px 10px !important;
    font-size: 12px !important;
  }
}

@media (max-width: 480px) {
  .header-actions .btn-auth-login {
    display: none !important; /* Hide login on very small phones, keep SIGN UP prominently displayed */
  }
  .header-actions .btn-auth-signup {
    padding: 6px 12px !important;
    font-size: 12px !important;
  }
}
"""
    if "reign-top-announcement-bar" not in css:
        css += extra_css
        with open(css_path, "w", encoding="utf-8") as f:
            f.write(css)
        print("Appended topbar and button styles to main.css")
    else:
        print("main.css already has topbar styles")

def clean_admin_links_from_html_files():
    html_files = [
        "index.html", "about.html", "agents.html", "contact.html",
        "properties.html", "property-single.html", "service-details.html",
        "services.html", "starter-page.html"
    ]

    for fname in html_files:
        fpath = os.path.join(ROOT, fname)
        if not os.path.exists(fpath):
            continue

        with open(fpath, "r", encoding="utf-8") as f:
            html = f.read()

        # 1. Remove admin portal link from mobile drawer
        old_mobile_admin = '<a href="admin/index.html" class="btn btn-sm btn-outline-warning text-start"><i class="bi bi-speedometer2 me-2"></i>Admin Portal</a>'
        new_mobile_auth = '<a href="#" class="btn btn-sm btn-outline-success text-start" onclick="openAuthModal(\'register\')"><i class="bi bi-person-plus-fill me-2"></i>Create New Account (+150 Pts)</a>'
        if old_mobile_admin in html:
            html = html.replace(old_mobile_admin, new_mobile_auth)

        # 2. Remove admin portal link from user dropdown menu
        old_dropdown_admin = '<a href="admin/index.html" class="auth-dropdown-item text-warning fw-semibold"><i class="bi bi-speedometer2"></i> Admin Portal</a>'
        new_dropdown_item = '<a href="#" class="auth-dropdown-item text-success fw-semibold" onclick="openAuthModal(\'register\')"><i class="bi bi-person-plus-fill"></i> Register New Account (+150 Pts)</a>'
        if old_dropdown_admin in html:
            html = html.replace(old_dropdown_admin, new_dropdown_item)

        # 3. Add Top Announcement Bar if missing
        if "reign-top-announcement-bar" not in html and '<header id="header"' in html:
            top_bar = """  <!-- Top Welcome Announcement Bar (Guaranteed Sign Up Visibility) -->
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
  </div>
"""
            html = html.replace('<header id="header"', top_bar + '\n  <header id="header"')

        # 4. Make Get App hide on mobile (< 768px) and Wishlist hide on phones (< 576px)
        html = re.sub(
            r'<a href="downloads/index\.html"\s+class="btn btn-sm text-white',
            '<a href="downloads/index.html" class="btn btn-sm text-white d-none d-md-inline-flex',
            html
        )
        html = re.sub(
            r'<button class="nav-icon-btn position-relative"\s+aria-label="Wishlist"',
            '<button class="nav-icon-btn position-relative d-none d-sm-inline-flex" aria-label="Wishlist"',
            html
        )

        # 5. Add Sign Up item in navmenu if not present
        if 'Sign Up (+150 Pts)</a></li>' not in html and '<li><a href="contact.html">Contact</a></li>' in html:
            signup_menu_item = '<li><a href="contact.html">Contact</a></li>\n          <li><a href="#" onclick="openAuthModal(\'register\'); return false;" class="text-warning fw-bold"><i class="bi bi-gift-fill me-1"></i> Sign Up (+150 Pts)</a></li>'
            html = html.replace('<li><a href="contact.html">Contact</a></li>', signup_menu_item)

        with open(fpath, "w", encoding="utf-8") as f:
            f.write(html)
        print(f"Updated {fname}")

    # Also clean downloads/index.html footer
    dl_path = os.path.join(ROOT, "downloads", "index.html")
    if os.path.exists(dl_path):
        with open(dl_path, "r", encoding="utf-8") as f:
            dl_html = f.read()
        dl_html = dl_html.replace(
            '<a href="/admin/"><i class="fa-solid fa-lock"></i> Go to Admin Portal & POS</a>',
            '<a href="/admin/login.html"><i class="fa-solid fa-lock"></i> Staff Login (Restricted)</a>'
        )
        with open(dl_path, "w", encoding="utf-8") as f:
            f.write(dl_html)
        print("Updated downloads/index.html")

if __name__ == "__main__":
    update_main_js()
    update_main_css()
    clean_admin_links_from_html_files()
    print("Done!")
