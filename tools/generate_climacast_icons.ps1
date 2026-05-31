Add-Type -AssemblyName System.Drawing

function New-Dir($path) {
    if (-not (Test-Path $path)) {
        New-Item -ItemType Directory -Force -Path $path | Out-Null
    }
}

function New-Bitmap($width, $height, [bool]$transparent) {
    $bitmap = New-Object System.Drawing.Bitmap $width, $height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    if ($transparent) {
        $graphics.Clear([System.Drawing.Color]::Transparent)
    } else {
        $graphics.Clear([System.Drawing.Color]::Black)
    }
    return @($bitmap, $graphics)
}

function Save-Png($bitmap, $graphics, $path) {
    $graphics.Dispose()
    New-Dir (Split-Path $path -Parent)
    $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}

function Brush($hex) {
    return New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml($hex))
}

function Pen($hex, $width) {
    return New-Object System.Drawing.Pen ([System.Drawing.ColorTranslator]::FromHtml($hex)), $width
}

function Draw-DarkBackground($g, $width, $height) {
    $rect = New-Object System.Drawing.Rectangle 0, 0, $width, $height
    $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush $rect, ([System.Drawing.ColorTranslator]::FromHtml("#020617")), ([System.Drawing.ColorTranslator]::FromHtml("#000000")), 90
    $g.FillRectangle($brush, $rect)
    $brush.Dispose()
}

function Draw-RoundedDarkBackground($g, $size) {
    Draw-DarkBackground $g $size $size
    $glow = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(34, 56, 189, 248))
    $g.FillEllipse($glow, $size * 0.08, $size * 0.03, $size * 0.84, $size * 0.78)
    $glow.Dispose()
}

function Draw-Star($g, $cx, $cy, $scale) {
    $gold = Brush "#FACC15"
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddPolygon(@(
        (New-Object System.Drawing.PointF $cx, ($cy - 26 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 8 * $scale), ($cy - 8 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 27 * $scale), $cy),
        (New-Object System.Drawing.PointF ($cx + 8 * $scale), ($cy + 8 * $scale)),
        (New-Object System.Drawing.PointF $cx, ($cy + 28 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 8 * $scale), ($cy + 8 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 27 * $scale), $cy),
        (New-Object System.Drawing.PointF ($cx - 8 * $scale), ($cy - 8 * $scale))
    ))
    $g.FillPath($gold, $path)
    $path.Dispose()
    $gold.Dispose()
}

function Draw-Cloud($g, $cx, $cy, $scale) {
    $cloud = New-Object System.Drawing.Drawing2D.GraphicsPath
    $cloud.StartFigure()
    $cloud.AddBezier(
        (New-Object System.Drawing.PointF ($cx - 123 * $scale), ($cy + 23 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 106 * $scale), ($cy - 13 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 70 * $scale), ($cy - 25 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 44 * $scale), ($cy - 9 * $scale))
    )
    $cloud.AddBezier(
        (New-Object System.Drawing.PointF ($cx - 44 * $scale), ($cy - 9 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 21 * $scale), ($cy - 73 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 61 * $scale), ($cy - 74 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 80 * $scale), ($cy - 18 * $scale))
    )
    $cloud.AddBezier(
        (New-Object System.Drawing.PointF ($cx + 80 * $scale), ($cy - 18 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 119 * $scale), ($cy - 21 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 148 * $scale), ($cy + 14 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 137 * $scale), ($cy + 50 * $scale))
    )
    $cloud.AddBezier(
        (New-Object System.Drawing.PointF ($cx + 137 * $scale), ($cy + 50 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 72 * $scale), ($cy + 68 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 49 * $scale), ($cy + 70 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 139 * $scale), ($cy + 50 * $scale))
    )
    $cloud.CloseFigure()

    $white = New-Object System.Drawing.Drawing2D.LinearGradientBrush (
        (New-Object System.Drawing.RectangleF ($cx - 145 * $scale), ($cy - 80 * $scale), (290 * $scale), (150 * $scale))
    ), ([System.Drawing.ColorTranslator]::FromHtml("#FFFFFF")), ([System.Drawing.ColorTranslator]::FromHtml("#CFEFFF")), 90
    $g.FillPath($white, $cloud)
    $edge = Pen "#9ED8FF" (2.5 * $scale)
    $g.DrawPath($edge, $cloud)
    $edge.Dispose()
    $white.Dispose()
    $cloud.Dispose()
}

