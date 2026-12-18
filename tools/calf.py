"""Original juvenile blue whale. Generate with Python 3, numpy, Pillow.
x points tailward, y dorsal. 1 unit = 1 straight body length.
The last field identifies rigid head detail, eyelids and pectoral fins.
"""
from pathlib import Path
import numpy as np, struct
from PIL import Image
from math import sin,cos,pi,sqrt
out=Path(__file__).resolve().parents[1]/'app/src/main/assets'
verts=[]; indices=[]
def section(n,m,func,reverse=False):
    base=len(verts)
    p=np.array([[func(i/n,2*pi*j/m) for j in range(m+1)] for i in range(n+1)])
    coords=p[:,:,:3]
    tang=np.roll(coords[:,:-1],-1,axis=1)-np.roll(coords[:,:-1],1,axis=1)
    normals=np.cross(np.concatenate([tang,tang[:,0:1]],axis=1),np.gradient(coords,axis=0))
    normals/=np.maximum(1e-12,np.linalg.norm(normals,axis=2,keepdims=True))
    if reverse: normals*=-1
    verts.extend(np.concatenate([coords,normals,p[:,:,3:]],axis=-1).reshape(-1,9))
    for i in range(n):
        for j in range(m):
            a=base+i*(m+1)+j
            b=a+m+1
            f=[a,a+1,b,b,a+1,b+1]
            indices.extend(f[::-1] if reverse else f)

# Distance along the spine, top, underside, half-width.
stations=np.array([
[0,.019,.018,.001],[.003,.026,.006,.018],[.012,.032,-.005,.037],
[.032,.037,-.022,.053],[.08,.044,-.045,.069],[.15,.056,-.069,.079],
[.21,.074,-.081,.085],[.27,.086,-.087,.088],[.34,.091,-.089,.087],
[.43,.085,-.084,.079],[.56,.068,-.067,.061],[.68,.048,-.048,.040],
[.78,.033,-.031,.021],[.87,.022,-.020,.012],[.906,.014,-.013,.014],
[.938,.007,-.007,.021],[.955,.001,-.001,.002]])
def profile(x):
    i=min(np.searchsorted(stations[:,0],x,side='right')-1,len(stations)-2)
    a,b,c,d=stations[max(i-1,0)],stations[i],stations[i+1],stations[min(i+2,len(stations)-1)]
    h=c[0]-b[0]; t=(x-b[0])/h
    return (b+(c-b)*t*t*(3-2*t)+h*t*(1-t)*((1-t)*(c-a)/(c[0]-a[0])-t*(d-b)/(d[0]-b[0])))[1:]
def skin(u,a):
    x=.955*(.5-.5*cos(pi*u))
    top,low,w=profile(x)
    c=cos(a)
    y=(top+low)/2+(top-low)*c/2
    if c<-.28 and x<.55:
        y+=.0007*cos(34*a)*min(1,x*10,(.55-x)*12)*(-c-.28)
    return x-.5,y*1.12,w*1.075*sin(a),.01+.96*x,.02+.96*a/(2*pi),0
section(128,76,skin)
def atlas(k):return (.96,.08+.14*k)
for sign in [1,-1]:
    # Paired crescent flukes and long, tapered flippers.
    def fluke(u,a):
        front=.874+.119*u**1.8
        back=.95+.077*u**.58-.034*u**3
        return ((front+back)/2-.5+(back-front)*.5*sin(a),.019*u*u+.011*(1-u**1.6+.005)*cos(a),sign*(.0001+.151*u),*atlas(0),0)
    section(32,22,fluke,sign==1)
    def fin(u,a):
        w=.031*(.68+.65*sin(pi*u))*(1.005-u)**.52
        return (-.204+.157*u+w*sin(a),-.035-.089*u+.047*u**3+.009*(1.015-u)**.57*cos(a),sign*(.060+.128*u-.033*u*u),*atlas(1),sign)
    section(26,18,fin,sign==1)
    for dx,dy,z,r,col in [(0,0,.091,.017,2),(-.001,.0004,.096,.015,3),(-.005,.005,.108,.0039,4),(.005,-.003,.110,.0019,4)]:
        def eye(u,a):
            q=(u-.5)*3.135
            return (-.284+dx+r*sin(q),-.008+dy+.87*r*cos(q)*cos(a),sign*(z+r*cos(q)*sin(a)),*atlas(col),2)
        section(14,18,eye,sign<0)
    def blow(u,a):
        q=(u-.5)*3.135
        return (-.27+.012*sin(q),.088+.002*cos(a)*cos(q)+.0025*sin(q),sign*(.005+.0028*sin(a)*cos(q)),*atlas(2),0)
    section(8,8,blow,sign<0)
def dorsal(u,a):
    return (.218+.052*u+.035*(1.01-u)**1.7*sin(a),.034+.042*u,.008*(1.01-u)**.8*cos(a),*atlas(0),0)
