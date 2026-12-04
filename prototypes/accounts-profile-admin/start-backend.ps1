$ErrorActionPreference='Stop'
$project=$PSScriptRoot
$localJdk=Get-ChildItem -LiteralPath "$project\.tools\java" -Directory -ErrorAction SilentlyContinue|Select-Object -First 1
$localMaven=Get-ChildItem -LiteralPath "$project\.tools" -Directory -Filter 'apache-maven-*' -ErrorAction SilentlyContinue|Select-Object -First 1
if($localJdk){$env:JAVA_HOME=$localJdk.FullName;$env:PATH="$env:JAVA_HOME\bin;$env:PATH"}
$maven=if($localMaven){Join-Path $localMaven.FullName 'bin\mvn.cmd'}else{'mvn.cmd'}
Push-Location "$project\backend"
try{& $maven "-Dmaven.repo.local=$project\.tools\m2" spring-boot:run;if($LASTEXITCODE -ne 0){throw 'Backend stopped with an error.'}}finally{Pop-Location}