function Draw-CompassLogo($g, $cx, $cy, $scale, [bool]$withShadow) {
    $ring = "#CFEAFF"
    $ringDark = "#06122C"
    $blueTop = [System.Drawing.ColorTranslator]::FromHtml("#24C8FF")
    $blueMid = [System.Drawing.ColorTranslator]::FromHtml("#1177E8")
    $blueDeep = [System.Drawing.ColorTranslator]::FromHtml("#0635A5")
    $navy = "#071A5C"

    $outerR = 194 * $scale
    $sceneR = 148 * $scale

    if ($withShadow) {
        $shadow = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(155, 0, 0, 0))
        $g.FillEllipse($shadow, $cx - $outerR, $cy - $outerR + 18 * $scale, $outerR * 2, $outerR * 2)
        $shadow.Dispose()
    }

    $sceneRect = New-Object System.Drawing.RectangleF ($cx - $sceneR), ($cy - $sceneR), ($sceneR * 2), ($sceneR * 2)
    $sceneBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush $sceneRect, $blueTop, $blueDeep, 90
    $g.FillEllipse($sceneBrush, $sceneRect)
    $sceneBrush.Dispose()

    $clip = New-Object System.Drawing.Drawing2D.GraphicsPath
    $clip.AddEllipse($sceneRect)
    $state = $g.Save()
    $g.SetClip($clip)

    $lower = New-Object System.Drawing.Drawing2D.GraphicsPath
    $lower.AddBezier(
        (New-Object System.Drawing.PointF ($cx - 145 * $scale), ($cy + 59 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 58 * $scale), ($cy + 21 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 58 * $scale), ($cy + 41 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 145 * $scale), ($cy + 10 * $scale))
    )
    $lower.AddLine($cx + 145 * $scale, $cy + 150 * $scale, $cx - 145 * $scale, $cy + 150 * $scale)
    $lower.CloseFigure()
    $lowerBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush $sceneRect, $blueMid, $blueDeep, 90
    $g.FillPath($lowerBrush, $lower)
    $lowerBrush.Dispose()
    $lower.Dispose()

    $sun = Brush "#FACC15"
    $g.FillEllipse($sun, $cx + 62 * $scale, $cy - 103 * $scale, 88 * $scale, 88 * $scale)
    $sun.Dispose()

    Draw-Star $g ($cx - 78 * $scale) ($cy - 82 * $scale) $scale
    Draw-Cloud $g $cx ($cy + 8 * $scale) $scale

    $g.Restore($state)
    $clip.Dispose()

    $innerOutline = Pen $ringDark (8 * $scale)
    $g.DrawEllipse($innerOutline, $sceneRect)
    $innerOutline.Dispose()

    $arcPen = Pen $ring (15 * $scale)
    $arcPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Flat
    $arcPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Flat
    $arcRect = New-Object System.Drawing.RectangleF ($cx - $outerR), ($cy - $outerR), ($outerR * 2), ($outerR * 2)
    $g.DrawArc($arcPen, $arcRect, 204, 70)
    $g.DrawArc($arcPen, $arcRect, 294, 70)
    $g.DrawArc($arcPen, $arcRect, 24, 70)
    $g.DrawArc($arcPen, $arcRect, 114, 70)
    $arcPen.Dispose()

    $tick = Brush $ring
    $g.FillPolygon($tick, @(
        (New-Object System.Drawing.PointF $cx, ($cy - 241 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 14 * $scale), ($cy - 187 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 14 * $scale), ($cy - 187 * $scale))
    ))
    $g.FillPolygon($tick, @(
        (New-Object System.Drawing.PointF $cx, ($cy + 241 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 14 * $scale), ($cy + 187 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 14 * $scale), ($cy + 187 * $scale))
    ))
    $g.FillPolygon($tick, @(
        (New-Object System.Drawing.PointF ($cx - 241 * $scale), $cy),
        (New-Object System.Drawing.PointF ($cx - 187 * $scale), ($cy - 14 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 187 * $scale), ($cy + 14 * $scale))
    ))
    $g.FillPolygon($tick, @(
        (New-Object System.Drawing.PointF ($cx + 241 * $scale), $cy),
        (New-Object System.Drawing.PointF ($cx + 187 * $scale), ($cy - 14 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 187 * $scale), ($cy + 14 * $scale))
    ))
    $tick.Dispose()

    $needleOutline = Pen $navy (11 * $scale)
    $needleOutline.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    $north = @(
        (New-Object System.Drawing.PointF $cx, ($cy - 229 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 50 * $scale), ($cy - 14 * $scale)),
        (New-Object System.Drawing.PointF $cx, ($cy + 20 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 50 * $scale), ($cy - 14 * $scale))
    )
    $south = @(
        (New-Object System.Drawing.PointF $cx, ($cy + 196 * $scale)),
        (New-Object System.Drawing.PointF ($cx - 50 * $scale), ($cy - 14 * $scale)),
        (New-Object System.Drawing.PointF $cx, ($cy + 20 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 50 * $scale), ($cy - 14 * $scale))
    )
    $g.DrawPolygon($needleOutline, $north)
    $g.DrawPolygon($needleOutline, $south)
    $needleOutline.Dispose()

    $northBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush (
        (New-Object System.Drawing.RectangleF ($cx - 52 * $scale), ($cy - 229 * $scale), (104 * $scale), (249 * $scale))
    ), ([System.Drawing.ColorTranslator]::FromHtml("#FFFFFF")), ([System.Drawing.ColorTranslator]::FromHtml("#82D8FF")), 90
    $g.FillPolygon($northBrush, $north)
    $northBrush.Dispose()
    $g.FillPolygon((Brush "#0B3DAD"), $south)
    $g.FillPolygon((Brush "#03165B"), @(
        (New-Object System.Drawing.PointF $cx, ($cy + 20 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 50 * $scale), ($cy - 14 * $scale)),
        (New-Object System.Drawing.PointF $cx, ($cy + 196 * $scale))
    ))
    $g.FillPolygon((Brush "#EAF8FF"), @(
        (New-Object System.Drawing.PointF $cx, ($cy - 214 * $scale)),
        (New-Object System.Drawing.PointF ($cx + 36 * $scale), ($cy - 16 * $scale)),
        (New-Object System.Drawing.PointF $cx, ($cy + 10 * $scale))
    ))
}

