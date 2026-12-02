"""Prepare Android adaptive icon from existing user-provided artwork.
No redraw of the central artwork. Extend its colors behind the launcher mask.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

res=Path("app/src/main/res")
src=Image.open(res/"drawable-xxhdpi/sexy_data_icons.webp").convert("RGB")
w,h=src.size
# Original image contains a rounded colored square on a white photographic mat.
# Crop only the surrounding mat; keep the central composition in the safe region.
crop=src.crop((round(w*.09),round(h*.09),round(w*.91),round(h*.91))).resize((264,264),Image.Resampling.LANCZOS)
size=432
# Full-bleed color field, sampled from the artwork, so the mask has no white corners.
left=crop.getpixel((14,132));right=crop.getpixel((249,132))
field=Image.new("RGB",(size,size))
field.putdata([tuple(round(left[k]*(1-x/(size-1))+right[k]*x/(size-1)) for k in range(3)) for y in range(size) for x in range(size)])
# Keep the central native artwork, discard the existing rounded-square corners.
mask=Image.new("L",(264,264))
ImageDraw.Draw(mask).rounded_rectangle((0,0,263,263),radius=55,fill=255)
mask=mask.filter(ImageFilter.GaussianBlur(2))
field.paste(crop,(84,84),mask)
dest=res/"drawable-nodpi"
dest.mkdir(exist_ok=True)
field.save(dest/"launcher_full_bleed.png")
print("Adaptive launcher layer:",field.size)