section(15,12,dorsal)
v=np.array(verts,dtype='<f4'); f=np.array(indices,dtype='<u2')
v[:,0]=(v[:,0]-v[:,0].min())/np.ptp(v[:,0])-.5
assert len(v)<65535 and f.max()<len(v) and np.isfinite(v).all()
with (out/'calf.bin').open('wb') as file:
    file.write(struct.pack('<II',len(v),len(f))); file.write(v.tobytes()); file.write(f.tobytes())

# Analytic albedo atlas. Use periodic coordinates for the dorsal seam.
W,H=1536,1024
a,x=np.mgrid[0:H,0:W].astype('f')
x=(x/W-.01)/.96; a=(a/H-.02)*2*pi/.96
c=np.cos(a); t=np.abs(np.arccos(c))
def sat(z):return np.clip(z,0,1)
rng=np.random.default_rng(71)
def noise(n):
    raw=rng.normal(size=(n,2*n)).astype('f')
    return np.asarray(Image.fromarray(np.vstack([raw,raw[:1]])).resize((W,H),Image.Resampling.BICUBIC))
n=noise(28)*.66+noise(59)*.41+noise(119)*.26+noise(255)*.14
spot=sat((n-.63)*2)*sat((x-.12)*5)*sat((c+.67)*2)
body=np.array([51,122,166])+((1-c)*12+spot*43+n*6+noise(9)*6)[...,None]
belly=sat((-c-.28+.045*n+.19*np.cos(x*6))*3.7)
grooves=(np.sin(a*34+.08*n)*.5+.5)**4*sat((.56-x)*16)
pale=np.array([205,228,230])+(-23*grooves+5*n)[...,None]
color=body+(pale-body)*belly[...,None]
# Slightly pearly highlights along the rostrum and a consistent cheek constellation.
color+=np.exp(-((t-.45)/.32)**2)[...,None]*np.array([11,21,21])
for sx,sy,r in [(.245,1.71,.007),(.26,1.65,.005),(.256,1.81,.004),(.275,1.77,.003)]:
    color+=sat((1-((x-sx)**2+(.082*(t-sy))**2)/r**2)*2)[...,None]*np.array([63,59,45])

lip=1.32+.47*sat(x/.22)**1.5-.34*sat((x-.163)/.053)**2
edge=sat(1.6-np.abs(t-lip)*46)*sat((.216-x)*110)
color=color*(1-edge[...,None]*.78)
for k,rgb in enumerate([(53,104,140),(86,128,156),(22,48,66),(5,16,27),(240,255,255)]):
    u,vv=atlas(k)
    color[int((vv-.05)*H):int((vv+.05)*H),int(.93*W):]=rgb
Image.fromarray(np.clip(color,0,255).astype('uint8')).save(out/'calf.png')
print(len(v),'vertices',len(f)//3,'triangles',np.ptp(v[:,0]),'length')

# Portable, self-contained glTF for DCC review. Same geometry as the runtime asset.
import json
blob=bytearray()
views=[]; access=[]
def append(data):
    while len(blob)%4: blob.append(0)
    views.append(dict(buffer=0,byteOffset=len(blob),byteLength=len(data)))
    blob.extend(data)
    return len(views)-1
for z,ty,fmt in [(v[:,:3],"VEC3",5126),(v[:,3:6],"VEC3",5126),(v[:,6:8],"VEC2",5126),(f,"SCALAR",5123)]:
    view=append(z.tobytes())
    access.append(dict(bufferView=view,componentType=fmt,count=len(z),type=ty))
access[0].update(min=v[:,:3].min(0).tolist(),max=v[:,:3].max(0).tolist())
im=append((out/'calf.png').read_bytes())
doc=dict(asset=dict(version="2.0",generator="Anything Pets / calf.py"),scene=0,
         scenes=[dict(nodes=[0])],nodes=[dict(mesh=0,name="Blue whale",scale=[.3]*3)],
         meshes=[dict(primitives=[dict(attributes=dict(POSITION=0,NORMAL=1,TEXCOORD_0=2),indices=3,material=0)])],
         textures=[dict(source=0)],images=[dict(bufferView=im,mimeType="image/png")],
         materials=[dict(doubleSided=True,pbrMetallicRoughness=dict(baseColorTexture=dict(index=0),metallicFactor=0,roughnessFactor=.52))],
         buffers=[dict(byteLength=len(blob))],bufferViews=views,accessors=access)
js=json.dumps(doc).encode()
js+=b' '*(-len(js)%4);blob+=bytes(-len(blob)%4)
dest=Path(__file__).resolve().parents[1]/'models'
dest.mkdir(exist_ok=True)
(dest/'BlueWhale.glb').write_bytes(struct.pack('<4sIII4s',b'glTF',2,28+len(js)+len(blob),len(js),b'JSON')+js+struct.pack('<I4s',len(blob),b'BIN\0')+blob)
