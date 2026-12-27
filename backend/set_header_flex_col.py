import glob

for fpath in glob.glob(r"C:\Users\HP\Desktop\EstateAgency\EstateAgency\*.html"):
    with open(fpath, "r", encoding="utf-8") as f:
        content = f.read()
    
    content = content.replace(
        'class="header p-0 d-flex align-items-center fixed-top"',
        'class="header p-0 d-flex flex-column fixed-top"'
    )
    content = content.replace(
        'class="header d-flex align-items-center fixed-top"',
        'class="header p-0 d-flex flex-column fixed-top"'
    )
    
    with open(fpath, "w", encoding="utf-8") as f:
        f.write(content)

print("Headers updated to flex-column!")
