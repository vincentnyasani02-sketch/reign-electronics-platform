import os
import re

files = [
    'about.html', 'agents.html', 'contact.html', 'properties.html',
    'property-single.html', 'service-details.html', 'services.html', 'starter-page.html'
]

pattern = re.compile(r'\s*<div class="auth-divider">[\s\S]*?</div>\s*<div class="auth-social-row">[\s\S]*?</div>', re.MULTILINE)

for f in files:
    path = os.path.join('EstateAgency', f)
    if not os.path.exists(path):
        continue
    with open(path, 'r', encoding='utf-8') as fp:
        content = fp.read()
    
    matches = pattern.findall(content)
    print(f, 'found matches:', len(matches))
    if matches:
        new_content = pattern.sub('', content)
        with open(path, 'w', encoding='utf-8') as fp:
            fp.write(new_content)
        print(f, 'cleaned successfully.')
