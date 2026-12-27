path = r"C:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\data\repository\ProductRepository.kt"

with open(path, "r", encoding="utf-8") as f:
    text = f.read()

target = '''        mapOf(
            "6kg" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "13kg" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "50kg" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "ProGas" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "K-Gas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "TotalEnergies" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "Afrigas" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80"
        )'''

replacement = '''        mapOf(
            "6kg" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "13kg" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "50kg" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "ProGas" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "K-Gas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "TotalEnergies" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "Afrigas" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "Rubis" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "LakeGas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "regulator" to "https://upload.wikimedia.org/wikipedia/commons/9/92/Regulator%2CLPG%2CTamil_Nadu467.jpg",
            "hose" to "https://upload.wikimedia.org/wikipedia/commons/d/d8/Propane_torch_with_handle_and_hose_in_Tuntorp_1.jpg",
            "clamps" to "https://upload.wikimedia.org/wikipedia/commons/5/5a/Two_spring_Hose_Clamps_-_small.jpg",
            "burner" to "https://upload.wikimedia.org/wikipedia/commons/b/b6/Portable_propane_butane_burner-head-03.jpg"
        )'''

# Normalize line endings
text_norm = text.replace('\r\n', '\n')
target_norm = target.replace('\r\n', '\n')
replacement_norm = replacement.replace('\r\n', '\n')

if target_norm in text_norm:
    text_norm = text_norm.replace(target_norm, replacement_norm)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text_norm)
    print("SUCCESS: Updated ProductRepository.kt lpgCylinderImages!")
else:
    print("ERROR: Target block not found in ProductRepository.kt")
