path = r'ReignAndroidApp/app/src/main/java/com/reign/electronics/ui/screens/AuthScreen.kt'
with open(path, 'r', encoding='utf-8') as f:
    c = f.read()

target1 = '''                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            text = "New to Reign? ",'''

repl1 = '''                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New to Reign? ",'''

target2 = '''                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            text = "Already have an account? ",'''

repl2 = '''                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Already have an account? ",'''

c = c.replace(target1, repl1)
c = c.replace(target2, repl2)

with open(path, 'w', encoding='utf-8') as f:
    f.write(c)
print('Fixed successfully!')
