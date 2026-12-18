"""Draw the launcher from original procedurally defined shapes."""
from PIL import Image, ImageDraw
from pathlib import Path
import numpy as np
res=Path(__file__).resolve().parents[1]/'app/src/main/res'
root=res/'drawable'
w=1024
y,x=np.mgrid[0:w,0:w]/w
def grad(top,bottom,t):
    a=np.array(top);b=np.array(bottom)
    return Image.fromarray(np.uint8(a+(b-a)*np.clip(t[:,:,None],0,1))).convert('RGBA')
back=grad([17,58,113],[14,176,185],y-.2*x)
def oval(canvas,coords,color):
    ImageDraw.Draw(canvas).ellipse(coords,fill=color)
def shape(canvas,p,start,*arcs):
    a=np.array(start)
    path=[start]
    for arc in arcs:
        b,c,d=np.reshape(arc,(3,2))
        for t in np.linspace(0,1,76):
            path.append(tuple(((1-t)**3*a+3*(1-t)**2*t*b+3*(1-t)*t*t*c+t**3*d).astype(int)))
        a=d
    ImageDraw.Draw(canvas).polygon(path,fill=p)
shape(back,'#068699',(20,696),(381,890,736,467,1030,698),(1024,1024,1012,1024,1001,1024),(24,1024,6,967,20,696))
shape(back,'#085677',(-2,693),(346,567,632,1006,1024,717),(1024,1024,1024,1024,1002,1024),(0,1024,0,1024,-2,693))
circle=Image.new('L',(w,w))
oval(circle,(0,0,1023,1023),255)
base=back.copy();base.putalpha(circle)
fish=grad([235,255,255],[39,178,223],(y-.31)*2.8)
mask=Image.new('L',(w,w))
shape(mask,255,(169,529),(189,330,515,322,695,495),(746,535,789,510,788,461),
    (714,453,676,396,694,323),(754,345,796,367,813,414),(841,358,893,373,915,370),
    (903,430,881,462,829,470),(817,649,666,660,585,702),(394,788,144,713,169,529))
fish.putalpha(mask)
shape(fish,'#E0FBF7',(185,605),(296,675,495,633,661,583),(701,571,733,563,802,547),
    (755,637,636,683,585,702),(435,767,246,745,185,605))
fish.putalpha(mask)
shape(fish,'#1885B4',(478,608),(554,596,582,698,643,722),(561,769,479,684,478,608))
oval(fish,(310,509,379,581),'#0A2D51')
oval(fish,(325,518,347,540),'#FFFFFF')
oval(fish,(285,584,338,599),'#FFAB93')
for a,b,r in [(446,432,10),(480,452,8),(502,426,5),(539,453,6),(353,301,28),(399,236,17)]:
    oval(fish,(a-r,b-r,a+r,b+r),'#DDF9FF')
for a,b,r in [(563,264,60),(251,359,21)]:
    ImageDraw.Draw(fish).polygon([(a,b-r),(a+r*.24,b-r*.21),(a+r*.82,b),(a+r*.24,b+r*.21),(a,b+r),(a-r*.24,b+r*.21),(a-r*.82,b),(a-r*.24,b-r*.21)],fill='#FFE19F')
for i,layer in enumerate((base,fish)):
    layer.save(root/f'icon_3d_layer_{i}.png')
    m=Image.new('RGBA',(w,w),'white')
    m.putalpha(layer.getchannel('A'))
    m.save(root/f'icon_3d_sdf_{i}.png')
Image.alpha_composite(base,fish).save(res/'mipmap-xxxhdpi/ic_spatial_launcher.png')
Image.alpha_composite(back,fish).save(root/'ic_launcher_foreground.png')
