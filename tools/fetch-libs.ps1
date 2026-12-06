<#
.SYNOPSIS
  Downloads the Litematica and MaLiLib builds that match the Minecraft version of the current
  branch (gradle.properties -> minecraft_version) into libs/.

.DESCRIPTION
  Both libraries are compiled against but not bundled. Run this once after cloning, and again
  after switching to another version branch.
#>
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$properties = Get-Content (Join-Path $root "gradle.properties")
$mc = ($properties | Select-String -Pattern '^minecraft_version=(.+)$').Matches.Groups[1].Value.Trim()
if (-not $mc) { throw "minecraft_version missing from gradle.properties" }

$libs = Join-Path $root "libs"
New-Item -ItemType Directory -Force $libs | Out-Null

$headers = @{ "User-Agent" = "litebettica-build/1.0 (github.com/abelian2E47/Litebettica)" }

# The Minecraft version has to be a whole dash separated token of the file name: a plain
# substring test would keep "litematica-1.21.4-0.21.4.jar" on a 1.21 branch.
$versionToken = [regex]::Escape($mc)

foreach ($slug in @("litematica", "malilib")) {
	Get-ChildItem $libs -Filter "$slug-*.jar" -ErrorAction SilentlyContinue |
		Where-Object { $_.Name -notmatch "(^|-)($versionToken)(-|$)" } |
		Remove-Item -Force

	$query = 'https://api.modrinth.com/v2/project/' + $slug + '/version?game_versions=%5B%22' + $mc + '%22%5D&loaders=%5B%22fabric%22%5D'
	$versions = Invoke-RestMethod -Uri $query -Headers $headers
	if (-not $versions -or $versions.Count -eq 0) {
		Write-Warning "$slug has no Fabric build for Minecraft $mc"
		continue
	}

	$file = ($versions[0].files | Where-Object { $_.primary } | Select-Object -First 1)
	if (-not $file) { $file = $versions[0].files[0] }
	$target = Join-Path $libs $file.filename

	if (Test-Path $target) {
		Write-Host "have     $($file.filename)"
	} else {
		Invoke-WebRequest -Uri $file.url -OutFile $target -Headers $headers
		Write-Host "fetched  $($file.filename)"
	}
}

Write-Host ""
Write-Host "libs/ is ready for Minecraft $mc"
