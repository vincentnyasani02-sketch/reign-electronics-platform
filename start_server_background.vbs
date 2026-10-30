Dim WshShell, fso, scriptDir, backendDir
Set WshShell = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
scriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
backendDir = scriptDir & "\backend"

WshShell.CurrentDirectory = backendDir
WshShell.Run Chr(34) & backendDir & "\.venv\Scripts\python.exe" & Chr(34) & " wsgi.py", 0, False
Set WshShell = Nothing
Set fso = Nothing
