from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path('output/pdf/caged');out.mkdir(parents=True,exist_ok=True)
f=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',25)
nf=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial.ttf',23)
pcs={0:'C',2:'D',4:'E',5:'F',7:'G',9:'A',11:'B'}
opens=[40,45,50,55,59,64]
patterns=[('E',[[0,1,3],[0,2,3],[0,2,3],[0,2],[0,1,3],[0,1,3]]),('D',[[1,3,5],[2,3,5],[2,3,5],[2,4,5],[3,5,6],[3,5]]),('C',[[5,7,8],[5,7,8],[5,7],[4,5,7],[5,6,8],[5,7,8]]),('A',[[7,8,10],[7,8,10],[7,9,10],[7,9,10],[8,10],[7,8,10]]),('G',[[10,12,13],[10,12],[9,10,12],[9,10,12],[10,12,13],[10,12,13]])]
pages=[]; previews=[]
for number,(shape,strings) in enumerate(patterns,1):
 lo=min(map(min,strings)); hi=max(map(max,strings)); top=370;step=68
 h=top+(hi-lo+1)*step
 im=Image.new('RGB',(576,h),'white');d=ImageDraw.Draw(im)
 def text(pos,t,font=f,fill='black',large=False):
  size=(300,48) if large else (64,64)
  layer=Image.new('RGBA',size,(0,0,0,0))
  ImageDraw.Draw(layer).text((size[0]/2,size[1]/2),t,font=font,fill=fill,anchor='mm')
  layer=layer.transpose(Image.Transpose.ROTATE_270)
  im.paste(layer,(int(pos[0]-layer.width/2),int(pos[1]-layer.height/2)),layer)
 text((285,155),f'Mİ FRİGYEN · {number} · {shape}',large=True)
 xs=[104+i*82 for i in range(6)]
 for x,m in zip(xs,opens):
  text((x,top-65),pcs[m%12])
  d.line((x,top-32,x,top+(hi-lo)*step+34),fill='black',width=2)
 for fret in range(lo,hi+1):
  y=top+(fret-lo)*step
  text((48,y),str(fret),nf)
  d.line((xs[0],y+34,xs[-1],y+34),fill='black',width=2)
 if lo>0:d.line((xs[0],top-34,xs[-1],top-34),fill='black',width=2)
 else:d.line((xs[0],top+34,xs[-1],top+34),fill='black',width=5)
 for x,m,frets in zip(xs,opens,strings):
  for fret in frets:
   pc=(m+fret)%12;assert pc in pcs
   y=top+(fret-lo)*step;root=pc==4
   d.ellipse((x-23,y-23,x+23,y+23),fill='black' if root else 'white',outline='black',width=2)
   text((x,y),pcs[pc],fill='white' if root else 'black')
 assert {pcs[(m+fr)%12] for m,fs in zip(opens,strings) for fr in fs}==set(pcs.values())
 im=im.convert('1',dither=Image.Dither.NONE)
 name=f'mi-frigyen-caged-{number}-{shape.lower()}'
 im.save(out/(name+'.png'),dpi=(203,203))
 paper=Image.new('RGB',(639,h),'white');paper.paste(im,(31,0))
 paper.save(out/(name+'.pdf'),resolution=203);pages.append(paper)
 previews.append(im.convert('RGB'))
pages[0].save(out/'mi-frigyen-5-caged-80mm.pdf',resolution=203,save_all=True,append_images=pages[1:])
preview=Image.new('RGB',(576*5,max(i.height for i in previews)),'white')
for n,im in enumerate(previews):preview.paste(im,(n*576,0))
preview.save(out/'mi-frigyen-5-caged-onizleme.png')
print('5 diagrams, all pitches checked; 5-page 80 mm PDF created.')
