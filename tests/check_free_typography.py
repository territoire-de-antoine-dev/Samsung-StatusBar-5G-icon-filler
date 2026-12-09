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
assert 'for(int i=0;i<LEFT_STROKES.length;i++)' in src
assert 'LEFT_RIGHT_GAPS={.60f,.90f,1.10f,.80f}' in src
assert 'x+leftStrokeX[i]' in src
assert 'positions[i]=-LEFT_RIGHT_GAPS[i]-LEFT_STROKES[i][2]*LEFT_UNIT' in src
assert '{72,-3,51,19}' in src and '{42,34,68,19}' in src
assert '{0,73,84,19}' in src and '{30,108,68,19}' in src
assert 'LEFT_UNIT=CAP/132f' in src
assert 'fittedLeftOffset(leftStrokeX)' in src and 'Region strip' not in src
# Verify every stroke ends left of the digit, and the third is longest and starts farthest left.
lengths=[51,68,84,68]
gaps=[.60,.90,1.10,.80]
starts=[-gap-length*10/132 for gap,length in zip(gaps,lengths)]
assert min(gaps)>=.60 and starts.index(min(starts))==2 and starts[3]>starts[2]
assert all(x+length*10/132<=-.59 for x,length in zip(starts,lengths))
assert 'speedLeft?leftTextOffset+SPEED_GAP+speedPlus.width' in src
print("Restored typography and speed glyph source guards passed")