function Export-AppIcon($path, $size, [bool]$transparent, [bool]$foregroundOnly, [bool]$rounded) {
    $items = New-Bitmap $size $size $transparent
    $bitmap = $items[0]
    $g = $items[1]

    if (-not $transparent) {
        Draw-RoundedDarkBackground $g $size
    }

    $logoScale = if ($foregroundOnly) { $size / 610 } else { $size / 620 }
    Draw-CompassLogo $g ($size / 2) ($size / 2) $logoScale $true
    Save-Png $bitmap $g $path
}

function Export-Background($path, $size) {
    $items = New-Bitmap $size $size $false
    Draw-RoundedDarkBackground $items[1] $size
    Save-Png $items[0] $items[1] $path
}

function Export-Marketing($path) {
    $size = 2048
    $items = New-Bitmap $size $size $false
    $bitmap = $items[0]
    $g = $items[1]
    Draw-DarkBackground $g $size $size

    Draw-CompassLogo $g 1024 680 1.55 $true

    $font = New-Object System.Drawing.Font "Segoe UI", 172, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
    $subFont = New-Object System.Drawing.Font "Segoe UI", 66, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
    $format = New-Object System.Drawing.StringFormat
    $format.Alignment = [System.Drawing.StringAlignment]::Center
    $whiteBrush = Brush "#FFFFFF"
    $subBrush = Brush "#EAF8FF"
    $g.DrawString("ClimaCast", $font, $whiteBrush, (New-Object System.Drawing.RectangleF 0, 1130, $size, 230), $format)
    $g.DrawString("Weather Compass", $subFont, $subBrush, (New-Object System.Drawing.RectangleF 0, 1665, $size, 110), $format)
    $font.Dispose()
    $subFont.Dispose()
    $format.Dispose()
    $whiteBrush.Dispose()
    $subBrush.Dispose()
    Save-Png $bitmap $g $path
}

$exportDir = "assets/brand/export"
New-Dir $exportDir

Export-AppIcon "$exportDir/climacast_adaptive_foreground_432.png" 432 $true $true $false
Export-Background "$exportDir/climacast_adaptive_background_432.png" 432
Export-AppIcon "$exportDir/climacast_legacy_launcher_512.png" 512 $false $false $true
Export-AppIcon "$exportDir/climacast_play_store_512.png" 512 $false $false $false
Export-AppIcon "$exportDir/climacast_splash_logo_1024.png" 1024 $true $true $false
Export-Marketing "$exportDir/climacast_marketing_logo_2048.png"

$densitySizes = @{
    "mipmap-mdpi" = 48
    "mipmap-hdpi" = 72
    "mipmap-xhdpi" = 96
    "mipmap-xxhdpi" = 144
    "mipmap-xxxhdpi" = 192
}

foreach ($density in $densitySizes.Keys) {
    $size = $densitySizes[$density]
    Export-AppIcon "app/src/main/res/$density/ic_launcher.png" $size $false $false $true
    Export-AppIcon "app/src/main/res/$density/ic_launcher_round.png" $size $false $false $true
}
