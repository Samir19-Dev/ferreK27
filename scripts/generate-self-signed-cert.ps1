param(
    [string]$CommonName = "localhost",
    [int]$Days = 365
)

$ErrorActionPreference = "Stop"
$destino = Join-Path (Split-Path -Parent $PSScriptRoot) "certs"
New-Item -ItemType Directory -Force -Path $destino | Out-Null

Write-Host "Generando certificado autofirmado para $CommonName en $destino ..."
docker run --rm -v "${destino}:/certs" alpine/openssl req -x509 -nodes -newkey rsa:2048 `
    -days $Days -keyout /certs/privkey.pem -out /certs/fullchain.pem `
    -subj "/CN=$CommonName" -addext "subjectAltName=DNS:$CommonName,IP:127.0.0.1"

Write-Host "Listo: certs/fullchain.pem y certs/privkey.pem"
Write-Host "Recuerda que un certificado autofirmado es solo para pruebas locales."
