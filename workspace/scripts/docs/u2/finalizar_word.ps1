# Actualiza en Word los campos (SEQ, PAGEREF), las tablas de contenido y la paginación de los DOCX dados, los guarda
# y, si se indica -PdfDir, exporta un PDF de cada uno para la revisión visual.
param([Parameter(Mandatory)][string[]]$Files, [string]$PdfDir)
$w = New-Object -ComObject Word.Application
$w.Visible = $false; $w.DisplayAlerts = 0
try {
    foreach ($f in $Files) {
        $d = $w.Documents.Open((Resolve-Path $f).Path, $false, $false)
        $d.Repaginate()
        foreach ($s in $d.StoryRanges) { [void]$s.Fields.Update() }
        foreach ($t in $d.TablesOfContents) { [void]$t.Update() }
        foreach ($t in $d.TablesOfFigures) { [void]$t.Update() }
        $d.Repaginate()
        [void]$d.Fields.Update()  # números de página de los PAGEREF tras la paginación final
        $d.Save()
        if ($PdfDir) { $d.ExportAsFixedFormat((Join-Path $PdfDir ([IO.Path]::GetFileNameWithoutExtension($f) + '.pdf')), 17) }
        $d.Close(0)
        Write-Output "OK $f"
    }
} finally { $w.Quit() }
