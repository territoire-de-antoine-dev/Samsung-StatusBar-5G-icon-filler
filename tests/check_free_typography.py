from pathlib import Path
src=Path("app/src/main/java/com/demo/boldneticons/FreeGlyph.java").read_text()
assert 'Typeface.create("sans-serif",Typeface.BOLD)' in src
assert 'p.getTextPath(' in src
assert 'raw.transform(mat)' in src
assert 'main=new Line(label,CAP,GAP)' in src
assert 'String label=speed?"5G":FreePack.text(key)' in src
assert 'float x=plusX+speedPlus.width+SPEED_GAP' in src
assert src.count('canvas.drawRoundRect(')==3
assert 'CAP=10f, HEIGHT=16f, GAP=.55f, PAD=.4f' in src
assert 'Paint.Style.STROKE' not in src
assert 'if(speedLeft)label="5G"' in src
assert src.count('drawSpeedStroke(canvas,')==4
assert 'speedLeft?2*SPEED_GAP+speedPlus.width+LEFT_SPEED_WIDTH' in src
print("Restored typography and speed glyph source guards passed")
