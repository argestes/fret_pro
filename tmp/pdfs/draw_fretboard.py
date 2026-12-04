from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
out=Path('output/pdf')
w,h=576,1568
im=Image.new('RGB',(w,h),'white'); d=ImageDraw.Draw(im)
f=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',25)
nf=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial.ttf',23)
def text_sideways(pos, text, font, fill):
    layer=Image.new('RGBA',(64,64),(0,0,0,0))
    ImageDraw.Draw(layer).text((32,32),text,font=font,fill=fill,anchor='mm')
    layer=layer.transpose(Image.Transpose.ROTATE_270)
    im.paste(layer,(int(pos[0])-32,int(pos[1])-32),layer)

xs=[104+i*82 for i in range(6)]
top=96; step=63
for x in xs: d.line((x,top,x,top+22*step),fill='black',width=2)
for fret in range(23):
    y=top+fret*step
    if fret:
        edge=y-step//2
        d.line((xs[0],edge,xs[-1],edge),fill='black',width=4 if fret==1 else 2)
    text_sideways((48,y),str(fret),nf,'black')
d.line((xs[0],top+22*step+step//2,xs[-1],top+22*step+step//2),fill='black',width=2)
pcs={0:'C',2:'D',4:'E',5:'F',7:'G',9:'A',11:'B'}
open_notes=[40,45,50,55,59,64]
count=0
for x,midi in zip(xs,open_notes):
    text_sideways((x,32),pcs[midi%12],f,'black')
    for fret in range(23):
        pc=(midi+fret)%12
        if pc not in pcs: continue
        y=top+fret*step; root=pc==4; r=23
        d.ellipse((x-r,y-r,x+r,y+r),fill='black' if root else 'white',outline='black',width=2)
        text_sideways((x,y),pcs[pc],f,'white' if root else 'black')
        count+=1
title=Image.new('RGBA',(220,46),(0,0,0,0))
ImageDraw.Draw(title).text((110,23),'Mİ FRİGYEN',font=f,fill='black',anchor='mm')
title=title.transpose(Image.Transpose.ROTATE_270)
headed=Image.new('RGB',(w,h+250),'white')
headed.paste(im,(0,250))
headed.paste(title,((w-title.width)//2,15),title)
im=headed
h=im.height
im=im.convert('1',dither=Image.Dither.NONE)
im.save(out/'mi-frigyen-576px.png',dpi=(203,203))
# 80 mm paper, centered 576-dot print area.
paper=Image.new('RGB',(round(80/25.4*203),h),'white')
paper.paste(im,((paper.width-w)//2,0))
paper.save(out/'mi-frigyen-80mm.pdf',resolution=203)
assert set(im.getdata()) <= {0,255}
assert [pcs[(40+i)%12] for i in (0,1,3,5,7,8,10,12)]==['E','F','G','A','B','C','D','E']
print(f'{w}x{h}, {count} notes; PDF {paper.width/203*25.4:.2f} x {h/203*25.4:.2f} mm')
