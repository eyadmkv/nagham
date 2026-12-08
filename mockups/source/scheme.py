import math
def srgb_lin(c):
    return c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4
def lin_srgb(c):
    return 12.92*c if c<=0.0031308 else 1.055*(c**(1/2.4))-0.055
def hex2rgb(h):
    h=h.lstrip('#'); return tuple(int(h[i:i+2],16)/255 for i in (0,2,4))
def rgb2hex(r,g,b):
    return '#%02X%02X%02X'%tuple(max(0,min(255,round(c*255))) for c in (r,g,b))
def oklab_to_lin(L,a,b):
    l_=L+0.3963377774*a+0.2158037573*b
    m_=L-0.1055613458*a-0.0638541728*b
    s_=L-0.0894841775*a-1.2914855480*b
    l,m,s=l_**3,m_**3,s_**3
    return (4.0767416621*l-3.3077115913*m+0.2309699292*s,
           -1.2684380046*l+2.6097574011*m-0.3413193965*s,
           -0.0041960863*l-0.7034186147*m+1.7076147010*s)
def in_gamut(rgb):
    return all(-1e-4<=c<=1.0001 for c in rgb)
def oklch(L,C,h):
    a=C*math.cos(math.radians(h)); b=C*math.sin(math.radians(h))
    # gamut map by reducing chroma
    for k in range(60):
        rgb=oklab_to_lin(L,a*(1-k/60),b*(1-k/60))
        if in_gamut(rgb):
            return tuple(lin_srgb(max(0,min(1,c))) for c in rgb)
    return (0.5,0.5,0.5)
def tone_L(t):
    # CIE L* -> Y -> OKLab L
    if t<=8: Y=t/903.3
    else: Y=((t+16)/116)**3
    return Y**(1/3)
def seed_hue(hx):
    r,g,b=[srgb_lin(c) for c in hex2rgb(hx)]
    l=0.4122214708*r+0.5363325363*g+0.0514459929*b
    m=0.2119034982*r+0.6806995451*g+0.1073969566*b
    s=0.0883024619*r+0.2817188376*g+0.6299787005*b
    l_,m_,s_=[v**(1/3) for v in (l,m,s)]
    L=0.2104542553*l_+0.7936177850*m_-0.0040720468*s_
    A=1.9779984951*l_-2.4285922050*m_+0.4505937099*s_
    B=0.0259040371*l_+0.7827717662*m_-0.8086757660*s_
    return math.degrees(math.atan2(B,A))%360, math.hypot(A,B), L
def role(h,C,t):
    r,g,b=oklch(tone_L(t),C,h)
    return rgb2hex(r,g,b)
def scheme(seed):
    h,Cs,Ls=seed_hue(seed)
    pc=min(max(Cs*0.9,0.11),0.15)
    sc=min(max(Cs*0.45,0.05),0.08)
    tc=(h+60)%360
    return {
     "primary":role(h,pc,80),"on-primary":role(h,pc,20),
     "primary-container":role(h,pc,30),"on-primary-container":role(h,pc,90),
     "secondary":role(h,sc,80),"on-secondary":role(h,sc,20),
     "secondary-container":role(h,sc,30),"on-secondary-container":role(h,sc,90),
     "tertiary":role(tc,0.09,80),"on-tertiary":role(tc,0.09,20),
     "tertiary-container":role(tc,0.09,30),"on-tertiary-container":role(tc,0.09,90),
     "surface":role(h,0.005,6),"surface-dim":role(h,0.005,6),"surface-bright":role(h,0.005,24),
     "sc-lowest":role(h,0.005,4),"sc-low":role(h,0.005,10),"sc":role(h,0.005,12),
     "sc-high":role(h,0.006,17),"sc-highest":role(h,0.007,22),
     "on-surface":role(h,0.004,90),"on-surface-variant":role(h,0.014,80),
     "outline":role(h,0.014,60),"outline-variant":role(h,0.014,30),
    }
def css(name,seed):
    s=scheme(seed)
    body="".join(f"--{k}:{v};" for k,v in s.items())
    return f".{name}{{{body}}}"
if __name__=="__main__":
    for nm,seed in [("scheme-a","#C98A3C"),("scheme-b","#3D6FE0")]:
        s=scheme(seed)
        print(nm, seed)
        for k in ["primary","on-primary","primary-container","secondary-container","surface","sc-low","sc","sc-high","sc-highest","on-surface","on-surface-variant","outline","outline-variant"]:
            print("  ",k,s[k])
