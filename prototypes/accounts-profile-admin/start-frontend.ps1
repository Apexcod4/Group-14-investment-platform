$ErrorActionPreference='Stop'
Push-Location "$PSScriptRoot\frontend"
try{if(!(Test-Path -LiteralPath 'node_modules')){npm.cmd ci;if($LASTEXITCODE -ne 0){throw 'Dependency installation failed.'}};npm.cmd run dev}finally{Pop-Location}