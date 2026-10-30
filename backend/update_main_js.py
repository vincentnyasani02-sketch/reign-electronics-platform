import json

with open('clean_products_dump.json', 'r', encoding='utf-8') as f:
    products = json.load(f)

main_js_path = r'C:\Users\HP\Desktop\EstateAgency\EstateAgency\assets\js\main.js'
with open(main_js_path, 'r', encoding='utf-8') as f:
    content = f.read()

fallback_header = '// --- FALLBACK CATALOG FOR INSTANT VISIBILITY UNDER ALL CONDITIONS ---\nwindow.DEFAULT_CATALOG_FALLBACK = '
fallback_json = json.dumps(products, indent=2) + ';\n'

# Find start of DEFAULT_CATALOG_FALLBACK
start_marker = '// --- FALLBACK CATALOG FOR INSTANT VISIBILITY UNDER ALL CONDITIONS ---'
end_marker = '// --- DYNAMIC APK QR CODE ---'

start_idx = content.find(start_marker)
end_idx = content.find(end_marker)

if start_idx != -1 and end_idx != -1:
    new_section = fallback_header + fallback_json + '\n'
    content = content[:start_idx] + new_section + content[end_idx:]
    print("Replaced DEFAULT_CATALOG_FALLBACK successfully.")
else:
    print("Could not find markers in main.js")

# Now check loadCatalogProducts and add Jumia-style sync logic
sync_logic = """
// --- JUMIA-STYLE LIVE CATALOG AUTO-SYNC ---
let currentCatalogVersion = null;

window.checkForCatalogUpdates = async function() {
  try {
    const res = await fetch(`${API_BASE_URL}/products/sync-status`);
    if (res.ok) {
      const data = await res.json();
      if (data.success && data.version && data.version !== currentCatalogVersion) {
        currentCatalogVersion = data.version;
        if (typeof window.loadCatalogProducts === 'function') {
          await window.loadCatalogProducts();
        }
      }
    }
  } catch (err) {
    // Backend unreachable or offline
  }
};

// Periodic heartbeat sync every 20 seconds (when page is active)
setInterval(() => {
  if (document.visibilityState === 'visible') {
    window.checkForCatalogUpdates();
  }
}, 20000);

// Instant check when returning to tab or window gains focus
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible') {
    window.checkForCatalogUpdates();
  }
});
window.addEventListener('focus', () => {
  window.checkForCatalogUpdates();
});

// Broadcast sync across browser tabs when admin makes modifications
window.addEventListener('storage', (e) => {
  if (e.key === 'reign_catalog_sync_timestamp') {
    if (typeof window.loadCatalogProducts === 'function') {
      window.loadCatalogProducts();
    }
  }
});
"""

# Append sync logic before INITIALIZATION ON DOM READY if not already present
if 'checkForCatalogUpdates' not in content:
    init_marker = '// --- 9. INITIALIZATION ON DOM READY ---'
    init_idx = content.find(init_marker)
    if init_idx != -1:
        content = content[:init_idx] + sync_logic + '\n' + content[init_idx:]
        print("Added Jumia-style sync logic to main.js")
    else:
        content += '\n' + sync_logic
        print("Appended Jumia-style sync logic to main.js")

with open(main_js_path, 'w', encoding='utf-8') as f:
    f.write(content)

print(f"Updated {main_js_path} successfully.")
