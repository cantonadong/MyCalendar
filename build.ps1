param([string]$Sdk=$env:ANDROID_HOME,[string]$Jdk=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:JAVA_HOME=$Jdk
$env:Path="$Jdk\bin;$env:Path"
$bt=Join-Path $Sdk 'build-tools\36.0.0'
$android=Join-Path $Sdk 'platforms\android-36\android.jar'
function Run($exe,$arguments){ & $exe @arguments; if($LASTEXITCODE){throw "$exe failed ($LASTEXITCODE)"} }
$out=Join-Path $PSScriptRoot 'build'
New-Item -Force -Type Directory "$out/classes","$out/dex" | Out-Null
# Embed the offline snapshot so cold start does not depend on Android asset discovery.
$generated=Join-Path $out 'BundledHolidays.java'
$cases=foreach($file in Get-ChildItem app/src/main/assets/holidays -Filter *.json){
    $encoded=[Convert]::ToBase64String([IO.File]::ReadAllBytes($file.FullName))
    'case "'+$file.BaseName+'": value="'+$encoded+'"; break;'
}
$source=@("package com.cantonadong.mycalendar;", "final class BundledHolidays {", "static String get(String key){String value; switch(key){")+$cases+@("default: throw new IllegalArgumentException(key);}", "return new String(android.util.Base64.decode(value,0),java.nio.charset.StandardCharsets.UTF_8);}}")
[IO.File]::WriteAllLines($generated,$source,[Text.Encoding]::ASCII)
$sources=@($generated)+@(Get-ChildItem app/src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
Run javac (@('-encoding','UTF-8','--release','8','-classpath',$android,'-d',"$out/classes")+$sources)
Run jar @('cf',"$out/classes.jar",'-C',"$out/classes",'.')
Run "$bt/d8.bat" @('--min-api','26','--lib',$android,'--output',"$out/dex","$out/classes.jar")
Run "$bt/aapt2.exe" @('compile','--dir','app/src/main/res','-o',"$out/res.zip")
Run "$bt/aapt2.exe" @('link','-A','app/src/main/assets/licenses',"$out/res.zip",'-I',$android,'--manifest','app/src/main/AndroidManifest.xml','-o',"$out/base.apk")
Run jar @('uf',"$out/base.apk",'-C',"$out/dex",'classes.dex')
Run "$bt/zipalign.exe" @('-f','4',"$out/base.apk","$out/aligned.apk")
# One signing key shared through git, so an APK built on any computer installs over the
# previous one and keeps the app's data (a different key forces uninstall, which wipes it).
# Never generate or swap the key here: see CLAUDE.md. A missing key means the repo is not synced.
$key=Join-Path $PSScriptRoot 'signing/mycalendar.jks'
if(!(Test-Path $key)){throw "signing/mycalendar.jks is missing: run git pull first. Do not create a new key (see CLAUDE.md)."}
Run "$bt/apksigner.bat" @('sign','--ks',$key,'--ks-pass','pass:android','--out',"$out/MyCalendar.apk","$out/aligned.apk")
Run "$bt/apksigner.bat" @('verify',"$out/MyCalendar.apk")
