Dim WshShell, fso, scriptDir, backendDir
Set WshShell = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
scriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
backendDir = scriptDir & "\backend"

' 1. Start Waitress Production Backend silently
WshShell.CurrentDirectory = backendDir
WshShell.Run Chr(34) & backendDir & "\.venv\Scripts\python.exe" & Chr(34) & " wsgi.py", 0, False

' 2. Wait 3 seconds for server initialization
WScript.Sleep 3000

' 3. Start Self-Healing Cloudflare Tunnel silently
WshShell.CurrentDirectory = scriptDir
WshShell.Run "python run_tunnel_service.py", 0, False

Set WshShell = Nothing
Set fso = Nothing
