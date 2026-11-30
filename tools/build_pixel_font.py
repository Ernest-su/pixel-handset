"""Generate the LCD font from the SC face of Noto Sans CJK Regular (OFL-1.1)."""
import argparse
from pathlib import Path

from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
from PIL import Image, ImageDraw, ImageFont


def make_glyph(font, char, width):
    size = 16
    bitmap = Image.new("L", (width, size))
    ImageDraw.Draw(bitmap).text((0, 13), char, font=font, fill=255, anchor="ls")
    pen = TTGlyphPen(None)
    for row in range(size):
        col = 0
        while col < width:
            if bitmap.getpixel((col, row)) < 85:
                col += 1
                continue
            start = col
            while col < width and bitmap.getpixel((col, row)) >= 85:
                col += 1
            bottom = (12 - row) * 64
            pen.moveTo((start * 64, bottom))
            pen.lineTo((start * 64, bottom + 64))
            pen.lineTo((col * 64, bottom + 64))
            pen.lineTo((col * 64, bottom))
            pen.closePath()
    return pen.glyph()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--face", type=int, default=2)
    parser.add_argument("--output", type=Path, default=Path(
        "composeApp/src/commonMain/composeResources/font/lcd_pixel.ttf"
    ))
    args = parser.parse_args()
    font = ImageFont.truetype(str(args.source), size=16, index=args.face)
    lcd_text = (
        "阿福白小鱼陈满方一诺林鹿宋星河许清风周禾"
        "电话本设置查看新增联系人编辑删除模拟拨号菜单功能列表选项"
        "为空姓名保存取消确定请输入和有效失败重试挂断语音播报开关"
        "正在初始化中文已就绪安装离线使用系统：？▂▃▅▰"
    )
    points = sorted(set(range(32, 127)) | set(map(ord, lcd_text)))
    cmap = {code: f"uni{code:04X}" for code in points}
    glyphs = {".notdef": TTGlyphPen(None).glyph()}
    metrics = {".notdef": (1024, 0)}
    for code, name in cmap.items():
        width = 9 if code < 127 else 16
        glyph = make_glyph(font, chr(code), width)
        glyph.recalcBounds(None)
        glyphs[name] = glyph
        metrics[name] = (width * 64, glyph.xMin if glyph.numberOfContours else 0)
    builder = FontBuilder(1024, isTTF=True)
    builder.setupGlyphOrder(list(glyphs))
    builder.setupCharacterMap(cmap)
    builder.setupGlyf(glyphs)
    builder.setupHorizontalMetrics(metrics)
    builder.setupHorizontalHeader(ascent=832, descent=-192)
    builder.setupNameTable({
        "familyName": "Handset LCD Pixel", "styleName": "Regular",
        "fullName": "Handset LCD Pixel Regular", "psName": "HandsetLCDPixel-Regular",
        "uniqueFontIdentifier": "HandsetLCDPixel-Regular-1.0",
        "copyright": "Copyright 2014–2021 Adobe and Google. Derived from Noto Sans CJK.",
        "licenseDescription": "SIL Open Font License 1.1",
        "licenseInfoURL": "https://openfontlicense.org/",
    })
    builder.setupOS2(sTypoAscender=832, sTypoDescender=-192,
                     sTypoLineGap=0, usWinAscent=832, usWinDescent=192)
    builder.setupPost()
    builder.setupMaxp()
    builder.font["head"].created = 3866918400
    builder.font["head"].modified = 3866918400
    builder.font.recalcTimestamp = False
    builder.save(args.output)


if __name__ == "__main__":
    main()
