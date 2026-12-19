[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory)][string]$KeyStorePath,
    [Parameter(Mandatory)][string]$PasswordFile
)
$ErrorActionPreference = 'Stop'
$repo = 'frank-vpl/CCloud-Android'
$ghPath = (Get-Command gh -CommandType Application -ErrorAction Stop).Source

function Set-CCloudSigningSecret {
    param([string]$Name, [string]$Value)
    $start = New-Object System.Diagnostics.ProcessStartInfo
    $start.FileName = $ghPath
    $start.Arguments = "secret set $Name --repo $repo"
    $start.UseShellExecute = $false
    $start.RedirectStandardInput = $true
    $proc = [System.Diagnostics.Process]::Start($start)
    try {
        $proc.StandardInput.Write($Value)
        $proc.StandardInput.Close()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) { throw "gh secret set $Name" }
    } finally {
        $proc.Dispose()
    }
}

if ($PSCmdlet.ShouldProcess($repo, 'KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD')) {
    $p12 = (Resolve-Path -LiteralPath $KeyStorePath).ProviderPath
    $passFile = (Resolve-Path -LiteralPath $PasswordFile).ProviderPath
    $secret = [IO.File]::ReadAllText($passFile).TrimEnd([char[]]"`r`n")
    try {
        if ([string]::IsNullOrWhiteSpace($secret)) { throw 'KEYSTORE_PASSWORD' }
        $cert = [System.Security.Cryptography.X509Certificates.X509Certificate2]::new(
            $p12, $secret, [System.Security.Cryptography.X509Certificates.X509KeyStorageFlags]::EphemeralKeySet
        )
        $sha = [System.Security.Cryptography.SHA256]::Create()
        try {
            $digest = [System.BitConverter]::ToString($sha.ComputeHash($cert.RawData)).Replace('-', '')
            if (!$cert.HasPrivateKey -or $digest -ne '7F02AA995289DEA011C57AB2C3A56866E3FDCA359946D121D8E38D8971DA966B') {
                throw 'CCloud.p12'
            }
        } finally {
            $sha.Dispose()
            $cert.Dispose()
        }
        Set-CCloudSigningSecret -Name KEYSTORE_BASE64 -Value ([Convert]::ToBase64String([IO.File]::ReadAllBytes($p12)))
        Set-CCloudSigningSecret -Name KEYSTORE_PASSWORD -Value $secret
        Set-CCloudSigningSecret -Name KEY_ALIAS -Value 'CCloud'
        Set-CCloudSigningSecret -Name KEY_PASSWORD -Value $secret
    } finally {
        $secret = $null
    }
}
