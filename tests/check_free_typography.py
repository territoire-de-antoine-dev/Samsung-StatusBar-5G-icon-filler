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
assert 'for(int[] stroke:LEFT_STROKES)' in src
assert '{72,-3,51,19}' in src and '{42,34,68,19}' in src
assert '{0,73,84,19}' in src and '{30,108,68,19}' in src
assert 'LEFT_UNIT=CAP/132f' in src
assert 'strip.op(' in src and 'fittedLeftOffset(main.shapes.get(0))' in src
assert 'speedLeft?leftTextOffset+SPEED_GAP+speedPlus.width' in src
print("Restored typography and speed glyph source guards passed")
