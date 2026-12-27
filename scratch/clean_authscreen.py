path = r'ReignAndroidApp/app/src/main/java/com/reign/electronics/ui/screens/AuthScreen.kt'
with open(path, 'r', encoding='utf-8') as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if '// Social login divider & buttons' in line:
        skip = True
        continue
    if skip and 'text = "New to Reign? "' in line:
        # Step back to include the Row( header
        skip = False
        # The Row was skipped, let's add it back properly
        new_lines.append('                    Row(\n')
        new_lines.append('                        modifier = Modifier.fillMaxWidth(),\n')
        new_lines.append('                        horizontalArrangement = Arrangement.Center,\n')
        new_lines.append('                        verticalAlignment = Alignment.CenterVertically\n')
        new_lines.append('                    ) {\n')

    if '// Social signup divider & buttons' in line:
        skip = True
        continue
    if skip and 'text = "Already have an account? "' in line:
        skip = False
        new_lines.append('                    Row(\n')
        new_lines.append('                        modifier = Modifier.fillMaxWidth(),\n')
        new_lines.append('                        horizontalArrangement = Arrangement.Center,\n')
        new_lines.append('                        verticalAlignment = Alignment.CenterVertically\n')
        new_lines.append('                    ) {\n')

    if not skip:
        new_lines.append(line)

print(f"Original lines: {len(lines)}, new lines: {len(new_lines)}")
with open(path, 'w', encoding='utf-8') as f:
    f.writelines(new_lines)
print("Updated AuthScreen.kt successfully.")
